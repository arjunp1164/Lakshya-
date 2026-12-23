package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class SocialRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    // --- Friend Invite Code & Leaderboard ---
    suspend fun addFriendByInviteCode(rawCode: String, currentProfile: UserProfile): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = rawCode.trim().uppercase(Locale.US)
        if (code.length < 4 || code.length > 12) {
            return Result.failure(IllegalArgumentException("Enter a valid invite code."))
        }
        if (code == currentProfile.inviteCode.uppercase(Locale.US)) {
            return Result.failure(IllegalArgumentException("That's your own invite code!"))
        }
        val path = "invite_codes/$code"
        return try {
            val snap = db.collection("invite_codes").document(code).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("No student found with code $code."))
            }
            val friendUid = snap.getString("uid")
                ?: return Result.failure(IllegalArgumentException("Invite code record is invalid."))
            val friendName = snap.getString("displayName") ?: "Friend"
            val updatedList = (currentProfile.friendUids + friendUid).distinct().take(100)
            db.collection("users").document(uid).update(
                mapOf(
                    "friendUids" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(friendName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchLeaderboardEntries(uids: List<String>): Result<List<LeaderboardEntry>> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val targetIds = (listOf(uid) + uids).distinct().take(30)
        return try {
            val entries = mutableListOf<LeaderboardEntry>()
            targetIds.forEach { targetUid ->
                val snap = db.collection("leaderboard_entries").document(targetUid).get().await()
                if (snap.exists()) {
                    snap.toObject(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { entries.add(it) }
                }
            }
            Result.success(entries)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "leaderboard_entries")
            Result.failure(e)
        }
    }

    // --- Peer Study Groups ---
    fun observeMyGroups(uid: String): Flow<List<StudyGroup>> = flow {
        val path = "study_groups"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createStudyGroup(name: String, examTrack: String, description: String): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = name.trim().take(60)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Group name is required."))
        val joinCode = DateUtils.generateCode("GR")
        val groupRef = db.collection("study_groups").document()
        return try {
            val batch = db.batch()
            batch.set(
                groupRef,
                mapOf(
                    "name" to cleanName,
                    "examTrack" to examTrack.trim().ifBlank { "All Exams" }.take(40),
                    "description" to description.trim().take(240),
                    "joinCode" to joinCode,
                    "ownerUid" to uid,
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("group_join_codes").document(joinCode),
                mapOf(
                    "groupId" to groupRef.id,
                    "groupName" to cleanName,
                    "examTrack" to examTrack.trim().ifBlank { "All Exams" }.take(40),
                    "ownerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(joinCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, groupRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinGroupByCode(rawCode: String): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = rawCode.trim().uppercase(Locale.US)
        if (code.length < 4 || code.length > 12) return Result.failure(IllegalArgumentException("Enter a valid group code."))
        return try {
            val codeSnap = db.collection("group_join_codes").document(code).get().await()
            if (!codeSnap.exists()) return Result.failure(IllegalArgumentException("Group code $code not found."))
            val groupId = codeSnap.getString("groupId")
                ?: return Result.failure(IllegalArgumentException("Invalid group code record."))
            val groupName = codeSnap.getString("groupName") ?: "Study Group"

            // Safe self-join via arrayUnion only adds caller UID
            db.collection("study_groups").document(groupId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(groupName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "group_join_codes/$code")
            Result.failure(e)
        }
    }

    fun observeGroupMessages(groupId: String, uid: String): Flow<List<GroupMessage>> = flow {
        val path = "study_groups/$groupId/messages"
        emitAll(
            db.collection("study_groups").document(groupId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun sendGroupMessage(
        group: StudyGroup,
        senderName: String,
        tag: GroupMessageTag,
        text: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanText = text.trim().take(1000)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        val msgRef = db.collection("study_groups").document(group.id).collection("messages").document()
        return try {
            val members = (group.memberUids + uid).distinct().take(100)
            msgRef.set(
                mapOf(
                    "groupId" to group.id,
                    "senderUid" to uid,
                    "senderName" to senderName.trim().ifBlank { "Aspirant" }.take(60),
                    "tag" to tag.name,
                    "text" to cleanText,
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    // --- Live Study Rooms (Synced Pomodoro, Presence & Chat) ---
    fun observeOpenRooms(uid: String): Flow<List<StudyRoom>> = flow {
        val path = "study_rooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("openRoom", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String, uid: String): Flow<StudyRoom?> = flow {
        val path = "study_rooms/$roomId"
        emitAll(
            db.collection("study_rooms").document(roomId).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(StudyRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeRoomParticipants(room: StudyRoom, uid: String): Flow<List<RoomParticipant>> = flow {
        val path = "study_rooms/${room.id}/participants"
        val base = db.collection("study_rooms").document(room.id).collection("participants")
        val query = if (room.openRoom) base.whereEqualTo("openRoom", true)
        else base.whereArrayContains("memberUids", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(RoomParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastActiveAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeRoomMessages(room: StudyRoom, uid: String): Flow<List<RoomMessage>> = flow {
        val path = "study_rooms/${room.id}/messages"
        val base = db.collection("study_rooms").document(room.id).collection("messages")
        val query = if (room.openRoom) base.whereEqualTo("openRoom", true)
        else base.whereArrayContains("memberUids", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createStudyRoom(
        title: String,
        examTrack: String,
        focusMinutes: Int,
        breakMinutes: Int
    ): Result<StudyRoom> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = title.trim().take(60)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Room title is required."))
        val safeFocus = focusMinutes.coerceIn(5, 180)
        val safeBreak = breakMinutes.coerceIn(1, 60)
        val roomRef = db.collection("study_rooms").document()
        val code = DateUtils.generateCode("RM")
        return try {
            val payload = mapOf(
                "title" to cleanTitle,
                "examTrack" to examTrack.trim().ifBlank { "All Exams" }.take(40),
                "joinCode" to code,
                "hostUid" to uid,
                "openRoom" to true,
                "memberUids" to listOf(uid),
                "timerStatus" to "IDLE",
                "timerPhase" to "FOCUS",
                "focusMinutes" to safeFocus,
                "breakMinutes" to safeBreak,
                "phaseEndsAtMillis" to 0L,
                "remainingMillisWhenPaused" to safeFocus * 60L * 1000L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(payload).await()
            val room = StudyRoom(
                id = roomRef.id,
                title = cleanTitle,
                examTrack = examTrack.trim().ifBlank { "All Exams" }.take(40),
                joinCode = code,
                hostUid = uid,
                openRoom = true,
                memberUids = listOf(uid),
                timerStatus = "IDLE",
                timerPhase = "FOCUS",
                focusMinutes = safeFocus.toLong(),
                breakMinutes = safeBreak.toLong(),
                phaseEndsAtMillis = 0L,
                remainingMillisWhenPaused = safeFocus * 60L * 1000L
            )
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertRoomPresence(
        room: StudyRoom,
        displayName: String,
        examTrack: String,
        statusText: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val pRef = db.collection("study_rooms").document(room.id).collection("participants").document(uid)
        return try {
            val members = (room.memberUids + uid).distinct().take(50)
            pRef.set(
                mapOf(
                    "uid" to uid,
                    "displayName" to displayName.trim().ifBlank { "Aspirant" }.take(60),
                    "examTrack" to examTrack.trim().ifBlank { "All Exams" }.take(40),
                    "statusText" to statusText.trim().ifBlank { "Deep Focus" }.take(60),
                    "openRoom" to room.openRoom,
                    "memberUids" to members,
                    "lastActiveAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, pRef.path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoomPresence(roomId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val pRef = db.collection("study_rooms").document(roomId).collection("participants").document(uid)
        return try {
            pRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, pRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomTimer(
        room: StudyRoom,
        status: String,
        phase: String,
        phaseEndsAtMillis: Long,
        remainingMillisWhenPaused: Long
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val rRef = db.collection("study_rooms").document(room.id)
        return try {
            val members = (room.memberUids + uid).distinct().take(50)
            rRef.update(
                mapOf(
                    "memberUids" to members,
                    "timerStatus" to status,
                    "timerPhase" to phase,
                    "phaseEndsAtMillis" to phaseEndsAtMillis.coerceAtLeast(0L),
                    "remainingMillisWhenPaused" to remainingMillisWhenPaused.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, rRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomMessage(
        room: StudyRoom,
        senderName: String,
        text: String,
        kind: String = "CHAT"
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanText = text.trim().take(500)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        val mRef = db.collection("study_rooms").document(room.id).collection("messages").document()
        return try {
            val members = (room.memberUids + uid).distinct().take(50)
            mRef.set(
                mapOf(
                    "roomId" to room.id,
                    "senderUid" to uid,
                    "senderName" to senderName.trim().ifBlank { "Aspirant" }.take(60),
                    "text" to cleanText,
                    "kind" to kind,
                    "openRoom" to room.openRoom,
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, mRef.path)
            Result.failure(e)
        }
    }
}
