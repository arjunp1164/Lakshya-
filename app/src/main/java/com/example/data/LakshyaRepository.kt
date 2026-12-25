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

class LakshyaRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSubjects(uid: String): Flow<List<Subject>> = flow {
        val path = "users/$uid/subjects"
        emitAll(
            userDoc(uid).collection("subjects")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Subject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChapters(uid: String): Flow<List<Chapter>> = flow {
        val path = "users/$uid/chapters"
        emitAll(
            userDoc(uid).collection("chapters")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Chapter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeDailyGoals(uid: String): Flow<List<DailyGoal>> = flow {
        val path = "users/$uid/daily_goals"
        emitAll(
            userDoc(uid).collection("daily_goals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DailyGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeStudyLogs(uid: String): Flow<List<StudyLog>> = flow {
        val path = "users/$uid/study_logs"
        emitAll(
            userDoc(uid).collection("study_logs")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(14)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeArjunaMessages(uid: String): Flow<List<ArjunaMessage>> = flow {
        val path = "users/$uid/arjuna_messages"
        emitAll(
            userDoc(uid).collection("arjuna_messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ArjunaMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeArjunaLessons(uid: String): Flow<List<ArjunaLesson>> = flow {
        val path = "users/$uid/arjuna_lessons"
        emitAll(
            userDoc(uid).collection("arjuna_lessons")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ArjunaLesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, uid: String, op: OperationType, path: String) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(fsErr ?: error, op, path)
        }
    }

    suspend fun createInitialProfile(
        displayName: String,
        email: String,
        academicLevel: String,
        examTrack: String,
        targetDateText: String,
        dailyGoalHours: Int,
        themeId: String,
        loadTemplate: Boolean
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val safeName = displayName.trim().ifBlank { "Aspirant" }.take(60)
            val safeExam = examTrack.trim().ifBlank { "JEE Main" }.take(40)
            val safeLevel = academicLevel.trim().ifBlank { "Class 12" }.take(40)
            val code = DateUtils.generateCode("LK")
            val today = DateUtils.todayKey()

            val profilePayload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "email" to email.take(120),
                "inviteCode" to code,
                "academicLevel" to safeLevel,
                "examTrack" to safeExam,
                "targetDateText" to targetDateText.trim().take(40),
                "dailyGoalHours" to dailyGoalHours.coerceIn(1, 18),
                "themeId" to themeId.take(30),
                "streakDays" to 1,
                "longestStreak" to 1,
                "lastActiveDate" to today,
                "totalFocusMinutes" to 0,
                "totalStagesCompleted" to 0,
                "reminderEnabled" to false,
                "reminderHour" to 19,
                "reminderMinute" to 0,
                "reminderMessage" to "Stay locked on your $safeExam target today!",
                "friendUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(userDoc(uid), profilePayload)
            batch.set(
                db.collection("invite_codes").document(code),
                mapOf(
                    "uid" to uid,
                    "displayName" to safeName,
                    "examTrack" to safeExam,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("leaderboard_entries").document(uid),
                mapOf(
                    "uid" to uid,
                    "displayName" to safeName,
                    "examTrack" to safeExam,
                    "inviteCode" to code,
                    "streakDays" to 1,
                    "stagesCompleted" to 0,
                    "focusMinutes" to 0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            if (loadTemplate) {
                loadExamTemplate(safeExam)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(updates: Map<String, Any?>, currentProfile: UserProfile?): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val clean = updates.filterValues { it != null }.toMutableMap()
            clean["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).update(clean).await()
            val newTrack = clean["examTrack"] as? String
           if (!newTrack.isNullOrBlank() && newTrack != currentProfile?.examTrack) {
                resetAndLoadExamTemplate(uid, newTrack)
            }

            
            // Keep leaderboard projection aligned
            if (currentProfile != null) {
                val lbUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                (updates["displayName"] as? String)?.let { lbUpdates["displayName"] = it }
                (updates["examTrack"] as? String)?.let { lbUpdates["examTrack"] = it }
                (updates["streakDays"] as? Number)?.let { lbUpdates["streakDays"] = it.toInt() }
                (updates["totalStagesCompleted"] as? Number)?.let { lbUpdates["stagesCompleted"] = it.toInt() }
                (updates["totalFocusMinutes"] as? Number)?.let { lbUpdates["focusMinutes"] = it.toInt() }
                if (lbUpdates.size > 1) {
                    db.collection("leaderboard_entries").document(uid).update(lbUpdates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
    private suspend fun resetAndLoadExamTemplate(uid: String, newTrack: String) {
        val oldSubjects = userDoc(uid).collection("subjects").get().await()
        val oldChapters = userDoc(uid).collection("chapters").get().await()
        val deleteBatch = db.batch()
        oldSubjects.documents.forEach { deleteBatch.delete(it.reference) }
        oldChapters.documents.forEach { deleteBatch.delete(it.reference) }
        if (!oldSubjects.isEmpty || !oldChapters.isEmpty) {
            deleteBatch.commit().await()
        }
        loadExamTemplate(newTrack)
    }
    
    suspend fun loadExamTemplate(examTrack: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/subjects"
        return try {
            val templates = ExamTemplates.starterSubjectsFor(examTrack)
            val batch = db.batch()
            var chapterOrder = 0
            templates.forEachIndexed { idx, tpl ->
                val subjRef = userDoc(uid).collection("subjects").document()
                batch.set(
                    subjRef,
                    mapOf(
                        "userId" to uid,
                        "name" to tpl.name.take(60),
                        "colorIndex" to tpl.colorIndex.coerceIn(0, 10),
                        "sortOrder" to idx,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tpl.chapters.forEach { (title, diff) ->
                    val chapRef = userDoc(uid).collection("chapters").document()
                    batch.set(
                        chapRef,
                        mapOf(
                            "userId" to uid,
                            "subjectId" to subjRef.id,
                            "title" to title.take(100),
                            "difficulty" to diff,
                            "note" to "",
                            "targetDateText" to "",
                            "oneshotDone" to false,
                            "notesDone" to false,
                            "dppDone" to false,
                            "pyqsDone" to false,
                            "sortOrder" to chapterOrder++,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addSubject(name: String, colorIndex: Int, sortOrder: Int): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = name.trim().take(60)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Subject name is required."))
        val docRef = userDoc(uid).collection("subjects").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "colorIndex" to colorIndex.coerceIn(0, 10),
                    "sortOrder" to sortOrder.coerceIn(0, 1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String, childChapterIds: List<String>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/subjects/$subjectId"
        return try {
            val batch = db.batch()
            batch.delete(userDoc(uid).collection("subjects").document(subjectId))
            childChapterIds.forEach { cid ->
                batch.delete(userDoc(uid).collection("chapters").document(cid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addChapter(
        subjectId: String,
        title: String,
        difficulty: ChapterDifficulty,
        note: String,
        sortOrder: Int
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Chapter title is required."))
        val docRef = userDoc(uid).collection("chapters").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "subjectId" to subjectId,
                    "title" to cleanTitle,
                    "difficulty" to difficulty.name,
                    "note" to note.trim().take(500),
                    "targetDateText" to "",
                    "oneshotDone" to false,
                    "notesDone" to false,
                    "dppDone" to false,
                    "pyqsDone" to false,
                    "sortOrder" to sortOrder.coerceIn(0, 5000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateChapter(
        chapterId: String,
        title: String,
        difficulty: ChapterDifficulty,
        note: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = userDoc(uid).collection("chapters").document(chapterId)
        return try {
            docRef.update(
                mapOf(
                    "title" to title.trim().ifBlank { "Untitled Chapter" }.take(100),
                    "difficulty" to difficulty.name,
                    "note" to note.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteChapter(chapterId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = userDoc(uid).collection("chapters").document(chapterId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleChapterStage(
        chapter: Chapter,
        stage: ChapterStage,
        currentProfile: UserProfile?,
        allChapters: List<Chapter>
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val fieldName = when (stage) {
            ChapterStage.ONESHOT -> "oneshotDone"
            ChapterStage.NOTES -> "notesDone"
            ChapterStage.DPP -> "dppDone"
            ChapterStage.PYQS -> "pyqsDone"
        }
        val newValue = when (stage) {
            ChapterStage.ONESHOT -> !chapter.oneshotDone
            ChapterStage.NOTES -> !chapter.notesDone
            ChapterStage.DPP -> !chapter.dppDone
            ChapterStage.PYQS -> !chapter.pyqsDone
        }
        val docRef = userDoc(uid).collection("chapters").document(chapter.id)
        return try {
            docRef.update(
                mapOf(
                    fieldName to newValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val delta = if (newValue) 1 else -1
            val totalStages = (allChapters.sumOf { it.completedStages } + delta).coerceAtLeast(0)
            if (currentProfile != null) {
                val (newStreak, newLongest, today) = computeStreak(currentProfile)
                userDoc(uid).update(
                    mapOf(
                        "totalStagesCompleted" to totalStages,
                        "streakDays" to newStreak,
                        "longestStreak" to newLongest,
                        "lastActiveDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("leaderboard_entries").document(uid).update(
                    mapOf(
                        "stagesCompleted" to totalStages,
                        "streakDays" to newStreak,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    private fun computeStreak(profile: UserProfile): Triple<Int, Int, String> {
        val today = DateUtils.todayKey()
        val yesterday = DateUtils.yesterdayKey()
        val current = profile.streakDays.toInt()
        val newStreak = when (profile.lastActiveDate) {
            today -> current.coerceAtLeast(1)
            yesterday -> current + 1
            else -> 1
        }
        val newLongest = maxOf(profile.longestStreak.toInt(), newStreak)
        return Triple(newStreak, newLongest, today)
    }

    suspend fun addDailyGoal(title: String, chapterTitle: String = ""): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val clean = title.trim().take(120)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Goal title is required."))
        val docRef = userDoc(uid).collection("daily_goals").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to clean,
                    "dateKey" to DateUtils.todayKey(),
                    "completed" to false,
                    "chapterTitle" to chapterTitle.trim().take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleDailyGoal(goal: DailyGoal): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = userDoc(uid).collection("daily_goals").document(goal.id)
        return try {
            docRef.update(
                mapOf(
                    "completed" to !goal.completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyGoal(goalId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = userDoc(uid).collection("daily_goals").document(goalId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun logStudyMinutes(minutesToAdd: Int, currentProfile: UserProfile?): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val today = DateUtils.todayKey()
        val docRef = userDoc(uid).collection("study_logs").document(today)
        val safeAdd = minutesToAdd.coerceIn(1, 360)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val curMins = (existing.getLong("minutes") ?: 0L).toInt()
                val curSess = (existing.getLong("sessions") ?: 0L).toInt()
                docRef.update(
                    mapOf(
                        "minutes" to (curMins + safeAdd).coerceAtMost(1440),
                        "sessions" to (curSess + 1).coerceAtMost(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to today,
                        "minutes" to safeAdd,
                        "sessions" to 1,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (currentProfile != null) {
                val newTotal = (currentProfile.totalFocusMinutes.toInt() + safeAdd).coerceAtMost(5000000)
                val (newStreak, newLongest, _) = computeStreak(currentProfile)
                userDoc(uid).update(
                    mapOf(
                        "totalFocusMinutes" to newTotal,
                        "streakDays" to newStreak,
                        "longestStreak" to newLongest,
                        "lastActiveDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("leaderboard_entries").document(uid).update(
                    mapOf(
                        "focusMinutes" to newTotal,
                        "streakDays" to newStreak,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Arjuna AI Persistence & Mistake Memory ---
    suspend fun saveArjunaMessage(sender: String, text: String, feedback: String = "NONE"): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = userDoc(uid).collection("arjuna_messages").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "sender" to sender,
                    "text" to text.trim().ifBlank { "..." }.take(8000),
                    "feedback" to feedback,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateArjunaMessageFeedback(messageId: String, feedback: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = userDoc(uid).collection("arjuna_messages").document(messageId)
        return try {
            docRef.update(
                mapOf(
                    "feedback" to feedback,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveArjunaLesson(
        category: String,
        mistakeSummary: String,
        correctionText: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = userDoc(uid).collection("arjuna_lessons").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "category" to category.trim().ifBlank { "Strategy" }.take(50),
                    "mistakeSummary" to mistakeSummary.trim().ifBlank { "Previous answer missed context" }.take(300),
                    "correctionText" to correctionText.trim().take(500),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleArjunaLesson(lesson: ArjunaLesson): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = userDoc(uid).collection("arjuna_lessons").document(lesson.id)
        return try {
            docRef.update(
                mapOf(
                    "active" to !lesson.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteArjunaLesson(lessonId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = userDoc(uid).collection("arjuna_lessons").document(lessonId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
