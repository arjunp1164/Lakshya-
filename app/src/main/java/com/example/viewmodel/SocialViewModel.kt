package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GroupMessage
import com.example.data.GroupMessageTag
import com.example.data.LeaderboardEntry
import com.example.data.RoomMessage
import com.example.data.RoomParticipant
import com.example.data.SocialRepository
import com.example.data.StudyGroup
import com.example.data.StudyRoom
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.extractRootFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SocialViewModel(
    private val uid: String,
    private val socialRepo: SocialRepository
) : ViewModel() {

    val groupsState: StateFlow<UiState<List<StudyGroup>>> = socialRepo.observeMyGroups(uid)
        .map<List<StudyGroup>, UiState<List<StudyGroup>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error(extractRootFirestoreMessage(error, "Failed to load study groups")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val openRoomsState: StateFlow<UiState<List<StudyRoom>>> = socialRepo.observeOpenRooms(uid)
        .map<List<StudyRoom>, UiState<List<StudyRoom>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error(extractRootFirestoreMessage(error, "Failed to load live rooms")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _selectedGroup = MutableStateFlow<StudyGroup?>(null)
    val selectedGroup: StateFlow<StudyGroup?> = _selectedGroup.asStateFlow()

    val groupMessagesState: StateFlow<UiState<List<GroupMessage>>> = _selectedGroup
        .flatMapLatest { group ->
            if (group == null) flowOf<UiState<List<GroupMessage>>>(UiState.Success(emptyList()))
            else socialRepo.observeGroupMessages(group.id, uid)
                .map<List<GroupMessage>, UiState<List<GroupMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error(extractRootFirestoreMessage(error, "Failed to load messages")))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    val activeRoomState: StateFlow<StudyRoom?> = _activeRoomId
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else socialRepo.observeRoom(id, uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(null)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val roomParticipantsState: StateFlow<List<RoomParticipant>> = activeRoomState
        .flatMapLatest { room ->
            if (room == null) flowOf(emptyList())
            else socialRepo.observeRoomParticipants(room, uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roomMessagesState: StateFlow<List<RoomMessage>> = activeRoomState
        .flatMapLatest { room ->
            if (room == null) flowOf(emptyList())
            else socialRepo.observeRoomMessages(room, uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _leaderboardState = MutableStateFlow<UiState<List<LeaderboardEntry>>>(UiState.Loading)
    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = _leaderboardState.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun consumeFeedback() { _feedback.value = null }

    fun refreshLeaderboard(profile: UserProfile?) {
        val friendUids = profile?.friendUids.orEmpty()
        viewModelScope.launch {
            _leaderboardState.value = UiState.Loading
            socialRepo.fetchLeaderboardEntries(friendUids)
                .onSuccess { _leaderboardState.value = UiState.Success(it) }
                .onFailure { _leaderboardState.value = UiState.Error(it.localizedMessage ?: "Failed to load leaderboard.") }
        }
    }

    fun addFriend(code: String, profile: UserProfile?) {
        if (profile == null) return
        viewModelScope.launch {
            socialRepo.addFriendByInviteCode(code, profile)
                .onSuccess { name ->
                    _feedback.value = "Added $name to your leaderboard!"
                    refreshLeaderboard(profile.copy(friendUids = profile.friendUids))
                }
                .onFailure { _feedback.value = it.localizedMessage ?: "Could not add friend." }
        }
    }

    fun selectGroup(group: StudyGroup?) { _selectedGroup.value = group }

    fun createGroup(name: String, examTrack: String, description: String) {
        viewModelScope.launch {
            socialRepo.createStudyGroup(name, examTrack, description)
                .onSuccess { code -> _feedback.value = "Group created! Share code: $code" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Could not create group." }
        }
    }

    fun joinGroup(code: String) {
        viewModelScope.launch {
            socialRepo.joinGroupByCode(code)
                .onSuccess { name -> _feedback.value = "Joined $name!" }
                .onFailure { _feedback.value = it.localizedMessage ?: "Could not join group." }
        }
    }

    fun sendGroupMessage(senderName: String, tag: GroupMessageTag, text: String) {
        val group = _selectedGroup.value ?: return
        viewModelScope.launch {
            socialRepo.sendGroupMessage(group, senderName, tag, text)
                .onFailure { _feedback.value = it.localizedMessage ?: "Message failed to send." }
        }
    }

    fun createAndEnterRoom(
        title: String,
        examTrack: String,
        focusMinutes: Int,
        breakMinutes: Int,
        displayName: String
    ) {
        viewModelScope.launch {
            socialRepo.createStudyRoom(title, examTrack, focusMinutes, breakMinutes)
                .onSuccess { room ->
                    _activeRoomId.value = room.id
                    socialRepo.upsertRoomPresence(room, displayName, examTrack, "Deep Focus")
                    _feedback.value = "Live room \"${room.title}\" opened!"
                }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to create study room." }
        }
    }

    fun enterRoom(room: StudyRoom, displayName: String, examTrack: String) {
        _activeRoomId.value = room.id
        viewModelScope.launch {
            socialRepo.upsertRoomPresence(room, displayName, examTrack, "Deep Focus")
        }
    }

    fun updateMyRoomStatus(statusText: String, displayName: String, examTrack: String) {
        val room = activeRoomState.value ?: return
        viewModelScope.launch {
            socialRepo.upsertRoomPresence(room, displayName, examTrack, statusText)
        }
    }

    fun leaveActiveRoom() {
        val roomId = _activeRoomId.value
        _activeRoomId.value = null
        if (roomId != null) {
            viewModelScope.launch { socialRepo.leaveRoomPresence(roomId) }
        }
    }

    fun startOrResumeTimer() {
        val room = activeRoomState.value ?: return
        val remaining = if (room.remainingMillisWhenPaused > 0L) room.remainingMillisWhenPaused
        else (if (room.timerPhase == "FOCUS") room.focusMinutes else room.breakMinutes) * 60L * 1000L
        val endsAt = System.currentTimeMillis() + remaining
        viewModelScope.launch {
            socialRepo.updateRoomTimer(room, "RUNNING", room.timerPhase, endsAt, remaining)
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to start timer." }
        }
    }

    fun pauseTimer(currentRemainingMillis: Long) {
        val room = activeRoomState.value ?: return
        viewModelScope.launch {
            socialRepo.updateRoomTimer(room, "PAUSED", room.timerPhase, 0L, currentRemainingMillis.coerceAtLeast(1000L))
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to pause timer." }
        }
    }

    fun resetTimer(phase: String = activeRoomState.value?.timerPhase ?: "FOCUS") {
        val room = activeRoomState.value ?: return
        val duration = (if (phase == "FOCUS") room.focusMinutes else room.breakMinutes) * 60L * 1000L
        viewModelScope.launch {
            socialRepo.updateRoomTimer(room, "IDLE", phase, 0L, duration)
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to reset timer." }
        }
    }

    fun sendRoomChat(senderName: String, text: String, kind: String = "CHAT") {
        val room = activeRoomState.value ?: return
        viewModelScope.launch {
            socialRepo.sendRoomMessage(room, senderName, text, kind)
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to send message." }
        }
    }
}
