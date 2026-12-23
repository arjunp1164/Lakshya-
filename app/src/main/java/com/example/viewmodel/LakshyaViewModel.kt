package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Chapter
import com.example.data.ChapterDifficulty
import com.example.data.ChapterStage
import com.example.data.DailyGoal
import com.example.data.LakshyaRepository
import com.example.data.StudyLog
import com.example.data.Subject
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.extractRootFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LakshyaViewModel(
    private val uid: String,
    private val repository: LakshyaRepository
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(uid)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error(extractRootFirestoreMessage(error, "Failed to load profile")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val subjectsState: StateFlow<UiState<List<Subject>>> = repository.observeSubjects(uid)
        .map<List<Subject>, UiState<List<Subject>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error(extractRootFirestoreMessage(error, "Failed to load subjects")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chaptersState: StateFlow<UiState<List<Chapter>>> = repository.observeChapters(uid)
        .map<List<Chapter>, UiState<List<Chapter>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error(extractRootFirestoreMessage(error, "Failed to load chapters")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val goalsState: StateFlow<UiState<List<DailyGoal>>> = repository.observeDailyGoals(uid)
        .map<List<DailyGoal>, UiState<List<DailyGoal>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error(extractRootFirestoreMessage(error, "Failed to load daily goals")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val logsState: StateFlow<UiState<List<StudyLog>>> = repository.observeStudyLogs(uid)
        .map<List<StudyLog>, UiState<List<StudyLog>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error(extractRootFirestoreMessage(error, "Failed to load study logs")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    private fun currentProfile(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    private fun currentChapters(): List<Chapter> =
        (chaptersState.value as? UiState.Success)?.data.orEmpty()

    private fun currentSubjects(): List<Subject> =
        (subjectsState.value as? UiState.Success)?.data.orEmpty()

    fun completeOnboarding(
        displayName: String,
        email: String,
        academicLevel: String,
        examTrack: String,
        targetDateText: String,
        dailyGoalHours: Int,
        themeId: String,
        loadTemplate: Boolean
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.createInitialProfile(
                displayName = displayName,
                email = email,
                academicLevel = academicLevel,
                examTrack = examTrack,
                targetDateText = targetDateText,
                dailyGoalHours = dailyGoalHours,
                themeId = themeId,
                loadTemplate = loadTemplate
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Welcome to Lakshya! Your study cockpit is ready."
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save profile."
            }
        }
    }

    fun updateTheme(themeId: String) {
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("themeId" to themeId), currentProfile())
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to switch theme." }
        }
    }

    fun updateProfileDetails(
        displayName: String,
        academicLevel: String,
        examTrack: String,
        targetDateText: String,
        dailyGoalHours: Int
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.updateProfileFields(
                mapOf(
                    "displayName" to displayName.trim().ifBlank { "Aspirant" }.take(60),
                    "academicLevel" to academicLevel,
                    "examTrack" to examTrack,
                    "targetDateText" to targetDateText.trim().take(40),
                    "dailyGoalHours" to dailyGoalHours.coerceIn(1, 18)
                ),
                currentProfile()
            ).onSuccess {
                _toastMessage.value = "Profile updated!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to update profile."
            }
            _busy.value = false
        }
    }

    fun updateReminderSettings(
        enabled: Boolean,
        hour: Int,
        minute: Int,
        message: String
    ) {
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf(
                    "reminderEnabled" to enabled,
                    "reminderHour" to hour.coerceIn(0, 23),
                    "reminderMinute" to minute.coerceIn(0, 59),
                    "reminderMessage" to message.trim().ifBlank { "Stay locked on your Lakshya target!" }.take(180)
                ),
                currentProfile()
            ).onSuccess {
                _toastMessage.value = if (enabled) "Daily reminder saved!" else "Reminders paused."
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not save reminder settings."
            }
        }
    }

    fun loadExamTemplate(examTrack: String) {
        viewModelScope.launch {
            _busy.value = true
            repository.loadExamTemplate(examTrack)
                .onSuccess { _toastMessage.value = "Added $examTrack starter syllabus!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to load template." }
            _busy.value = false
        }
    }

    fun addSubject(name: String, colorIndex: Int) {
        viewModelScope.launch {
            repository.addSubject(name, colorIndex, currentSubjects().size)
                .onSuccess { _toastMessage.value = "Subject \"$name\" added." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to add subject." }
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            val childIds = currentChapters().filter { it.subjectId == subjectId }.map { it.id }
            repository.deleteSubject(subjectId, childIds)
                .onSuccess { _toastMessage.value = "Subject removed." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to remove subject." }
        }
    }

    fun addChapter(subjectId: String, title: String, difficulty: ChapterDifficulty, note: String) {
        viewModelScope.launch {
            repository.addChapter(subjectId, title, difficulty, note, currentChapters().size)
                .onSuccess { _toastMessage.value = "Chapter added!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to add chapter." }
        }
    }

    fun updateChapter(chapterId: String, title: String, difficulty: ChapterDifficulty, note: String) {
        viewModelScope.launch {
            repository.updateChapter(chapterId, title, difficulty, note)
                .onSuccess { _toastMessage.value = "Chapter updated." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update chapter." }
        }
    }

    fun deleteChapter(chapterId: String) {
        viewModelScope.launch {
            repository.deleteChapter(chapterId)
                .onSuccess { _toastMessage.value = "Chapter deleted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete chapter." }
        }
    }

    fun toggleStage(chapter: Chapter, stage: ChapterStage) {
        viewModelScope.launch {
            val willComplete = when (stage) {
                ChapterStage.ONESHOT -> !chapter.oneshotDone
                ChapterStage.NOTES -> !chapter.notesDone
                ChapterStage.DPP -> !chapter.dppDone
                ChapterStage.PYQS -> !chapter.pyqsDone
            }
            repository.toggleChapterStage(chapter, stage, currentProfile(), currentChapters())
                .onSuccess {
                    if (willComplete && chapter.completedStages == 3) {
                        _toastMessage.value = "Chapter Mastered: ${chapter.title}!"
                    }
                }
                .onFailure {
                    _toastMessage.value = it.localizedMessage ?: "Failed to update stage."
                }
        }
    }

    fun addDailyGoal(title: String, chapterTitle: String = "") {
        viewModelScope.launch {
            repository.addDailyGoal(title, chapterTitle)
                .onSuccess { _toastMessage.value = "Daily goal added!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to add goal." }
        }
    }

    fun toggleDailyGoal(goal: DailyGoal) {
        viewModelScope.launch {
            repository.toggleDailyGoal(goal)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to toggle goal." }
        }
    }

    fun deleteDailyGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteDailyGoal(goalId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete goal." }
        }
    }

    fun logStudyMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.logStudyMinutes(minutes, currentProfile())
                .onSuccess { _toastMessage.value = "Logged +$minutes mins of focused study!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to log study time." }
        }
    }
}
