package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.RoomMessage
import com.example.data.RoomParticipant
import com.example.data.StudyRoom
import com.example.ui.components.LakshyaCard
import com.example.ui.components.MasteryRing
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLakshyaColors
import kotlinx.coroutines.delay

@Composable
fun ActiveStudyRoomView(
    room: StudyRoom,
    participants: List<RoomParticipant>,
    messages: List<RoomMessage>,
    myUid: String,
    onBack: () -> Unit,
    onStartResume: () -> Unit,
    onPause: (Long) -> Unit,
    onReset: (String) -> Unit,
    onUpdateStatus: (String) -> Unit,
    onSendChat: (String, String) -> Unit,
    onLogCompletedFocus: (Int) -> Unit
) {
    BackHandler { onBack() }
    val extra = LocalLakshyaColors.current
    val totalPhaseMillis = (if (room.timerPhase == "FOCUS") room.focusMinutes else room.breakMinutes) * 60L * 1000L

    var remainingMillis by remember(room.id, room.timerStatus, room.phaseEndsAtMillis, room.remainingMillisWhenPaused) {
        mutableLongStateOf(
            if (room.timerStatus == "RUNNING" && room.phaseEndsAtMillis > 0L) {
                (room.phaseEndsAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
            } else {
                room.remainingMillisWhenPaused.coerceAtLeast(0L)
            }
        )
    }

    LaunchedEffect(room.timerStatus, room.phaseEndsAtMillis) {
        if (room.timerStatus == "RUNNING" && room.phaseEndsAtMillis > 0L) {
            while (true) {
                val left = (room.phaseEndsAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                remainingMillis = left
                if (left <= 0L) break
                delay(500L)
            }
        }
    }

    val progress = if (totalPhaseMillis <= 0L) 0f
    else (1f - (remainingMillis.toFloat() / totalPhaseMillis)).coerceIn(0f, 1f)
    val phaseColor = if (room.timerPhase == "FOCUS") extra.primaryAccent else extra.success

    var chatInput by remember { mutableStateOf("") }
    var myStatus by remember { mutableStateOf("Deep Focus") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("room_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave room")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${room.examTrack} • Code ${room.joinCode} • ${participants.size} active",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = { onLogCompletedFocus(room.focusMinutes.toInt()) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("+${room.focusMinutes}m")
            }
        }

        // Synced Pomodoro Timer Card
        LakshyaCard(accentGlow = room.timerStatus == "RUNNING", modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = room.timerPhase == "FOCUS",
                        onClick = { onReset("FOCUS") },
                        label = { Text("Focus ${room.focusMinutes}m") }
                    )
                    FilterChip(
                        selected = room.timerPhase == "BREAK",
                        onClick = { onReset("BREAK") },
                        label = { Text("Break ${room.breakMinutes}m") }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(contentAlignment = Alignment.Center) {
                    MasteryRing(
                        progress = progress,
                        size = 136.dp,
                        strokeWidth = 10.dp,
                        primaryColor = phaseColor,
                        secondaryColor = extra.secondaryAccent,
                        label = room.timerPhase
                    )
                    // Override center text visually with crisp live clock
                    Surface(
                        color = extra.surfaceElevated,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = DateUtils.formatTimer(remainingMillis),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = phaseColor
                            )
                            Text(
                                text = room.timerPhase,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (room.timerStatus == "RUNNING") onPause(remainingMillis)
                            else onStartResume()
                        },
                        modifier = Modifier.testTag("room_timer_toggle")
                    ) {
                        Icon(
                            imageVector = if (room.timerStatus == "RUNNING") Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (room.timerStatus == "RUNNING") "Pause" else "Start Sync")
                    }
                    OutlinedButton(onClick = { onReset(room.timerPhase) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset")
                    }
                    OutlinedButton(
                        onClick = { onSendChat("Keep pushing team — you got this!", "CHEER") }
                    ) {
                        Icon(Icons.Rounded.Celebration, contentDescription = "Send cheer", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Live Presence Strip & My Status
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Deep Focus", "Solving PYQs", "Revising Notes", "On Break")) { st ->
                FilterChip(
                    selected = myStatus == st,
                    onClick = {
                        myStatus = st
                        onUpdateStatus(st)
                    },
                    label = { Text(st) }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(participants, key = { it.uid.ifBlank { it.id } }) { p ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.surfaceElevated,
                    border = BorderStroke(1.dp, if (p.uid == myUid) extra.primaryAccent else extra.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(extra.success)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(p.displayName, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            Text(
                                text = p.statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.textMuted
                            )
                        }
                    }
                }
            }
        }

        // Room Live Chat
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(extra.surfaceElevated.copy(alpha = 0.65f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        text = "Drop a study target or send a cheer to kick off the session!",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.textMuted
                    )
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isCheer = msg.kind == "CHEER"
                val isMe = msg.senderUid == myUid
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isCheer -> extra.warning.copy(alpha = 0.16f)
                        isMe -> extra.primaryAccent.copy(alpha = 0.18f)
                        else -> extra.surfaceHigh
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (isCheer) "${msg.senderName} • Cheer" else msg.senderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCheer) extra.warning else extra.primaryAccent
                        )
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = chatInput,
                onValueChange = { if (it.length <= 500) chatInput = it },
                placeholder = { Text("Room chat message...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (chatInput.isNotBlank()) {
                        onSendChat(chatInput, "CHAT")
                        chatInput = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(extra.primaryAccent)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send room message",
                    tint = extra.accentPreset.onPrimary
                )
            }
        }
    }
}
