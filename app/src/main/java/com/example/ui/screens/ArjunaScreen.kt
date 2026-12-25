package com.example.ui.screens

import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.ui.components.ArjunaFormattedMessage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ArjunaLesson
import com.example.data.ArjunaMessage
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.LakshyaCard
import com.example.ui.theme.LocalLakshyaColors
import com.example.viewmodel.ArjunaStreamState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onSubmitCorrection: (ArjunaMessage, String, String, String, Boolean) -> Unit,
    onToggleLesson: (ArjunaLesson) -> Unit,
    onDeleteLesson: (String) -> Unit,
    onDismissError: () -> Unit
) {
    val extra = LocalLakshyaColors.current
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val lessons = (lessonsState as? UiState.Success)?.data.orEmpty()
    val activeLessonCount = lessons.count { it.active }

    var input by remember { mutableStateOf("") }
    var showMemorySheet by remember { mutableStateOf(false) }
    var correctingMessage by remember { mutableStateOf<ArjunaMessage?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val aiRepo = remember { com.example.data.ArjunaAiRepository() }
    var isScanningDoubt by remember { mutableStateOf(false) }
    var scannedSolution by remember { mutableStateOf<String?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }

    val context = androidx.compose.ui.platform.LocalContext.current
    var tempPhotoUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val snapDoubtLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = tempPhotoUri
        if (success && uri != null) {
            isScanningDoubt = true
            scanError = null
            scannedSolution = null
            scope.launch {
                try {
                    val fullBitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val raw = android.graphics.BitmapFactory.decodeStream(stream) ?: return@use null
                            val maxDim = 1600
                            val scale = minOf(1f, maxDim.toFloat() / maxOf(raw.width, raw.height))
                            if (scale < 1f) {
                                android.graphics.Bitmap.createScaledBitmap(
                                    raw,
                                    (raw.width * scale).toInt(),
                                    (raw.height * scale).toInt(),
                                    true
                                )
                            } else raw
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
            onSendPrompt(prefillPrompt)
            onPrefillConsumed()
        }
    }

    LaunchedEffect(messages.size, streamState) {
        val totalItems = messages.size + if (streamState is ArjunaStreamState.Streaming || streamState is ArjunaStreamState.Thinking) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    val quickPrompts = remember(profile.examTrack) {
        listOf(
            "How do I use all features of Lakshya?",
            "Build me a 7-day ${profile.examTrack} revision plan",
            "Which of my incomplete chapters should I tackle first?",
            "Give me tips to master DPP & PYQs faster"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ARJUNA Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_arjuna_avatar),
                contentDescription = "ARJUNA AI Mentor",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("ARJUNA AI", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Adapts to ${profile.examTrack} • $activeLessonCount learned lessons",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.primaryAccent
                )
            }
            OutlinedButton(
                onClick = { showMemorySheet = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("arjuna_memory_button")
            ) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Memory")
            }
        }
        // Quick Prompts Row
        LazyRow(
           modifier = Modifier
               .fillMaxWidth()
               .padding(vertical = 4.dp),
           horizontalArrangement = Arrangement.spacedBy(8.dp),
           contentPadding = PaddingValues(horizontal = 2.dp)
       ) {
           items(quickPrompts) { prompt ->
               val isReady = streamState is ArjunaStreamState.Idle || streamState !is ArjunaStreamState.Streaming

               Surface(
                   onClick = {
                       if (isReady) {
                           onSendPrompt(prompt)
                       }
                   },
                   enabled = isReady,
                   shape = CircleShape,
                   color = extra.primaryAccent.copy(alpha = 0.12f),
                   border = BorderStroke(
                      width = 1.dp,
                      color = extra.primaryAccent.copy(alpha = if (isReady) 0.45f else 0.15f)
                   )
               ) {
                   Row(
                       modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                       verticalAlignment = Alignment.CenterVertically,
                       horizontalArrangement = Arrangement.spacedBy(6.dp)
                   ) {
                       Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = extra.primaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                             text = prompt,
                             style = MaterialTheme.typography.labelMedium,
                             color = MaterialTheme.colorScheme.onSurface,
                             maxLines = 1
                        )
                     }
                  }
              } 
        }
        // Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamState is ArjunaStreamState.Idle) {
                item {
                    LakshyaCard(accentGlow = true) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Aim steady, ${profile.displayName.substringBefore(" ")}.",
                                style = MaterialTheme.typography.titleMedium,
                                color = extra.primaryAccent
                            )
                            Text(
                                text = "Ask me how to use Lakshya, solve exam doubts, or plan your week. If I ever miss the mark, tap \"Correct Me\" below my reply — I save that lesson to my Memory and improve permanently!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.sender == "USER"
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        ),
                        color = if (isUser) extra.primaryAccent.copy(alpha = 0.22f) else extra.surfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isUser) extra.primaryAccent.copy(alpha = 0.5f) else extra.cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth(0.92f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isUser) "You" else "ARJUNA",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser) extra.primaryAccent else extra.stageOneshot
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                         if (isUser) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            ArjunaFormattedMessage(rawText = msg.text)
                        }


                            if (!isUser) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = msg.feedback == "HELPFUL",
                                        onClick = { onMarkHelpful(msg) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(14.dp))
                                        },
                                        label = { Text(if (msg.feedback == "HELPFUL") "Helpful" else "Good") }
                                    )
                                    FilterChip(
                                        selected = msg.feedback == "CORRECTED",
                                        onClick = { correctingMessage = msg },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                        },
                                        label = { Text(if (msg.feedback == "CORRECTED") "Corrected" else "Correct Me") }
                                    )
                                }
                     Spacer(modifier = Modifier.height(6.dp))
                     Row( 
                         modifier = Modifier.horizontalScroll(rememberScrollState()),
                         horizontalArrangement = Arrangement.spacedBy(8.dp)
                     ) {
                         val quickPrompts = listOf(
                             "⚡ Shortcut" to "Give me a fast JEE shortcut or elimination trick for this problem.",
                             "📝 Similar PYQ" to "Give me one similar JEE Main level practice question on this exact concept.",
                             "🔍 Simpler" to "Explain the hardest step above in simpler words."
                         )
                         quickPrompts.forEach { (label, promptText) ->
                             SuggestionChip(
                                 onClick = { onSendPrompt(promptText) },
                                 label = { Text(label, fontSize = 12.sp) }
                             )
                         }
                     }
                     
                            }
                        }
                    }
                }
            }

            if (streamState is ArjunaStreamState.Thinking) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extra.surfaceElevated,
                        border = BorderStroke(1.dp, extra.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("ARJUNA is thinking...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (streamState is ArjunaStreamState.Streaming) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extra.surfaceElevated,
                        border = BorderStroke(1.dp, extra.primaryAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(0.92f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("ARJUNA", style = MaterialTheme.typography.labelSmall, color = extra.primaryAccent)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(streamState.partialText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (streamState is ArjunaStreamState.Error) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extra.danger.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, extra.danger.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = streamState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.danger,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissError) { Text("Dismiss") }
                        }
                    }
                }
            }
        }
        if (isScanningDoubt || scannedSolution != null || scanError != null) {
            LakshyaCard(accentGlow = true) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isScanningDoubt) "Scanning doubt image..." else "Snap-a-Doubt Solution",
                            style = MaterialTheme.typography.titleSmall,
                            color = extra.primaryAccent
                        )
                        if (!isScanningDoubt) {
                            TextButton(onClick = { scannedSolution = null; scanError = null }) {
                                Text("Close")
                            }
                        }
                    }
                    if (isScanningDoubt) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (scanError != null) {
                        Text(scanError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                        } else if (scannedSolution != null) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .verticalScroll(androidx.compose.foundation.rememberScrollState())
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
        
        // Composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
                        IconButton(
                                    onClick = {
                        val photoFile = java.io.File(context.cacheDir, "doubt_${System.currentTimeMillis()}.jpg")
                        val uri = androidx.core.content.FileProvider.getUriForFile(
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
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = "Snap a doubt",
                    tint = extra.primaryAccent
                )
                        }
            OutlinedTextField(
                value = input,
                onValueChange = { if (it.length <= 1000) input = it },
                placeholder = { Text("Ask ARJUNA anything...") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("arjuna_prompt_input")
            )
            IconButton(
                onClick = {
                    val busy = streamState is ArjunaStreamState.Thinking || streamState is ArjunaStreamState.Streaming
                    if (!busy && input.isNotBlank()) {
                        onSendPrompt(input)
                        input = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(extra.primaryAccent)
                    .testTag("arjuna_send_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send prompt to Arjuna",
                    tint = extra.accentPreset.onPrimary
                )
            }
        }
    }

    // Mistake-Correction Feedback Dialog
    if (correctingMessage != null) {
        val target = correctingMessage!!
        var category by remember { mutableStateOf("Accuracy") }
        var mistakeSummary by remember { mutableStateOf("") }
        var correctionText by remember { mutableStateOf("") }
        var retryNow by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { correctingMessage = null },
            title = { Text("Teach ARJUNA from this mistake") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Accuracy", "Depth", "Strategy", "Tone", "Syllabus").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = mistakeSummary,
                        onValueChange = { if (it.length <= 300) mistakeSummary = it },
                        label = { Text("What went wrong?") },
                        placeholder = { Text("e.g., Skipped key formulas") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = correctionText,
                        onValueChange = { if (it.length <= 500) correctionText = it },
                        label = { Text("What should ARJUNA do instead?") },
                        placeholder = { Text("e.g., Always show step-by-step derivations") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Re-answer immediately", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = retryNow, onCheckedChange = { retryNow = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (correctionText.isNotBlank()) {
                            onSubmitCorrection(
                                target,
                                category,
                                mistakeSummary.ifBlank { "Needs better alignment" },
                                correctionText,
                                retryNow
                            )
                            correctingMessage = null
                        }
                    }
                ) { Text("Save Lesson") }
            },
            dismissButton = { TextButton(onClick = { correctingMessage = null }) { Text("Cancel") } }
        )
    }

    // Memory / Lessons Learned Modal Sheet
    if (showMemorySheet) {
        ModalBottomSheet(onDismissRequest = { showMemorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("ARJUNA's Learned Memory", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Active lessons are automatically injected into every prompt so ARJUNA never repeats past mistakes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (lessons.isEmpty()) {
                    Text(
                        text = "No corrections recorded yet. Tap \"Correct Me\" on any ARJUNA reply to start teaching it your preferences!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textMuted,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(280.dp)
                    ) {
                        items(lessons, key = { it.id }) { lesson ->
                            LakshyaCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lesson.category, style = MaterialTheme.typography.labelSmall, color = extra.primaryAccent)
                                        Text("Avoid: ${lesson.mistakeSummary}", style = MaterialTheme.typography.bodySmall)
                                        Text("Instead: ${lesson.correctionText}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Switch(checked = lesson.active, onCheckedChange = { onToggleLesson(lesson) })
                                    IconButton(onClick = { onDeleteLesson(lesson.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete lesson", tint = extra.danger)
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
} 
