package com.example.ui.screens

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Chapter
import com.example.data.DailyGoal
import com.example.data.DateUtils
import com.example.data.ExamTemplates
import com.example.data.MilestoneItem
import com.example.data.StudyLog
import com.example.data.Subject
import com.example.data.UserProfile
import com.example.ui.components.LakshyaCard
import com.example.ui.components.MasteryRing
import com.example.ui.components.StreakBadge
import com.example.ui.components.WeeklyStudyBarChart
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLakshyaColors
import com.example.ui.theme.SubjectPaletteColors
import java.util.Locale

@Composable
fun DashboardScreen(
    profile: UserProfile,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    dailyGoals: List<DailyGoal>,
    studyLogs: List<StudyLog>,
    onOpenSyllabus: () -> Unit,
    onOpenRooms: () -> Unit,
    onOpenArjuna: () -> Unit,
    onOpenReminders: () -> Unit,
    onAddDailyGoal: (String) -> Unit,
    onToggleGoal: (DailyGoal) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onLogMinutes: (Int) -> Unit
) {
    val extra = LocalLakshyaColors.current
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var showLogTimeDialog by remember { mutableStateOf(false) }

    val totalStages = chapters.size * 4
    val completedStages = chapters.sumOf { it.completedStages }
    val overallProgress = if (totalStages == 0) 0f else completedStages.toFloat() / totalStages
    val masteredChapters = chapters.count { it.fullyMastered }

    val oneshotPct = if (chapters.isEmpty()) 0f else chapters.count { it.oneshotDone }.toFloat() / chapters.size
    val notesPct = if (chapters.isEmpty()) 0f else chapters.count { it.notesDone }.toFloat() / chapters.size
    val dppPct = if (chapters.isEmpty()) 0f else chapters.count { it.dppDone }.toFloat() / chapters.size
    val pyqsPct = if (chapters.isEmpty()) 0f else chapters.count { it.pyqsDone }.toFloat() / chapters.size

    val todayKey = DateUtils.todayKey()
    val todayGoals = dailyGoals.filter { it.dateKey == todayKey }
    val completedGoalsTotal = dailyGoals.count { it.completed }
    val milestones = remember(chapters, profile, completedGoalsTotal) {
        ExamTemplates.computeMilestones(chapters, profile, completedGoalsTotal)
    }

    val logMap = remember(studyLogs) { studyLogs.associateBy { it.dateKey } }
    val weeklyChartData = remember(logMap) {
        DateUtils.last7DayKeys().map { (key, label) -> label to (logMap[key]?.minutes?.toInt() ?: 0) }
    }
    val daysLeft = remember(profile.targetDateText) { DateUtils.daysUntil(profile.targetDateText) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val pacerPrefs = remember { context.getSharedPreferences("lakshya_pacer", android.content.Context.MODE_PRIVATE) }
    var targetExamMillis by remember {
        mutableStateOf(pacerPrefs.getLong("target_exam_millis", System.currentTimeMillis() + 60L * 24 * 60 * 60 * 1000))
    }
    var showExamDatePicker by remember { mutableStateOf(false) }

    val targetDaysLeft = remember(targetExamMillis) {
        ((targetExamMillis - System.currentTimeMillis()) / (24L * 60 * 60 * 1000)).coerceAtLeast(1L)
    }
    val unmasteredCount = remember(chapters) {
        chapters.count { !(it.oneshotDone && it.notesDone && it.dppDone && it.pyqsDone) }
    }
    val studyWeeksLeft = remember(targetDaysLeft) { ((targetDaysLeft - 15L).coerceAtLeast(7L) / 7.0) }
    val chaptersPerWeek = remember(unmasteredCount, studyWeeksLeft) {
        if (unmasteredCount == 0) 0.0 else unmasteredCount / studyWeeksLeft
    }

    val revPrefs = remember { context.getSharedPreferences("lakshya_spaced_rev", android.content.Context.MODE_PRIVATE) }
    var refreshTick by remember { mutableStateOf(0) }
    val dueRevisionChapters = remember(chapters, refreshTick) {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60 * 60 * 1000
        chapters.filter { ch ->
            val isMastered = ch.oneshotDone && ch.notesDone && ch.dppDone && ch.pyqsDone
            if (!isMastered) return@filter false
            val saved = revPrefs.getLong("rev_${ch.id}", 0L)
            if (saved == 0L) {
                revPrefs.edit().putLong("rev_${ch.id}", now).apply()
                false
            } else {
                ((now - saved) / dayMs) >= 1L
            }
        }.take(3)
    }
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
                item {
            LakshyaCard(accentGlow = chaptersPerWeek <= 3.0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$targetDaysLeft Days Left • Study Pacer",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (unmasteredCount == 0) "All chapters mastered! Focus on mocks."
                            else "$unmasteredCount chapters left • Target: ${"%.1f".format(chaptersPerWeek)} ch/week",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (chaptersPerWeek <= 3.0) extra.success else extra.primaryAccent
                        )
                    }
                    OutlinedButton(onClick = { showExamDatePicker = true }) {
                        Text("Set Date", maxLines = 1)
                    }
                }
            }
        }

        if (dueRevisionChapters.isNotEmpty()) {
            item {
                LakshyaCard(accentGlow = false) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Spaced Revision Due (${dueRevisionChapters.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = extra.primaryAccent
                        )
                        dueRevisionChapters.forEach { ch ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                TextButton(
                                    onClick = {
                                        revPrefs.edit().putLong("rev_${ch.id}", System.currentTimeMillis()).apply()
                                        refreshTick++
                                    }
                                ) {
                                    Text("Revised ✓")
                                }
                            }
                        }
                    }
                }
            }
        }
        // Greeting Header + Streak
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hi, ${profile.displayName.substringBefore(" ")}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${profile.examTrack} • ${profile.academicLevel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StreakBadge(streakDays = profile.streakDays)
            }
        }
            // Today's Autopilot Card
            item {
                val nextChapter = remember(chapters) {
                    chapters.firstOrNull {
                        it.difficulty == "HIGH_WEIGHT" &&
                            (!it.oneshotDone || !it.notesDone || !it.dppDone || !it.pyqsDone)
                    } ?: chapters.firstOrNull {
                        !it.oneshotDone || !it.notesDone || !it.dppDone || !it.pyqsDone
                    }
                }
                val subjectName = remember(nextChapter, subjects) {
                    subjects.firstOrNull { it.id == nextChapter?.subjectId }?.name ?: profile.examTrack
                }
                val nextStageLabel = when {
                    nextChapter == null -> "All chapters completed!"
                    !nextChapter.oneshotDone -> "Step 1: Watch Oneshot Lecture"
                    !nextChapter.notesDone -> "Step 2: Revise Chapter Notes"
                    !nextChapter.dppDone -> "Step 3: Solve Chapter DPP"
                    else -> "Step 4: Practice Exam PYQs"
                }

                LakshyaCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentGlow = true
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = extra.primaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "TODAY'S AUTOPILOT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extra.primaryAccent
                                )
                            }
                            Text(
                                text = "${profile.streakDays}d streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (nextChapter != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = nextChapter.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$subjectName • $nextStageLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onOpenSyllabus,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extra.primaryAccent,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text("Start Now", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onOpenArjuna,
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, extra.primaryAccent.copy(alpha = 0.5f))
                                ) {
                                    Text("Ask Arjuna", maxLines = 1)
                                }
                            }
                        } else {
                            Text(
                                text = "You're caught up! Practice mixed PYQs or ask Arjuna for a rapid quiz.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                onClick = onOpenArjuna,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = extra.primaryAccent,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text("Start Rapid Quiz with Arjuna")
                            }
                        }
                    }
                }
            }
            
        // Reminder Banner
        item {
            LakshyaCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_reminder_card"),
                onClick = onOpenReminders
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(extra.primaryAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Study reminder",
                            tint = extra.primaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (profile.reminderEnabled) {
                                String.format(
                                    Locale.US,
                                    "Daily reminder • %02d:%02d",
                                    profile.reminderHour,
                                    profile.reminderMinute
                                )
                            } else "Set a daily study reminder",
                            style = MaterialTheme.typography.labelMedium,
                            color = extra.primaryAccent
                        )
                        Text(
                            text = profile.reminderMessage.ifBlank { "Stay focused on your Lakshya target today!" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (daysLeft != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = extra.surfaceHigh
                        ) {
                            Text(
                                text = "${daysLeft}d left",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Hero Mastery Ring Card
        item {
            LakshyaCard(accentGlow = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MasteryRing(
                        progress = overallProgress,
                        size = 128.dp,
                        strokeWidth = 12.dp,
                        label = "Overall"
                    )
                    Spacer(modifier = Modifier.width(20.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMetric("Chapters Mastered", "$masteredChapters / ${chapters.size}")
                        HeroMetric("Stages Done", "$completedStages / $totalStages")
                        HeroMetric("Focus Logged", "${profile.totalFocusMinutes / 60}h ${profile.totalFocusMinutes % 60}m")
                    }
                }
            }
        }

        // Interactive Quick Action Panel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Command Panel",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionButton(
                        icon = Icons.Rounded.LibraryBooks,
                        label = "Syllabus",
                        tint = extra.stageOneshot,
                        onClick = onOpenSyllabus,
                        testTag = "quick_syllabus",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        icon = Icons.Rounded.Timer,
                        label = "Log Time",
                        tint = extra.stageDpp,
                        onClick = { showLogTimeDialog = true },
                        testTag = "quick_log_time",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        icon = Icons.Rounded.Groups,
                        label = "Live Room",
                        tint = extra.stagePyqs,
                        onClick = onOpenRooms,
                        testTag = "quick_live_room",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Arjuna AI",
                        tint = extra.primaryAccent,
                        onClick = onOpenArjuna,
                        testTag = "quick_arjuna",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4-Stage Mastery Funnel Analytics
        item {
            LakshyaCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "4-Stage Completion Analytics",
                        style = MaterialTheme.typography.titleMedium
                    )
                    StageFunnelRow("1. Oneshot", oneshotPct, extra.stageOneshot)
                    StageFunnelRow("2. Notes", notesPct, extra.stageNotes)
                    StageFunnelRow("3. DPP", dppPct, extra.stageDpp)
                    StageFunnelRow("4. PYQs", pyqsPct, extra.stagePyqs)
                }
            }
        }

        // 7-Day Focus Hours Chart
        item {
            LakshyaCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("7-Day Focus Log", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { showLogTimeDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Mins")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    WeeklyStudyBarChart(data = weeklyChartData)
                }
            }
        }

        // Daily Goals Checklist
        item {
            LakshyaCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Daily Goals", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${todayGoals.count { it.completed }} of ${todayGoals.size} completed today",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showAddGoalDialog = true },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("add_daily_goal_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Goal")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (todayGoals.isEmpty()) {
                        Text(
                            text = "Add 2-3 bite-sized targets for today to keep your momentum unstoppable.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        todayGoals.forEach { goal ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleGoal(goal) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleGoal(goal) }) {
                                    Icon(
                                        imageVector = if (goal.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Toggle goal",
                                        tint = if (goal.completed) extra.success else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = goal.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (goal.completed) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (goal.completed) extra.textMuted else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete goal",
                                        tint = extra.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subject Progress Breakdown
        if (subjects.isNotEmpty()) {
            item {
                LakshyaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Subject Progress", style = MaterialTheme.typography.titleMedium)
                        subjects.forEach { subject ->
                            val subChapters = chapters.filter { it.subjectId == subject.id }
                            val subTotal = subChapters.size * 4
                            val subDone = subChapters.sumOf { it.completedStages }
                            val frac = if (subTotal == 0) 0f else subDone.toFloat() / subTotal
                            val subColor = SubjectPaletteColors[subject.colorIndex.toInt().mod(SubjectPaletteColors.size)]
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(subject.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "${(frac * 100).toInt()}% (${subChapters.size} ch)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = subColor
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { frac },
                                    color = subColor,
                                    trackColor = extra.surfaceHigh,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Milestones Rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = extra.primaryAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Milestones", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${milestones.count { it.unlocked }}/${milestones.size} unlocked",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.primaryAccent
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(milestones, key = { it.key }) { item ->
                        MilestoneCard(item)
                    }
                }
            }
        }
    }

    if (showAddGoalDialog) {
        var goalText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddGoalDialog = false },
            title = { Text("Add Daily Goal") },
            text = {
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { if (it.length <= 120) goalText = it },
                    label = { Text("e.g., Solve 30 Electrostatics PYQs") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (goalText.isNotBlank()) {
                            onAddDailyGoal(goalText)
                            showAddGoalDialog = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddGoalDialog = false }) { Text("Cancel") }
            }
        )
    }
    if (showExamDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = targetExamMillis)
        DatePickerDialog(
            onDismissRequest = { showExamDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { picked ->
                            targetExamMillis = picked
                            pacerPrefs.edit().putLong("target_exam_millis", picked).apply()
                        }
                        showExamDatePicker = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showExamDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
    
    if (showLogTimeDialog) {
        AlertDialog(
            onDismissRequest = { showLogTimeDialog = false },
            title = { Text("Log Focus Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick-add study time to today's analytics and friend leaderboard:")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25, 45, 60, 90).forEach { mins ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extra.primaryAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, extra.primaryAccent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onLogMinutes(mins)
                                        showLogTimeDialog = false
                                    }
                            ) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = extra.primaryAccent,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLogTimeDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun HeroMetric(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val extra = LocalLakshyaColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = extra.surfaceElevated,
        border = BorderStroke(1.dp, extra.cardBorder),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StageFunnelRow(label: String, progress: Float, color: Color) {
    val extra = LocalLakshyaColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = extra.surfaceHigh,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        )
    }
}

@Composable
private fun MilestoneCard(item: MilestoneItem) {
    val extra = LocalLakshyaColors.current
    val highlight = if (item.unlocked) extra.primaryAccent else extra.cardBorder
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (item.unlocked) extra.primaryAccent.copy(alpha = 0.12f) else extra.surfaceElevated,
        border = BorderStroke(1.dp, highlight),
        modifier = Modifier.width(168.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (item.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.TrackChanges,
                contentDescription = item.title,
                tint = if (item.unlocked) extra.primaryAccent else extra.textMuted,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            LinearProgressIndicator(
                progress = { item.progress },
                color = if (item.unlocked) extra.primaryAccent else extra.textMuted,
                trackColor = extra.surfaceHigh,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
            Text(
                text = "${item.current.coerceAtMost(item.target)} / ${item.target}",
                style = MaterialTheme.typography.labelSmall,
                color = if (item.unlocked) extra.primaryAccent else extra.textMuted
            )
        }
    }
}
