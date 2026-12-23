package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GroupMessage
import com.example.data.GroupMessageTag
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardSort
import com.example.data.RoomMessage
import com.example.data.RoomParticipant
import com.example.data.StudyGroup
import com.example.data.StudyRoom
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LakshyaCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLakshyaColors

@Composable
fun SocialScreen(
    myUid: String,
    profile: UserProfile,
    roomsState: UiState<List<StudyRoom>>,
    activeRoom: StudyRoom?,
    roomParticipants: List<RoomParticipant>,
    roomMessages: List<RoomMessage>,
    groupsState: UiState<List<StudyGroup>>,
    selectedGroup: StudyGroup?,
    groupMessagesState: UiState<List<GroupMessage>>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onRefreshLeaderboard: () -> Unit,
    onAddFriend: (String) -> Unit,
    onCreateGroup: (String, String, String) -> Unit,
    onJoinGroup: (String) -> Unit,
    onSelectGroup: (StudyGroup?) -> Unit,
    onSendGroupMessage: (GroupMessageTag, String) -> Unit,
    onAskArjunaAboutDoubt: (String) -> Unit,
    onCreateRoom: (String, String, Int, Int) -> Unit,
    onEnterRoom: (StudyRoom) -> Unit,
    onLeaveRoom: () -> Unit,
    onStartRoomTimer: () -> Unit,
    onPauseRoomTimer: (Long) -> Unit,
    onResetRoomTimer: (String) -> Unit,
    onUpdateRoomStatus: (String) -> Unit,
    onSendRoomChat: (String, String) -> Unit,
    onLogMinutes: (Int) -> Unit
) {
    // Full-screen active room overlay takes priority
    if (activeRoom != null) {
        ActiveStudyRoomView(
            room = activeRoom,
            participants = roomParticipants,
            messages = roomMessages,
            myUid = myUid,
            onBack = onLeaveRoom,
            onStartResume = onStartRoomTimer,
            onPause = onPauseRoomTimer,
            onReset = onResetRoomTimer,
            onUpdateStatus = onUpdateRoomStatus,
            onSendChat = onSendRoomChat,
            onLogCompletedFocus = onLogMinutes
        )
        return
    }

    // Active group chat thread overlay
    if (selectedGroup != null) {
        GroupChatThreadView(
            group = selectedGroup,
            myUid = myUid,
            messagesState = groupMessagesState,
            onBack = { onSelectGroup(null) },
            onSend = onSendGroupMessage,
            onAskArjuna = onAskArjunaAboutDoubt
        )
        return
    }

    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Rooms", "Groups", "Leaderboard")

    LaunchedEffect(tabIndex, profile.friendUids) {
        if (tabIndex == 2) onRefreshLeaderboard()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Community", style = MaterialTheme.typography.headlineLarge)

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = tabIndex == idx,
                    onClick = { tabIndex = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    modifier = Modifier.testTag("social_tab_${label.lowercase()}")
                ) {
                    Text(label)
                }
            }
        }

        when (tabIndex) {
            0 -> LiveRoomsTab(
                examTrack = profile.examTrack,
                roomsState = roomsState,
                onCreateRoom = onCreateRoom,
                onEnterRoom = onEnterRoom
            )
            1 -> GroupsTab(
                examTrack = profile.examTrack,
                groupsState = groupsState,
                onCreateGroup = onCreateGroup,
                onJoinGroup = onJoinGroup,
                onOpenGroup = onSelectGroup
            )
            else -> LeaderboardTab(
                myUid = myUid,
                profile = profile,
                leaderboardState = leaderboardState,
                onRefresh = onRefreshLeaderboard,
                onAddFriend = onAddFriend
            )
        }
    }
}

@Composable
private fun LiveRoomsTab(
    examTrack: String,
    roomsState: UiState<List<StudyRoom>>,
    onCreateRoom: (String, String, Int, Int) -> Unit,
    onEnterRoom: (StudyRoom) -> Unit
) {
    val extra = LocalLakshyaColors.current
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Open Study Rooms", style = MaterialTheme.typography.titleMedium)
            Button(
                onClick = { showCreateDialog = true },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("create_room_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Room")
            }
        }

        when (roomsState) {
            is UiState.Loading -> Text("Loading live rooms...", color = extra.textMuted)
            is UiState.Error -> Text(roomsState.message, color = extra.danger)
            is UiState.Success -> {
                if (roomsState.data.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Timer,
                        title = "No live rooms open yet",
                        subtitle = "Create a synced Pomodoro room and study alongside peers in real time.",
                        actionLabel = "Launch Study Room",
                        onAction = { showCreateDialog = true }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(roomsState.data, key = { it.id }) { room ->
                            LakshyaCard(
                                accentGlow = room.timerStatus == "RUNNING",
                                onClick = { onEnterRoom(room) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(extra.primaryAccent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = extra.primaryAccent
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(room.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${room.examTrack} • ${room.focusMinutes}/${room.breakMinutes}m Pomodoro • ${room.timerStatus}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = extra.primaryAccent.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "Join",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = extra.primaryAccent,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("$examTrack Focus Sprint") }
        var focusMins by remember { mutableIntStateOf(50) }
        var breakMins by remember { mutableIntStateOf(10) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Live Study Room") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 60) title = it },
                        label = { Text("Room Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Pomodoro Interval", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25 to 5, 50 to 10, 90 to 15).forEach { (f, b) ->
                            FilterChip(
                                selected = focusMins == f,
                                onClick = { focusMins = f; breakMins = b },
                                label = { Text("${f}/${b}m") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateRoom(title, examTrack, focusMins, breakMins)
                            showCreateDialog = false
                        }
                    }
                ) { Text("Open Room") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GroupsTab(
    examTrack: String,
    groupsState: UiState<List<StudyGroup>>,
    onCreateGroup: (String, String, String) -> Unit,
    onJoinGroup: (String) -> Unit,
    onOpenGroup: (StudyGroup) -> Unit
) {
    val extra = LocalLakshyaColors.current
    var showCreate by remember { mutableStateOf(false) }
    var showJoin by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showCreate = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("create_group_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Create Group")
            }
            OutlinedButton(
                onClick = { showJoin = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("join_group_button")
            ) {
                Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Join Code")
            }
        }

        when (groupsState) {
            is UiState.Loading -> Text("Loading groups...", color = extra.textMuted)
            is UiState.Error -> Text(groupsState.message, color = extra.danger)
            is UiState.Success -> {
                if (groupsState.data.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Forum,
                        title = "Start a peer study group",
                        subtitle = "Create a group to discuss doubts, share resources, and stay accountable with friends.",
                        actionLabel = "Create First Group",
                        onAction = { showCreate = true }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(groupsState.data, key = { it.id }) { group ->
                            LakshyaCard(onClick = { onOpenGroup(group) }) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(extra.stageNotes.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Forum, contentDescription = null, tint = extra.stageNotes)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(group.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${group.examTrack} • ${group.memberUids.size} members • Code: ${group.joinCode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Study Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 60) name = it },
                        label = { Text("Group Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { if (it.length <= 240) desc = it },
                        label = { Text("Purpose / Exam Focus") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateGroup(name, examTrack, desc)
                            showCreate = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    if (showJoin) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoin = false },
            title = { Text("Join Study Group") },
            text = {
                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 12) code = it.uppercase() },
                    label = { Text("Enter Group Code (e.g. GR8K2P1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (code.isNotBlank()) {
                            onJoinGroup(code)
                            showJoin = false
                        }
                    }
                ) { Text("Join") }
            },
            dismissButton = { TextButton(onClick = { showJoin = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun GroupChatThreadView(
    group: StudyGroup,
    myUid: String,
    messagesState: UiState<List<GroupMessage>>,
    onBack: () -> Unit,
    onSend: (GroupMessageTag, String) -> Unit,
    onAskArjuna: (String) -> Unit
) {
    BackHandler { onBack() }
    val extra = LocalLakshyaColors.current
    var textInput by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf(GroupMessageTag.DISCUSSION) }
    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to groups")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(group.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Join code: ${group.joinCode} • ${group.memberUids.size} members",
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.primaryAccent
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Forum,
                        title = "Welcome to ${group.name}",
                        subtitle = "Share doubts, notes, or daily wins. Tap \"Ask Arjuna\" on any doubt for instant AI guidance."
                    )
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isMe = msg.senderUid == myUid
                val tag = GroupMessageTag.fromRaw(msg.tag)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isMe) extra.primaryAccent.copy(alpha = 0.16f) else extra.surfaceElevated,
                    border = BorderStroke(1.dp, if (isMe) extra.primaryAccent.copy(alpha = 0.45f) else extra.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg.senderName, style = MaterialTheme.typography.labelMedium, color = extra.primaryAccent)
                            Surface(shape = RoundedCornerShape(8.dp), color = extra.surfaceHigh) {
                                Text(
                                    text = tag.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                        if (tag == GroupMessageTag.DOUBT) {
                            TextButton(
                                onClick = { onAskArjuna("Help explain this peer doubt: ${msg.text}") },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ask ARJUNA", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(GroupMessageTag.entries) { tag ->
                FilterChip(
                    selected = selectedTag == tag,
                    onClick = { selectedTag = tag },
                    label = { Text(tag.label) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { if (it.length <= 1000) textInput = it },
                placeholder = { Text("Write a ${selectedTag.label.lowercase()}...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (textInput.isNotBlank()) {
                        onSend(selectedTag, textInput)
                        textInput = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(extra.primaryAccent)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send group message",
                    tint = extra.accentPreset.onPrimary
                )
            }
        }
    }
}

@Composable
private fun LeaderboardTab(
    myUid: String,
    profile: UserProfile,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onRefresh: () -> Unit,
    onAddFriend: (String) -> Unit
) {
    val context = LocalContext.current
    val extra = LocalLakshyaColors.current
    var sortMode by remember { mutableStateOf(LeaderboardSort.STREAK) }
    var showAddFriend by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Shareable Invite Code Card
        LakshyaCard(accentGlow = true) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Your Friend Invite Code", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = profile.inviteCode,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = extra.primaryAccent
                    )
                }
                IconButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Join my Lakshya study leaderboard! Use my invite code: ${profile.inviteCode}"
                            )
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Invite Code"))
                    }
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share invite code", tint = extra.primaryAccent)
                }
                IconButton(onClick = { showAddFriend = true }, modifier = Modifier.testTag("add_friend_button")) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = "Add friend by code", tint = extra.primaryAccent)
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh leaderboard")
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = sortMode == LeaderboardSort.STREAK,
                onClick = { sortMode = LeaderboardSort.STREAK },
                label = { Text("Streak") }
            )
            FilterChip(
                selected = sortMode == LeaderboardSort.STAGES,
                onClick = { sortMode = LeaderboardSort.STAGES },
                label = { Text("Stages") }
            )
            FilterChip(
                selected = sortMode == LeaderboardSort.FOCUS,
                onClick = { sortMode = LeaderboardSort.FOCUS },
                label = { Text("Focus Mins") }
            )
        }

        when (leaderboardState) {
            is UiState.Loading -> Text("Loading friend rankings...", color = extra.textMuted)
            is UiState.Error -> Text(leaderboardState.message, color = extra.danger)
            is UiState.Success -> {
                val sorted = remember(leaderboardState.data, sortMode) {
                    when (sortMode) {
                        LeaderboardSort.STREAK -> leaderboardState.data.sortedByDescending { it.streakDays }
                        LeaderboardSort.STAGES -> leaderboardState.data.sortedByDescending { it.stagesCompleted }
                        LeaderboardSort.FOCUS -> leaderboardState.data.sortedByDescending { it.focusMinutes }
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(sorted.mapIndexed { i, e -> i + 1 to e }, key = { it.second.uid.ifBlank { it.second.id } }) { (rank, entry) ->
                        val isMe = entry.uid == myUid
                        LakshyaCard(accentGlow = rank == 1 || isMe) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (rank == 1) extra.primaryAccent else extra.surfaceHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "#$rank",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (rank == 1) extra.accentPreset.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${entry.examTrack} • ${entry.stagesCompleted} stages • ${entry.focusMinutes}m",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (sortMode == LeaderboardSort.STREAK) Icons.Rounded.LocalFireDepartment else Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = extra.primaryAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = when (sortMode) {
                                            LeaderboardSort.STREAK -> "${entry.streakDays}d"
                                            LeaderboardSort.STAGES -> "${entry.stagesCompleted}"
                                            LeaderboardSort.FOCUS -> "${entry.focusMinutes}m"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = extra.primaryAccent
                                    )
                                }
                            }
                        }
                    }
                    if (sorted.size <= 1) {
                        item {
                            Text(
                                text = "Share your invite code ${profile.inviteCode} with friends or tap the add-friend icon above to compete together!",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.textMuted,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddFriend) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFriend = false },
            title = { Text("Add Friend by Code") },
            text = {
                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 12) code = it.uppercase() },
                    label = { Text("Friend's Invite Code (e.g. LK9A3B2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (code.isNotBlank()) {
                            onAddFriend(code)
                            showAddFriend = false
                        }
                    }
                ) { Text("Add Friend") }
            },
            dismissButton = { TextButton(onClick = { showAddFriend = false }) { Text("Cancel") } }
        )
    }
}
