package com.example.ui.screens

import com.example.ui.components.ArjunaFormattedMessage
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Chapter
import com.example.data.ChapterDifficulty
import com.example.data.ChapterStage
import com.example.data.ExamTemplates
import com.example.data.Subject
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LakshyaCard
import com.example.ui.components.StageToggleTile
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLakshyaColors
import com.example.ui.theme.SubjectPaletteColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SyllabusScreen(
    examTrack: String,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    onToggleStage: (Chapter, ChapterStage) -> Unit,
    onAddSubject: (String, Int) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onAddChapter: (String, String, ChapterDifficulty, String) -> Unit,
    onUpdateChapter: (String, String, ChapterDifficulty, String) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onLoadTemplate: (String) -> Unit,
    onPracticeChapter: (Chapter, String) -> Unit
) {
    val extra = LocalLakshyaColors.current
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showAddChapterDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var editingChapter by remember { mutableStateOf<Chapter?>(null) }
    var completionFilter by remember { mutableStateOf("All") }
    var videoStudyChapter by remember { mutableStateOf<Chapter?>(null) }
    
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }

    val filteredChapters = remember(chapters, selectedSubjectId, searchQuery, completionFilter) {
        chapters.filter { ch ->
            val matchesSubject = selectedSubjectId == null || ch.subjectId == selectedSubjectId
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                ch.title.contains(q, ignoreCase = true) ||
                subjectMap[ch.subjectId]?.name?.contains(q, ignoreCase = true) == true
            val matchesCompletion = when (completionFilter) {
                "Completed" -> ch.fullyMastered
                "In progress" -> !ch.fullyMastered
                else -> true
            }
            matchesSubject && matchesQuery && matchesCompletion
        }
    }
    val inProgressChapters = filteredChapters.filter { !it.fullyMastered }
    val completedChapters = filteredChapters.filter { it.fullyMastered }
    val totalStages = chapters.sumOf { it.completedStages }
    val totalPossibleStages = chapters.size * 4
    val syllabusProgress = if (totalPossibleStages == 0) 0f else totalStages.toFloat() / totalPossibleStages

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My Syllabus",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        Text(
                            text = "${chapters.count { it.fullyMastered }}/${chapters.size} mastered • 4 sections per chapter",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showTemplateDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("load_template_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesomeMosaic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Templates")
                    }
                }
            }

            if (chapters.isNotEmpty()) {
                item {
                    LakshyaCard(accentGlow = chapters.all { it.fullyMastered }) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Syllabus completion", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "$totalStages / $totalPossibleStages sections",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = extra.primaryAccent
                                )
                                Text(
                                    "${(syllabusProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { syllabusProgress },
                                color = extra.primaryAccent,
                                trackColor = extra.surfaceHigh,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Text(
                                "${chapters.count { it.fullyMastered }} completed • ${inProgressChapters.size} in progress",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search chapters or subjects...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("syllabus_search_input")
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = selectedSubjectId == null,
                            onClick = { selectedSubjectId = null },
                            label = { Text("All (${chapters.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extra.primaryAccent.copy(alpha = 0.22f),
                                selectedLabelColor = extra.primaryAccent
                            )
                        )
                    }
                    items(subjects, key = { it.id }) { subj ->
                        val color = SubjectPaletteColors[subj.colorIndex.toInt().mod(SubjectPaletteColors.size)]
                        val count = chapters.count { it.subjectId == subj.id }
                        FilterChip(
                            selected = selectedSubjectId == subj.id,
                            onClick = {
                                selectedSubjectId = if (selectedSubjectId == subj.id) null else subj.id
                            },
                            label = { Text("${subj.name} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.22f),
                                selectedLabelColor = color
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { showAddSubjectDialog = true },
                            label = { Text("+ Subject") },
                            modifier = Modifier.testTag("add_subject_chip")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "All" to chapters.size,
                        "In progress" to chapters.count { !it.fullyMastered },
                        "Completed" to chapters.count { it.fullyMastered }
                    ).forEach { (label, count) ->
                        FilterChip(
                            selected = completionFilter == label,
                            onClick = { completionFilter = label },
                            label = { Text("$label ($count)") },
                            modifier = Modifier.testTag("completion_filter_${label.lowercase().replace(' ', '_')}")
                        )
                    }
                }
            }

            if (subjects.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.LibraryBooks,
                        title = "Your syllabus is blank",
                        subtitle = "Load an editable template for $examTrack, NEET, CA, UPSC, GATE — or add your first custom subject.",
                        actionLabel = "Load $examTrack Template",
                        onAction = { onLoadTemplate(examTrack) }
                    )
                }
            } else if (filteredChapters.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.LibraryBooks,
                        title = "No matching chapters",
                        subtitle = "Add a chapter to start tracking Oneshot, Notes, DPP, and PYQs.",
                        actionLabel = "Add Chapter",
                        onAction = { showAddChapterDialog = true }
                    )
                }
            } else {
                if (completionFilter == "All" && inProgressChapters.isNotEmpty()) {
                    item {
                        Text(
                            "In progress (${inProgressChapters.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(inProgressChapters, key = { "progress_${it.id}" }) { chapter ->
                        val subject = subjectMap[chapter.subjectId]
                        val subjectColor = SubjectPaletteColors[(subject?.colorIndex?.toInt() ?: 0).mod(SubjectPaletteColors.size)]
                        ChapterMasteryCard(
                            chapter = chapter,
                            subjectName = subject?.name ?: "General",
                            subjectColor = subjectColor,
                            onToggleStage = { stage -> onToggleStage(chapter, stage) },
                            onEdit = { editingChapter = chapter },
                            onDelete = { onDeleteChapter(chapter.id) },
                            onPractice = { onPracticeChapter(chapter, subject?.name ?: "General") },
                            onWatchVideo = { videoStudyChapter = chapter }
                        )
                    }
                }
                if (completionFilter == "All" && completedChapters.isNotEmpty()) {
                    item {
                        Text(
                            "Completed chapters (${completedChapters.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 12.dp),
                            color = extra.primaryAccent
                        )
                    }
                    items(completedChapters, key = { "completed_${it.id}" }) { chapter ->
                        val subject = subjectMap[chapter.subjectId]
                        val subjectColor = SubjectPaletteColors[(subject?.colorIndex?.toInt() ?: 0).mod(SubjectPaletteColors.size)]
                        ChapterMasteryCard(
                            chapter = chapter,
                            subjectName = subject?.name ?: "General",
                            subjectColor = subjectColor,
                            onToggleStage = { stage -> onToggleStage(chapter, stage) },
                            onEdit = { editingChapter = chapter },
                            onDelete = { onDeleteChapter(chapter.id) },
                            onPractice = { onPracticeChapter(chapter, subject?.name ?: "General") },
                            onWatchVideo = { videoStudyChapter = chapter }
                        )
                    }
                }
                if (completionFilter != "All") {
                    items(filteredChapters, key = { "${completionFilter}_${it.id}" }) { chapter ->
                        val subject = subjectMap[chapter.subjectId]
                        val subjectColor = SubjectPaletteColors[(subject?.colorIndex?.toInt() ?: 0).mod(SubjectPaletteColors.size)]
                        ChapterMasteryCard(
                            chapter = chapter,
                            subjectName = subject?.name ?: "General",
                            subjectColor = subjectColor,
                            onToggleStage = { stage -> onToggleStage(chapter, stage) },
                            onEdit = { editingChapter = chapter },
                            onDelete = { onDeleteChapter(chapter.id) },
                            onPractice = { onPracticeChapter(chapter, subject?.name ?: "General") },
                            onWatchVideo = { videoStudyChapter = chapter }
                        )
                    }
                }
            }

            if (selectedSubjectId != null) {
                val subj = subjectMap[selectedSubjectId]
                if (subj != null) {
                    item {
                        TextButton(
                            onClick = {
                                onDeleteSubject(subj.id)
                                selectedSubjectId = null
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = extra.danger)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remove subject \"${subj.name}\"", color = extra.danger)
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (subjects.isEmpty()) showAddSubjectDialog = true else showAddChapterDialog = true
            },
            containerColor = extra.primaryAccent,
            contentColor = extra.accentPreset.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_chapter_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add chapter or subject")
        }
    }

    if (showAddSubjectDialog) {
        var name by remember { mutableStateOf("") }
        var colorIdx by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            title = { Text("Add Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 60) name = it },
                        label = { Text("Subject name (e.g., Physics, Audit)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubjectPaletteColors.take(6).forEachIndexed { idx, col ->
                            Surface(
                                shape = CircleShape,
                                color = col,
                                border = if (colorIdx == idx) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface) else null,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { colorIdx = idx }
                            ) {}
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAddSubject(name, colorIdx)
                            showAddSubjectDialog = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubjectDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddChapterDialog && subjects.isNotEmpty()) {
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var subjId by remember { mutableStateOf(selectedSubjectId ?: subjects.first().id) }
        var diff by remember { mutableStateOf(ChapterDifficulty.MEDIUM) }
        AlertDialog(
            onDismissRequest = { showAddChapterDialog = false },
            title = { Text("Add Chapter") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 100) title = it },
                        label = { Text("Chapter Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Subject", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        subjects.forEach { s ->
                            FilterChip(
                                selected = subjId == s.id,
                                onClick = { subjId = s.id },
                                label = { Text(s.name) }
                            )
                        }
                    }
                    Text("Priority / Difficulty", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChapterDifficulty.entries.forEach { d ->
                            FilterChip(
                                selected = diff == d,
                                onClick = { diff = d },
                                label = { Text(d.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 500) note = it },
                        label = { Text("Study note (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddChapter(subjId, title, diff, note)
                            showAddChapterDialog = false
                        }
                    }
                ) { Text("Add Chapter") }
            },
            dismissButton = {
                TextButton(onClick = { showAddChapterDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (editingChapter != null) {
        val ch = editingChapter!!
        var title by remember(ch.id) { mutableStateOf(ch.title) }
        var note by remember(ch.id) { mutableStateOf(ch.note) }
        var diff by remember(ch.id) { mutableStateOf(ChapterDifficulty.fromRaw(ch.difficulty)) }
        AlertDialog(
            onDismissRequest = { editingChapter = null },
            title = { Text("Edit Chapter") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 100) title = it },
                        label = { Text("Chapter Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChapterDifficulty.entries.forEach { d ->
                            FilterChip(
                                selected = diff == d,
                                onClick = { diff = d },
                                label = { Text(d.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 500) note = it },
                        label = { Text("Personal notes / mistakes") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateChapter(ch.id, title, diff, note)
                        editingChapter = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingChapter = null }) { Text("Cancel") }
            }
        )
    }

    if (showTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            title = { Text("Load Exam Template") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pick an exam track to append its curated starter subjects and chapters:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ExamTemplates.examTracks.filter { it != "Custom Exam" }.forEach { exam ->
                            FilterChip(
                                selected = exam == examTrack,
                                onClick = {
                                    onLoadTemplate(exam)
                                    showTemplateDialog = false
                                },
                                label = { Text(exam) }
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTemplateDialog = false }) { Text("Close") }
            }
        )
    }
        if (videoStudyChapter != null) {
        val targetChapter = videoStudyChapter!!
        val targetSubject = subjectMap[targetChapter.subjectId]?.name ?: examTrack
        YouTubeTimestampPlayerDialog(
            chapter = targetChapter,
            subjectName = targetSubject,
            onSaveTimestampNote = { updatedNotes ->
                onUpdateChapter(targetChapter.id, targetChapter.title, ChapterDifficulty.entries.firstOrNull { it.name == targetChapter.difficulty } ?: ChapterDifficulty.MEDIUM, updatedNotes)
                videoStudyChapter = targetChapter.copy(note = updatedNotes)

            },
            onMarkOneshotDone = {
                if (!targetChapter.oneshotDone) {
                    onToggleStage(targetChapter, ChapterStage.ONESHOT)
                }
            },
            onDismiss = { videoStudyChapter = null }
        )
        }
        
}

@Composable
private fun ChapterMasteryCard(
    chapter: Chapter,
    subjectName: String,
    subjectColor: androidx.compose.ui.graphics.Color,
    onToggleStage: (ChapterStage) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPractice: () -> Unit,
    onWatchVideo: () -> Unit
) {
    val extra = LocalLakshyaColors.current
    val diff = ChapterDifficulty.fromRaw(chapter.difficulty)
    val diffColor = when (diff) {
        ChapterDifficulty.EASY -> extra.success
        ChapterDifficulty.MEDIUM -> extra.stageOneshot
        ChapterDifficulty.HARD -> extra.danger
        ChapterDifficulty.HIGH_WEIGHT -> extra.warning
    }

    LakshyaCard(
        accentGlow = chapter.fullyMastered,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(subjectColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = subjectName,
                    style = MaterialTheme.typography.labelSmall,
                    color = subjectColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = diffColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = diff.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = diffColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${chapter.completedStages}/4",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (chapter.fullyMastered) extra.primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit chapter",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete chapter",
                        tint = extra.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = chapter.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(visible = chapter.note.isNotBlank()) {
                Text(
                    text = chapter.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { chapter.progressFraction },
                color = if (chapter.fullyMastered) extra.primaryAccent else subjectColor,
                trackColor = extra.surfaceHigh,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            // 4 Interactive Completion Sections: Oneshot, Notes, DPP, PYQs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StageToggleTile(
                    label = "Oneshot",
                    checked = chapter.oneshotDone,
                    accentColor = extra.stageOneshot,
                    onClick = { onToggleStage(ChapterStage.ONESHOT) },
                    testTag = "stage_oneshot_${chapter.id}",
                    modifier = Modifier.weight(1f)
                )
                StageToggleTile(
                    label = "Notes",
                    checked = chapter.notesDone,
                    accentColor = extra.stageNotes,
                    onClick = { onToggleStage(ChapterStage.NOTES) },
                    testTag = "stage_notes_${chapter.id}",
                    modifier = Modifier.weight(1f)
                )
                StageToggleTile(
                    label = "DPP",
                    checked = chapter.dppDone,
                    accentColor = extra.stageDpp,
                    onClick = { onToggleStage(ChapterStage.DPP) },
                    testTag = "stage_dpp_${chapter.id}",
                    modifier = Modifier.weight(1f)
                )
                StageToggleTile(
                    label = "PYQs",
                    checked = chapter.pyqsDone,
                    accentColor = extra.stagePyqs,
                    onClick = { onToggleStage(ChapterStage.PYQS) },
                    testTag = "stage_pyqs_${chapter.id}",
                    modifier = Modifier.weight(1f)
                )
            }
                        Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onWatchVideo,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, extra.primaryAccent.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = extra.primaryAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Watch Lecture & Timestamp Notes", maxLines = 1)
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onPractice,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_chapter_${chapter.id}")
            ) {
                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Practice questions with Arjuna")
            }
        }
    }
}
@Composable
private fun YouTubeTimestampPlayerDialog(
    chapter: Chapter,
    subjectName: String,
    onSaveTimestampNote: (String) -> Unit,
    onMarkOneshotDone: () -> Unit,
    onDismiss: () -> Unit
) {
    val extra = LocalLakshyaColors.current
    var youtubeInput by remember { mutableStateOf("") }
    var activeVideoId by remember { mutableStateOf<String?>(null) }
    var currentSeconds by remember { mutableStateOf(0) }
    var noteDraft by remember { mutableStateOf("") }
    var notesText by remember(chapter.id) { mutableStateOf(chapter.note) }

    fun extractYouTubeId(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.length == 11 && !trimmed.contains("/") && !trimmed.contains(" ")) return trimmed
        val regex = Regex("(?:v=|youtu\\.be/|embed/|shorts/)([A-Za-z0-9_-]{11})")
        return regex.find(trimmed)?.groupValues?.getOrNull(1)
    }

    fun formatTimestamp(sec: Int): String {
        val mins = sec / 60
        val rem = sec % 60
        return "%02d:%02d".format(mins, rem)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(chapter.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    "$subjectName • In-App Lecture & Timestamp Notes",
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.primaryAccent
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = youtubeInput,
                        onValueChange = { youtubeInput = it },
                        placeholder = { Text("Paste YouTube URL or 11-char ID", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            extractYouTubeId(youtubeInput)?.let { id ->
                                activeVideoId = id
                                currentSeconds = 0
                            }
                        }
                    ) {
                        Text("Load")
                    }
                }

                if (activeVideoId != null) {
                    val vid = activeVideoId!!
                    val iframeHtml = remember(vid) {
                        """
                        <!DOCTYPE html>
                        <html>
                        <body style="margin:0;background:#000;">
                        <div id="player"></div>
                        <script src="https://youtube.com"></script>
                        <script>
                          var player;
                          function onYouTubeIframeAPIReady() {
                            player = new YT.Player('player', {
                              height: '190',
                              width: '100%',
                              videoId: '$vid',
                              playerVars: { 'playsinline': 1, 'rel': 0 }
                            });
                          }
                          function getCurrentSec() {
                            return (player && player.getCurrentTime) ? Math.floor(player.getCurrentTime()) : 0;
                          }
                        </script>
                        </body>
                        </html>
                        """.trimIndent()
                    }

                    var webViewRef by remember { mutableStateOf<android.webkit.WebView?>(null) }

                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { ctx ->
                            android.webkit.WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                loadDataWithBaseURL("https://youtube.com", iframeHtml, "text/html", "UTF-8", null)
                                webViewRef = this
                            }
                        },
                        update = { view ->
                            webViewRef = view
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            placeholder = { Text("Note at current time...", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val textToSave = noteDraft.trim().ifEmpty { "Key concept point" }
                                val view = webViewRef
                                if (view != null) {
                                    view.evaluateJavascript("getCurrentSec()") { rawSec ->
                                        val sec = rawSec?.trim('"')?.toIntOrNull() ?: currentSeconds
                                        currentSeconds = sec
                                        val stampedLine = "[${formatTimestamp(sec)}] $textToSave"
                                        val updated = if (notesText.isBlank()) stampedLine else "$notesText\n$stampedLine"
                                        notesText = updated
                                        noteDraft = ""
                                        onSaveTimestampNote(updated)
                                    }
                                }
                            }
                        ) {
                            Text("+ Stamp")
                        }
                    }
                } else {
                    Text(
                        "Paste any YouTube lecture link above to watch inside Lakshya without distractions and bookmark timestamped notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (notesText.isNotBlank()) {
                    Text(
                        "Saved Chapter Notes:",
                        style = MaterialTheme.typography.labelMedium,
                        color = extra.primaryAccent
                    )
                    Text(
                        notesText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 5
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onMarkOneshotDone()
                    onDismiss()
                }
            ) {
                Text("Mark Oneshot Done")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
