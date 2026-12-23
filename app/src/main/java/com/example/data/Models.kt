package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ChapterStage(val label: String, val shortLabel: String) {
    ONESHOT("Oneshot", "Oneshot"),
    NOTES("Notes", "Notes"),
    DPP("DPP", "DPP"),
    PYQS("PYQs", "PYQs")
}

enum class ChapterDifficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard"),
    HIGH_WEIGHT("High Weight");

    companion object {
        fun fromRaw(raw: String?): ChapterDifficulty =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class GroupMessageTag(val label: String) {
    DISCUSSION("Discussion"),
    DOUBT("Doubt"),
    RESOURCE("Resource"),
    STRATEGY("Strategy"),
    WIN("Win");

    companion object {
        fun fromRaw(raw: String?): GroupMessageTag =
            entries.firstOrNull { it.name == raw } ?: DISCUSSION
    }
}

enum class LeaderboardSort {
    STREAK, STAGES, FOCUS
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val inviteCode: String = "",
    val academicLevel: String = "Class 12",
    val examTrack: String = "JEE Main",
    val targetDateText: String = "2027-01-24",
    val dailyGoalHours: Long = 6L,
    val themeId: String = "ARCHER_GOLD",
    val streakDays: Long = 0L,
    val longestStreak: Long = 0L,
    val lastActiveDate: String = "",
    val totalFocusMinutes: Long = 0L,
    val totalStagesCompleted: Long = 0L,
    val reminderEnabled: Boolean = false,
    val reminderHour: Long = 19L,
    val reminderMinute: Long = 0L,
    val reminderMessage: String = "Stay locked on your Lakshya target today!",
    val friendUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val examTrack: String = "",
    val inviteCode: String = "",
    val streakDays: Long = 0L,
    val stagesCompleted: Long = 0L,
    val focusMinutes: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorIndex: Long = 0L,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Chapter(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val difficulty: String = "MEDIUM",
    val note: String = "",
    val targetDateText: String = "",
    val oneshotDone: Boolean = false,
    val notesDone: Boolean = false,
    val dppDone: Boolean = false,
    val pyqsDone: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val completedStages: Int
        get() = (if (oneshotDone) 1 else 0) +
            (if (notesDone) 1 else 0) +
            (if (dppDone) 1 else 0) +
            (if (pyqsDone) 1 else 0)

    val progressFraction: Float get() = completedStages / 4f
    val fullyMastered: Boolean get() = completedStages == 4
}

@Keep
@IgnoreExtraProperties
data class DailyGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val dateKey: String = "",
    val completed: Boolean = false,
    val chapterTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val minutes: Long = 0L,
    val sessions: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArjunaMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "USER",
    val text: String = "",
    val feedback: String = "NONE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArjunaLesson(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "Strategy",
    val mistakeSummary: String = "",
    val correctionText: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PracticeQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val examTrack: String = "",
    val subject: String = "",
    val topic: String = "",
    val difficulty: String = "Medium"
)

data class PracticeTopicStats(
    val examTrack: String,
    val subject: String,
    val topic: String,
    val answered: Int,
    val correct: Int
) {
    val accuracyPercent: Int get() = if (answered == 0) 0 else correct * 100 / answered
}

data class MistakeReviewItem(
    val question: PracticeQuestion,
    val wrongAnswerIndex: Int,
    val dueAtMillis: Long,
    val intervalDays: Int
)

data class PracticeStudySummary(
    val answered: Int = 0,
    val correct: Int = 0,
    val dueReviews: Int = 0,
    val topics: List<PracticeTopicStats> = emptyList()
) {
    val accuracyPercent: Int get() = if (answered == 0) 0 else correct * 100 / answered
}

@Keep
@IgnoreExtraProperties
data class StudyGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val examTrack: String = "",
    val description: String = "",
    val joinCode: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupMessage(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val tag: String = "DISCUSSION",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val examTrack: String = "",
    val joinCode: String = "",
    val hostUid: String = "",
    val openRoom: Boolean = true,
    val memberUids: List<String> = emptyList(),
    val timerStatus: String = "IDLE",
    val timerPhase: String = "FOCUS",
    val focusMinutes: Long = 25L,
    val breakMinutes: Long = 5L,
    val phaseEndsAtMillis: Long = 0L,
    val remainingMillisWhenPaused: Long = 25L * 60L * 1000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomParticipant(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val examTrack: String = "",
    val statusText: String = "Deep Focus",
    val openRoom: Boolean = true,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val lastActiveAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val kind: String = "CHAT",
    val openRoom: Boolean = true,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class MilestoneItem(
    val key: String,
    val title: String,
    val description: String,
    val current: Int,
    val target: Int
) {
    val unlocked: Boolean get() = current >= target
    val progress: Float get() = if (target <= 0) 0f else (current.toFloat() / target).coerceIn(0f, 1f)
}
