package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.ArjunaAiRepository
import com.example.data.ArjunaLesson
import com.example.data.ArjunaMessage
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.LakshyaCard
import com.example.ui.theme.LocalLakshyaColors
import com.example.viewmodel.ArjunaStreamState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArjunaScreen(
    profile: UserProfile,
    messagesState: UiState<List<ArjunaMessage>>,
    lessonsState: UiState<List<ArjunaLesson>>,
    streamState: ArjunaStreamState,
    prefillPrompt: String?,
    onPrefillConsumed: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onMarkHelpful: (ArjunaMessage) -> Unit,
    onSubmitCorrection: (ArjunaMessage, String) -> Unit,
    onToggleLesson: (ArjunaLesson) -> Unit,
    onDeleteLesson: (String) -> Unit,
    onDismissError: () -> Unit
) {
    val extra = LocalLakshyaColors.current
    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val lessons = (lessonsState as? UiState.Success)?.data ?: emptyList()
    val activeLessonCount = lessons.count { it.isActive }

    var input by remember { mutableStateOf("") }
    var showMemorySheet by remember { mutableStateOf(false) }
    var correctingMessage by remember { mutableStateOf<ArjunaMessage?>(null) }
    var correctionText by remember { mutableStateOf("") }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val aiRepo = remember { ArjunaAiRepository() }
    val context = LocalContext.current

    var isScanningDoubt by remember { mutableStateOf(false) }
    var scannedSolution by remember { mutableStateOf<String?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val snapDoubtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = tempPhotoUri
        if (success && uri != null) {
            isScanningDoubt = true
            scanError = null
            scannedSolution = null
            scope.launch {
                try {
                    val fullBitmap = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val raw = BitmapFactory.decodeStream(stream) ?: return@use null
                            val maxDim = 1600
                            val scale = minOf(1f, maxDim.toFloat() / maxOf(raw.width, raw.height))
                            if (scale < 1f) {
                                Bitmap.createScaledBitmap(
                                    raw,
                                    (raw.width * scale).toInt(),
                                    (raw.height * scale).toInt(),
                                    true
                                )
                            } else {
                                raw
                            }
                        }
                    } ?: throw IllegalStateException("Could not read captured photo")

                    val answer = aiRepo.solveDoubtFromImage(
                        bitmap = fullBitmap,
                        examTrack = profile.examTrack,
                        questionHint = input.trim()
                    )
                    scannedSolution = answer
                } catch (e: Exception) {
                    scanError = e.localizedMessage ?: "Failed to solve image doubt"
                } finally {
                    isScanningDoubt = false
                }
            }
        }
    }

    LaunchedEffect(prefillPrompt) {
        if (!prefillPrompt.isNullOrBlank()) {
            input = prefillPrompt
            onPrefillConsumed()
        }
    }

    LaunchedEffect(messages.size, streamState.partialText) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column {
                    Text(
                        text = "Arjuna AI Mentor",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${profile.examTrack} • Adaptive Doubt Solver",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AssistChip(
                onClick = { showMemorySheet = true },
                label = { Text("Memory ($activeLessonCount)") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }

        // Quick Prompts Row
        val quickPrompts = listOf(
            "Explain with ${profile.examTrack} shortcut",
            "Give 3 PYQ-style practice questions",
            "Make a 15-min revision plan",
            "Common traps in this topic"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                SuggestionChip(
                    onClick = { input = prompt },
                    label = { Text(prompt, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        // Error Banner
        if (streamState.errorMessage != null) {
            LakshyaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = streamState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissError) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss")
                    }
                }
            }
        }

        // Chat Stream (Takes remaining vertical space above Composer)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && !streamState.isStreaming) {
                item {
                    LakshyaCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                            text = "Namaste ${profile.name.ifBlank { "Aspirant" }}!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ask any ${profile.examTrack} Physics, Chemistry, Maths, or Biology doubt—or tap the Camera button below to snap a photo of a question.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(messages, key = { it.id }) { msg ->
            val isUser = msg.role == "user"
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isUser) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = msg.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUser) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (!isUser) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onMarkHelpful(msg) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbUp,
                                        contentDescription = "Helpful",
                                        modifier = Modifier.size(16.dp),
                                        tint = if (msg.isHelpful) extra.emerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        correctingMessage = msg
                                        correctionText = ""
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Teach Arjuna",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (streamState.isStreaming) {
            item {
                LakshyaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Arjuna is thinking...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (streamState.partialText.isNotBlank()) {
                            Text(
                                text = streamState.partialText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }

    // Snap-a-Doubt Solution Card (Scrollable)
    if (isScanningDoubt || scannedSolution != null || scanError != null) {
        LakshyaCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Snap-a-Doubt Solution",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = {
                            scannedSolution = null
                            scanError = null
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close solution",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (isScanningDoubt) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Reading question & solving step-by-step...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else if (scanError != null) {
                    Text(
                        text = scanError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (scannedSolution != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = scannedSolution!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    // Composer Row (Always Visible at Bottom)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalIconButton(
            onClick = {
                val photoFile = File(context.cacheDir, "doubt_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    photoFile
                )
                tempPhotoUri = uri
                snapDoubtLauncher.launch(uri)
            },
            enabled = !isScanningDoubt
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Snap a doubt"
            )
        }

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text("Ask a doubt or snap a photo...") },
            shape = RoundedCornerShape(16.dp),
            maxLines = 3
        )

        FilledIconButton(
            onClick = {
                val trimmed = input.trim()
                if (trimmed.isNotEmpty() && !streamState.isStreaming) {
                    onSendPrompt(trimmed)
                    input = ""
                }
            },
            enabled = input.isNotBlank() && !streamState.isStreaming
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send"
            )
        }
    }
}

// Correction Dialog
if (correctingMessage != null) {
    AlertDialog(
        onDismissRequest = { correctingMessage = null },
        title = { Text("Teach Arjuna a Better Rule") },
        text = {
            OutlinedTextField(
                                value = correctionText,
                onValueChange = { correctionText = it },
                placeholder = { Text("e.g., Always show MHT-CET shortcut formula first") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = correctingMessage
                    if (target != null && correctionText.isNotBlank()) {
                        onSubmitCorrection(target, correctionText.trim())
                    }
                    correctingMessage = null
                }
            ) {
                Text("Save Rule")
            }
        },
        dismissButton = {
            TextButton(onClick = { correctingMessage = null }) {
                Text("Cancel")
            }
        }
    )
}

// Adaptive Memory Sheet
if (showMemorySheet) {
    ModalBottomSheet(onDismissRequest = { showMemorySheet = false }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Arjuna Adaptive Memory",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (lessons.isEmpty()) {
                Text(
                    text = "No custom rules saved yet. Tap the pencil icon on any AI reply to teach Arjuna your preferred style.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(lessons, key = { it.id }) { lesson ->
                        LakshyaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = lesson.ruleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = lesson.isActive,
                                    onCheckedChange = { onToggleLesson(lesson) }
                                )
                                IconButton(onClick = { onDeleteLesson(lesson.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete rule"
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
}
