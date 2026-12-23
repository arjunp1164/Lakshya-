package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArjunaAiRepository
import com.example.data.ArjunaLesson
import com.example.data.ArjunaMessage
import com.example.data.Chapter
import com.example.data.LakshyaRepository
import com.example.data.PracticeQuestion
import com.example.data.PracticeStudyRepository
import com.example.data.PracticeStudySummary
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.extractRootFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ArjunaStreamState {
    data object Idle : ArjunaStreamState
    data object Thinking : ArjunaStreamState
    data class Streaming(val partialText: String) : ArjunaStreamState
    data class Error(val message: String) : ArjunaStreamState
}

sealed interface PracticeQuestionState {
    data object Idle : PracticeQuestionState
    data object Loading : PracticeQuestionState
    data class Ready(val question: PracticeQuestion, val isReview: Boolean = false) : PracticeQuestionState
    data class Error(val message: String) : PracticeQuestionState
}

class ArjunaViewModel(
    private val uid: String,
    private val lakshyaRepo: LakshyaRepository,
    private val practiceStudyRepo: PracticeStudyRepository,
    private val aiRepo: ArjunaAiRepository = ArjunaAiRepository()
) : ViewModel() {

    private fun aiFailureMessage(error: Exception, fallback: String): String {
        val messages = generateSequence<Throwable>(error) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()
        return if ("app check" in messages || "attestation" in messages) {
            "Firebase App Check rejected this build. The Firebase project owner must register this app's debug token before Arjuna can connect."
        } else {
            error.localizedMessage ?: fallback
        }
    }

    val messagesState: StateFlow<UiState<List<ArjunaMessage>>> = lakshyaRepo.observeArjunaMessages(uid)
        .map<List<ArjunaMessage>, UiState<List<ArjunaMessage>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error(extractRootFirestoreMessage(error, "Failed to load chat history")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val lessonsState: StateFlow<UiState<List<ArjunaLesson>>> = lakshyaRepo.observeArjunaLessons(uid)
        .map<List<ArjunaLesson>, UiState<List<ArjunaLesson>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error(extractRootFirestoreMessage(error, "Failed to load Arjuna memory")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _streamState = MutableStateFlow<ArjunaStreamState>(ArjunaStreamState.Idle)
    val streamState: StateFlow<ArjunaStreamState> = _streamState.asStateFlow()

    private val _practiceQuestion = MutableStateFlow<PracticeQuestionState>(PracticeQuestionState.Idle)
    val practiceQuestion: StateFlow<PracticeQuestionState> = _practiceQuestion.asStateFlow()
    private val _practiceSummary = MutableStateFlow(practiceStudyRepo.summary())
    val practiceSummary: StateFlow<PracticeStudySummary> = _practiceSummary.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    fun consumeToast() { _toast.value = null }

    fun generatePracticeQuestion(
        examTrack: String,
        subject: String,
        topic: String,
        difficulty: String
    ) {
        if (_practiceQuestion.value is PracticeQuestionState.Loading) return
        viewModelScope.launch {
            _practiceQuestion.value = PracticeQuestionState.Loading
            if (!practiceStudyRepo.hasInternetConnection()) {
                val cached = practiceStudyRepo.nextCachedQuestion(examTrack, subject, topic, difficulty)
                _practiceQuestion.value = if (cached != null) {
                    PracticeQuestionState.Ready(cached)
                } else {
                    PracticeQuestionState.Error(
                        "No offline questions are saved for this topic yet. Connect to the internet once to create a practice set."
                    )
                }
                return@launch
            }
            try {
                val question = aiRepo.generatePracticeQuestion(examTrack, subject, topic, difficulty)
                    .copy(
                        examTrack = examTrack,
                        subject = subject,
                        topic = topic,
                        difficulty = difficulty
                    )
                practiceStudyRepo.cacheQuestion(question)
                _practiceQuestion.value = PracticeQuestionState.Ready(question)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ArjunaVM", "Practice question generation failed", e)
                val cached = practiceStudyRepo.nextCachedQuestion(examTrack, subject, topic, difficulty)
                _practiceQuestion.value = if (cached != null) {
                    PracticeQuestionState.Ready(cached)
                } else {
                    PracticeQuestionState.Error(
                        aiFailureMessage(
                            e,
                            "ARJUNA couldn't create a question. Check your connection and try again."
                        )
                    )
                }
            }
        }
    }

    fun loadNextMistakeReview() {
        val review = practiceStudyRepo.nextDueReview()
        _practiceQuestion.value = if (review != null) {
            PracticeQuestionState.Ready(review.question, isReview = true)
        } else {
            PracticeQuestionState.Error("No mistake reviews are due yet. New mistakes become available tomorrow.")
        }
    }

    fun recordPracticeAnswer(question: PracticeQuestion, selectedIndex: Int, isReview: Boolean) {
        practiceStudyRepo.recordAnswer(question, selectedIndex, isReview)
        _practiceSummary.value = practiceStudyRepo.summary()
    }

    fun clearPracticeQuestion() {
        _practiceQuestion.value = PracticeQuestionState.Idle
    }

    fun dismissError() {
        if (_streamState.value is ArjunaStreamState.Error) {
            _streamState.value = ArjunaStreamState.Idle
        }
    }

    fun sendPrompt(
        prompt: String,
        profile: UserProfile?,
        chapters: List<Chapter>
    ) {
        val clean = prompt.trim()
        if (clean.isBlank()) return
        val history = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val lessons = (lessonsState.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _streamState.value = ArjunaStreamState.Thinking
            lakshyaRepo.saveArjunaMessage("USER", clean)

            try {
                val reply = aiRepo.streamReply(
                    historyMessages = history,
                    userPrompt = clean,
                    profile = profile,
                    chapters = chapters,
                    lessons = lessons,
                    onPartialText = { partial ->
                        _streamState.value = ArjunaStreamState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    lakshyaRepo.saveArjunaMessage("ARJUNA", reply)
                    _streamState.value = ArjunaStreamState.Idle
                } else {
                    _streamState.value = ArjunaStreamState.Error("ARJUNA returned an empty reply. Try rephrasing your question.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("ArjunaVM", "AI timed out", e)
                _streamState.value = ArjunaStreamState.Error("ARJUNA took too long to reply. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ArjunaVM", "AI call failed", e)
                _streamState.value = ArjunaStreamState.Error(
                    aiFailureMessage(
                        e,
                        "ARJUNA couldn't respond right now. Check connection and try again."
                    )
                )
            }
        }
    }

    fun markHelpful(message: ArjunaMessage) {
        viewModelScope.launch {
            lakshyaRepo.updateArjunaMessageFeedback(message.id, "HELPFUL")
                .onSuccess { _toast.value = "Thanks! ARJUNA noted what worked well." }
                .onFailure { _toast.value = it.localizedMessage ?: "Could not save feedback." }
        }
    }

    fun submitCorrection(
        message: ArjunaMessage,
        category: String,
        mistakeSummary: String,
        correctionText: String,
        retryNow: Boolean,
        profile: UserProfile?,
        chapters: List<Chapter>
    ) {
        viewModelScope.launch {
            lakshyaRepo.updateArjunaMessageFeedback(message.id, "CORRECTED")
            lakshyaRepo.saveArjunaLesson(category, mistakeSummary, correctionText)
                .onSuccess {
                    _toast.value = "Lesson saved! ARJUNA won't repeat this mistake."
                    if (retryNow) {
                        sendPrompt(
                            prompt = "Please re-answer your previous response applying my correction: $correctionText",
                            profile = profile,
                            chapters = chapters
                        )
                    }
                }
                .onFailure {
                    _toast.value = it.localizedMessage ?: "Could not save lesson."
                }
        }
    }

    fun toggleLesson(lesson: ArjunaLesson) {
        viewModelScope.launch {
            lakshyaRepo.toggleArjunaLesson(lesson)
                .onFailure { _toast.value = it.localizedMessage ?: "Failed to update lesson." }
        }
    }

    fun deleteLesson(lessonId: String) {
        viewModelScope.launch {
            lakshyaRepo.deleteArjunaLesson(lessonId)
                .onSuccess { _toast.value = "Memory lesson removed." }
                .onFailure { _toast.value = it.localizedMessage ?: "Failed to remove lesson." }
        }
    }
}
