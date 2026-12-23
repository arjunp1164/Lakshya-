package com.example.ui.screens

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Chapter
import com.example.data.PracticeQuestion
import com.example.ui.components.LakshyaCard
import com.example.ui.theme.LocalLakshyaColors
import com.example.viewmodel.PracticeQuestionState

@Composable
fun PracticeScreen(
    examTrack: String,
    subject: String,
    chapter: Chapter,
    questionState: PracticeQuestionState,
    onGenerateQuestion: (String) -> Unit,
    onBack: () -> Unit
) {
    val extra = LocalLakshyaColors.current
    var difficulty by remember { mutableStateOf("Medium") }
    var selectedOption by remember { mutableIntStateOf(-1) }
    var answered by remember { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    var answeredCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(questionState) {
        if (questionState is PracticeQuestionState.Ready) {
            selectedOption = -1
            answered = false
        }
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
                    Text(chapter.title, style = MaterialTheme.typography.headlineMedium)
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
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Choose difficulty", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Easy", "Medium", "Hard").forEach { level ->
                        FilterChip(
                            selected = difficulty == level,
                            onClick = { difficulty = level },
                            label = { Text(level) },
                            modifier = Modifier.testTag("practice_difficulty_${level.lowercase()}")
                        )
                    }
                }
            }
        }

        when (val state = questionState) {
            PracticeQuestionState.Idle -> item {
                Button(
                    onClick = { onGenerateQuestion(difficulty) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("generate_practice_question")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generate a practice question")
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
                        Button(onClick = { onGenerateQuestion(difficulty) }) {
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
                                    if (selectedOption == state.question.correctIndex) correctCount++
                                    answered = true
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
                            onClick = { onGenerateQuestion(difficulty) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("next_practice_question")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Next question")
                        }
                    }
                }
            }
        }
    }
}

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
    LakshyaCard(accentGlow = isCorrect) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (isCorrect) "Bullseye! Correct answer." else "Not quite — review the solution.",
                style = MaterialTheme.typography.titleMedium,
                color = if (isCorrect) extra.success else extra.warning
            )
            Text(
                "Answer: ${'A' + question.correctIndex}. ${question.options[question.correctIndex]}",
                style = MaterialTheme.typography.titleSmall
            )
            LinearProgressIndicator(
                progress = { if (isCorrect) 1f else 0.35f },
                color = if (isCorrect) extra.success else extra.warning,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Arjuna's explanation", style = MaterialTheme.typography.labelLarge, color = extra.primaryAccent)
            Text(question.explanation, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
