package com.example.ui.screens

import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.example.data.Chapter
import com.example.data.PracticeQuestion
import com.example.data.PracticeStudySummary
import com.example.ui.components.LakshyaCard
import com.example.ui.theme.LocalLakshyaColors
import com.example.viewmodel.PracticeQuestionState

@Composable
fun PracticeScreen(
    examTrack: String,
    subject: String,
    chapter: Chapter,
    questionState: PracticeQuestionState,
    studySummary: PracticeStudySummary,
    onGenerateQuestion: (String) -> Unit,
    onLoadMistakeReview: () -> Unit,
    onRecordAnswer: (PracticeQuestion, Int, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val extra = LocalLakshyaColors.current
    val reviewTopic = (questionState as? PracticeQuestionState.Ready)
        ?.takeIf { it.isReview }
        ?.question
        ?.topic
    var difficulty by remember { mutableStateOf("Medium") }
    var selectedOption by remember { mutableIntStateOf(-1) }
    var answered by remember { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    var answeredCount by remember { mutableIntStateOf(0) }
    var timedMock by remember { mutableStateOf(false) }
    var mockStartedAt by remember { mutableStateOf<Long?>(null) }
    var mockFinished by remember { mutableStateOf(false) }
    var remainingMillis by remember { mutableLongStateOf(MOCK_DURATION_MILLIS) }
    var showFlashcards by remember { mutableStateOf(false) }

    LaunchedEffect(mockStartedAt, mockFinished) {
        val startedAt = mockStartedAt ?: return@LaunchedEffect
        while (!mockFinished) {
            remainingMillis = (MOCK_DURATION_MILLIS - (System.currentTimeMillis() - startedAt))
                .coerceAtLeast(0L)
            if (remainingMillis == 0L) {
                mockFinished = true
                break
            }
            delay(1000)
        }
    }

    LaunchedEffect(questionState) {
        if (questionState is PracticeQuestionState.Ready) {
            selectedOption = -1
            answered = false
        }
    }
    val generateQuestion = {
        if (mockFinished) {
            answeredCount = 0
            correctCount = 0
            remainingMillis = MOCK_DURATION_MILLIS
            mockStartedAt = null
            mockFinished = false
        }
        if (timedMock && mockStartedAt == null) {
            mockStartedAt = System.currentTimeMillis()
        }
        onGenerateQuestion(difficulty)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            OutlinedButton(onClick = onBack, modifier = Modifier.testTag("practice_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Back to syllabus")
            }
        }
                item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showFlashcards,
                    onClick = { showFlashcards = false },
                    label = { Text("MCQ Practice", maxLines = 1) }
                )
                FilterChip(
                    selected = showFlashcards,
                    onClick = { showFlashcards = true },
                    label = { Text("Formula Flashcards", maxLines = 1) }
                )
            }
        }

        if (showFlashcards) {
            item {
                FormulaFlashcardDeck(
                    chapterTitle = chapter.title,
                    rawNotes = chapter.note,
                    onClose = { showFlashcards = false }
                )
            }
        }
    
        item {
            LakshyaCard(accentGlow = true) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "$examTrack • $subject",
                        style = MaterialTheme.typography.labelLarge,
                        color = extra.primaryAccent
                    )
                    Text(
                        reviewTopic?.let { "Mistake review • $it" } ?: chapter.title,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        "Original AI-generated practice — not copied past-paper questions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Session score: $correctCount / $answeredCount",
                        style = MaterialTheme.typography.titleMedium,
                        color = extra.secondaryAccent
                    )
                    if (timedMock && mockStartedAt != null && !mockFinished) {
                        Text(
                            "Timed mock • ${answeredCount + 1}/$MOCK_QUESTION_COUNT questions • " +
                                "%02d:%02d remaining".format(
                                    (remainingMillis / 60_000).toInt(),
                                    ((remainingMillis % 60_000) / 1000).toInt()
                                ),
                            style = MaterialTheme.typography.labelLarge,
                            color = extra.warning
                        )
                    }
                }
            }
        }
        item {
            LakshyaCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Your study progress • ${studySummary.accuracyPercent}% accuracy",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "${studySummary.answered} answers saved on this device · " +
                            "${studySummary.dueReviews} mistake reviews due",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    studySummary.topics.take(3).forEach { topic ->
                        Text(
                            "${topic.topic}: ${topic.correct}/${topic.answered} correct (${topic.accuracyPercent}%)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (studySummary.dueReviews > 0) {
                        OutlinedButton(
                            onClick = {
                                timedMock = false
                                mockStartedAt = null
                                mockFinished = false
                                onLoadMistakeReview()
                            },
                            modifier = Modifier.testTag("review_mistakes_button")
                        ) {
                            Text("Review ${studySummary.dueReviews} due mistake(s)")
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Session type", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !timedMock,
                        onClick = {
                            if (questionState !is PracticeQuestionState.Ready || answered || mockFinished) {
                                timedMock = false
                                mockStartedAt = null
                                mockFinished = false
                                answeredCount = 0
                                correctCount = 0
                            }
                        },
                        label = { Text("Practice") }
                    )
                    FilterChip(
                        selected = timedMock,
                        onClick = {
                            if (questionState !is PracticeQuestionState.Ready || answered || mockFinished) {
                                timedMock = true
                                mockStartedAt = null
                                mockFinished = false
                                remainingMillis = MOCK_DURATION_MILLIS
                                answeredCount = 0
                                correctCount = 0
                            }
                        },
                        label = { Text("15-minute mock · 10 questions") },
                        modifier = Modifier.testTag("timed_mock_mode")
                    )
                }
                Text("Choose difficulty", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Easy", "Medium", "Hard").forEach { level ->
                        FilterChip(
                            selected = difficulty == level,
                            onClick = { difficulty = level },
                            enabled = (questionState !is PracticeQuestionState.Ready || answered || mockFinished) &&
                                mockStartedAt == null,
                            label = { Text(level) },
                            modifier = Modifier.testTag("practice_difficulty_${level.lowercase()}")
                        )
                    }
                }
            }
        }

        if (timedMock && mockFinished) {
            item {
                LakshyaCard(accentGlow = true) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Mock complete", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Score: $correctCount / $answeredCount",
                            style = MaterialTheme.typography.titleLarge,
                            color = extra.secondaryAccent
                        )
                        Text("Your answers and topic analytics are saved on this device.")
                        Button(onClick = generateQuestion) {
                            Text("Start another mock")
                        }
                    }
                }
            }
        } else when (val state = questionState) {
            PracticeQuestionState.Idle -> item {
                Button(
                    onClick = generateQuestion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("generate_practice_question")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (timedMock) "Start timed mock" else "Generate a practice question")
                }
            }
            PracticeQuestionState.Loading -> item {
                LakshyaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Arjuna is preparing an original $difficulty question…")
                    }
                }
            }
            is PracticeQuestionState.Error -> item {
                LakshyaCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = generateQuestion) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Try again")
                        }
                    }
                }
            }
            is PracticeQuestionState.Ready -> {
                item {
                    QuestionCard(
                        question = state.question,
                        selectedOption = selectedOption,
                        answered = answered,
                        onSelect = { selectedOption = it }
                    )
                }
                if (!answered) {
                    item {
                        Button(
                            onClick = {
                                if (selectedOption in state.question.options.indices) {
                                    answeredCount++
                                    val isCorrect = selectedOption == state.question.correctIndex
                                    if (isCorrect) correctCount++
                                    onRecordAnswer(state.question, selectedOption, state.isReview)
                                    answered = true
                                    if (timedMock && answeredCount >= MOCK_QUESTION_COUNT) {
                                        mockFinished = true
                                    }
                                }
                            },
                            enabled = selectedOption in state.question.options.indices,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("check_practice_answer")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Check answer")
                        }
                    }
                } else {
                    item {
                        AnswerExplanation(
                            question = state.question,
                            selectedOption = selectedOption
                        )
                    }
                    item {
                        Button(
                            onClick = generateQuestion,
                            enabled = !mockFinished,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("next_practice_question")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (state.isReview) "Continue practice"
                                else if (timedMock) "Next mock question"
                                else "Next question"
                            )
                        }

                    }
                }
            }
        }
    }
}

private const val MOCK_QUESTION_COUNT = 10
private const val MOCK_DURATION_MILLIS = 15 * 60 * 1000L

@Composable
private fun QuestionCard(
    question: PracticeQuestion,
    selectedOption: Int,
    answered: Boolean,
    onSelect: (Int) -> Unit
) {
    val extra = LocalLakshyaColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LakshyaCard {
            Text(
                question.question,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(18.dp)
            )
        }
        question.options.forEachIndexed { index, option ->
            val selected = index == selectedOption
            val correct = answered && index == question.correctIndex
            val wrongSelection = answered && selected && !correct
            val borderColor = when {
                correct -> extra.success
                wrongSelection -> extra.danger
                selected -> extra.primaryAccent
                else -> extra.cardBorder
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) extra.primaryAccent.copy(alpha = 0.12f) else extra.surfaceElevated,
                border = BorderStroke(if (selected || correct) 2.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !answered) { onSelect(index) }
                    .testTag("practice_option_$index")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${'A' + index}.", fontWeight = FontWeight.Bold, color = extra.primaryAccent)
                    Text(option, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun AnswerExplanation(question: PracticeQuestion, selectedOption: Int) {
    val extra = LocalLakshyaColors.current
    val isCorrect = selectedOption == question.correctIndex
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    var copiedPrompt by remember(question, selectedOption) { mutableStateOf(false) }

    LakshyaCard(accentGlow = isCorrect) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (isCorrect) "Bullseye! Correct answer." else "Missed this one — saved to Mistake Vault",
                style = MaterialTheme.typography.titleMedium,
                color = if (isCorrect) extra.success else MaterialTheme.colorScheme.error
            )
            Text(
                "Answer: ${'A' + question.correctIndex}" +
                    if (!isCorrect && selectedOption >= 0) "  •  You picked: ${'A' + selectedOption}" else "",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            LinearProgressIndicator(
                progress = { if (isCorrect) 1f else 0.35f },
                color = if (isCorrect) extra.success else extra.primaryAccent,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Arjuna's explanation",
                style = MaterialTheme.typography.labelLarge,
                color = extra.primaryAccent
            )
            Text(
                question.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!isCorrect) {
                OutlinedButton(
                    onClick = {
                        val pickedLabel = if (selectedOption >= 0) "${'A' + selectedOption}" else "None"
                        val correctLabel = "${'A' + question.correctIndex}"
                        val diagnosticPrompt =
                            "I got this ${question.topic} question wrong. I picked option $pickedLabel instead of $correctLabel. " +
                                "Explain the exact concept trap I fell into and give me 1 quick trick so I never miss it again:\n\n" +
                                question.question
                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(diagnosticPrompt))
                        copiedPrompt = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = androidx.compose.foundation.BorderStroke(1.dp, extra.primaryAccent.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = extra.primaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (copiedPrompt) "Prompt copied! Open Arjuna & paste"
                        else "Ask Arjuna Why I Missed This"
                    )
                }
            }
        }
    }
}
@Composable
private fun FormulaFlashcardDeck(
    chapterTitle: String,
    rawNotes: String,
    onClose: () -> Unit
) {
    val extra = LocalLakshyaColors.current
    val cards = remember(rawNotes) {
        rawNotes.lines()
            .map { it.replace(Regex("^\\[\\d{1,2}:\\d{2}(:\\d{2})?\\]\\s*"), "").trim() }
            .filter { it.isNotBlank() }
            .ifEmpty {
                listOf(
                    "Core definitions & fundamental laws of $chapterTitle",
                    "Key formulas, units & dimensional checks for $chapterTitle",
                    "Common exam traps & boundary conditions in $chapterTitle"
                )
            }
    }
    var index by remember { mutableStateOf(0) }
    var flipped by remember { mutableStateOf(false) }

    LakshyaCard(accentGlow = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Flashcard ${index + 1} of ${cards.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = extra.primaryAccent
                )
                TextButton(onClick = onClose) {
                    Text("Close")
                }
            }

            Surface(
                onClick = { flipped = !flipped },
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = if (flipped) cards[index] else "Tap card to reveal Formula / Note #${index + 1}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        flipped = false
                        index = (index + 1) % cards.size
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Review Again", maxLines = 1)
                }
                Button(
                    onClick = {
                        flipped = false
                        index = (index + 1) % cards.size
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Mastered ✓", maxLines = 1)
                }
            }
        }
    }
}
