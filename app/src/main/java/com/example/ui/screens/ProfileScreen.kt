package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ExamTemplates
import com.example.data.UserProfile
import com.example.ui.components.AppUpdateCard
import com.example.reminders.StudyReminderScheduler
import com.example.ui.components.LakshyaCard
import com.example.ui.components.StreakBadge
import com.example.ui.theme.AccentThemePreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLakshyaColors
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    onSwitchTheme: (String) -> Unit,
    onSaveProfile: (String, String, String, String, Int) -> Unit,
    onSaveReminders: (Boolean, Int, Int, String) -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalLakshyaColors.current

    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var examTrack by remember(profile.examTrack) { mutableStateOf(profile.examTrack) }
    var academicLevel by remember(profile.academicLevel) { mutableStateOf(profile.academicLevel) }
    var targetDate by remember(profile.targetDateText) { mutableStateOf(profile.targetDateText) }
    var goalHours by remember(profile.dailyGoalHours) { mutableFloatStateOf(profile.dailyGoalHours.toFloat()) }

    var reminderEnabled by remember(profile.reminderEnabled) { mutableStateOf(profile.reminderEnabled) }
    var reminderHour by remember(profile.reminderHour) { mutableIntStateOf(profile.reminderHour.toInt()) }
    var reminderMinute by remember(profile.reminderMinute) { mutableIntStateOf(profile.reminderMinute.toInt()) }
    var reminderMessage by remember(profile.reminderMessage) { mutableStateOf(profile.reminderMessage) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderEnabled = true
            StudyReminderScheduler.scheduleDailyReminder(context, true, reminderHour, reminderMinute, reminderMessage)
            onSaveReminders(true, reminderHour, reminderMinute, reminderMessage)
        } else {
            reminderEnabled = false
            onShowMessage("Notification permission denied — reminders remain paused.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Profile & Settings", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = profile.email.ifBlank { "Invite code: ${profile.inviteCode}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StreakBadge(streakDays = profile.streakDays)
            }
        }
        item {
            com.arjun.lakshya.ui.theme.ThemeModeSelectorCard()
        }
        
        // Custom Accent Theme Picker
        item {
            LakshyaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = extra.primaryAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Custom Accent Theme", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AccentThemePreset.entries.forEach { preset ->
                            val selected = preset.id == profile.themeId
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSwitchTheme(preset.id) }
                                    .padding(6.dp)
                                    .testTag("theme_swatch_${preset.id}")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = preset.primary,
                                    border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
                                    modifier = Modifier.size(34.dp)
                                ) {}
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.label.substringBefore(" "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) preset.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Study Reminder Scheduler
        item {
            LakshyaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = extra.primaryAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Study Reminders", style = MaterialTheme.typography.titleMedium)
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    reminderEnabled = wantEnable
                                    StudyReminderScheduler.scheduleDailyReminder(context, wantEnable, reminderHour, reminderMinute, reminderMessage)
                                    onSaveReminders(wantEnable, reminderHour, reminderMinute, reminderMessage)
                                }
                            },
                            modifier = Modifier.testTag("reminder_toggle")
                        )
                    }

                    Text(
                        text = String.format(Locale.US, "Scheduled time: %02d:%02d daily", reminderHour, reminderMinute),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = extra.primaryAccent
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(6 to 30, 17 to 0, 19 to 0, 21 to 30).forEach { (h, m) ->
                            FilterChip(
                                selected = reminderHour == h && reminderMinute == m,
                                onClick = {
                                    reminderHour = h
                                    reminderMinute = m
                                },
                                label = { Text(String.format(Locale.US, "%02d:%02d", h, m)) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = reminderMessage,
                        onValueChange = { if (it.length <= 180) reminderMessage = it },
                        label = { Text("Custom Reminder Message") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                StudyReminderScheduler.scheduleDailyReminder(context, reminderEnabled, reminderHour, reminderMinute, reminderMessage)
                                onSaveReminders(reminderEnabled, reminderHour, reminderMinute, reminderMessage)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Reminder")
                        }
                        OutlinedButton(
                            onClick = {
                                val shown = StudyReminderScheduler.showNotificationNow(context, reminderMessage)
                                if (shown) onShowMessage("Test reminder sent!")
                                else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Alert")
                        }
                    }
                }
            }
        }

        // Academic Profile Form
        item {
            LakshyaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Academic Profile", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { if (it.length <= 60) displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Exam Track", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExamTemplates.examTracks.forEach { exam ->
                            FilterChip(
                                selected = examTrack == exam,
                                onClick = { examTrack = exam },
                                label = { Text(exam) }
                            )
                        }
                    }
                    Text("Academic Level", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExamTemplates.academicLevels.forEach { lvl ->
                            FilterChip(
                                selected = academicLevel == lvl,
                                onClick = { academicLevel = lvl },
                                label = { Text(lvl) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = targetDate,
                        onValueChange = { if (it.length <= 10) targetDate = it },
                        label = { Text("Target Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Daily Goal Hours", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "${goalHours.roundToInt()}h/day",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = extra.primaryAccent
                        )
                    }
                    Slider(value = goalHours, onValueChange = { goalHours = it }, valueRange = 2f..14f, steps = 11)

                    Button(
                        onClick = {
                            onSaveProfile(displayName, academicLevel, examTrack, targetDate, goalHours.roundToInt())
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_profile_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Profile Changes")
                    }
                }
            }
        }

        item {
            AppUpdateCard()
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, extra.danger.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = extra.danger)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = extra.danger)
            }
        }

        item {
            LakshyaCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("About Lakshya", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Created by Adiraj Patil",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
