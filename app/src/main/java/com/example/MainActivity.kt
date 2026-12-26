package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.configureAppCheck
import com.example.auth.signOutSafely
import com.example.data.Chapter
import com.example.data.LakshyaRepository
import com.example.data.PracticeStudyRepository
import com.example.data.SocialRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.reminders.StudyReminderScheduler
import com.example.ui.screens.ArjunaScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.SocialScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.theme.AccentThemePreset
import com.example.ui.theme.LakshyaTheme
import com.example.ui.theme.ObsidianBg
import com.example.viewmodel.ArjunaViewModel
import com.example.viewmodel.LakshyaViewModel
import com.example.viewmodel.SocialViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    SYLLABUS("Syllabus", Icons.Rounded.LibraryBooks, Icons.Outlined.LibraryBooks),
    COMMUNITY("Rooms", Icons.Rounded.Groups, Icons.Outlined.Groups),
    ARJUNA("Arjuna", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

private data class PracticeTarget(
    val chapter: Chapter,
    val subject: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Configure App Check with launch intent before setContent / ViewModels
        val appCheckPrefs = getSharedPreferences("com.google.firebase.appcheck.debug.store", MODE_PRIVATE)
appCheckPrefs.edit().putString("com.google.firebase.appcheck.debug.DEBUG_SECRET", "6eff0467-7692-480d-9e07-0816f6523391").apply()
        val firebaseConfigured = configureAppCheck(this, intent)
        StudyReminderScheduler.ensureChannel(this)
        enableEdgeToEdge()
        com.example.ui.theme.ThemeModeState.init(this)

        setContent {
            if (firebaseConfigured) {
                LakshyaRootApp()
            } else {
                FirebaseConfigurationRequired()
            }
        }
    }
}

@Composable
private fun FirebaseConfigurationRequired() {
    LakshyaTheme(darkTheme = com.example.ui.theme.ThemeModeState.shouldUseDarkTheme()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Lakshya needs setup",
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "This app build is missing its Firebase configuration. Please install a configured build or contact the app developer.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun LakshyaRootApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var previewTheme by remember { mutableStateOf(AccentThemePreset.ARCHER_GOLD) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        LakshyaTheme(
    darkTheme = com.example.ui.theme.ThemeModeState.shouldUseDarkTheme(),
    accentPreset = previewTheme
) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            AuthenticatedLakshyaApp(
                uid = uid,
                defaultName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                previewTheme = previewTheme,
                onPreviewThemeChange = { previewTheme = it },
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedLakshyaApp(
    uid: String,
    defaultName: String,
    email: String,
    previewTheme: AccentThemePreset,
    onPreviewThemeChange: (AccentThemePreset) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val db = remember(context) {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }
    val lakshyaRepo = remember(db) { LakshyaRepository(db) }
    val socialRepo = remember(db) { SocialRepository(db) }
    val practiceStudyRepo = remember(context.applicationContext, uid) {
        PracticeStudyRepository(context.applicationContext, uid)
    }

    val lakshyaVm: LakshyaViewModel = viewModel(
        key = "lakshya_$uid",
        factory = viewModelFactory {
            initializer { LakshyaViewModel(uid, lakshyaRepo) }
        }
    )
    val socialVm: SocialViewModel = viewModel(
        key = "social_$uid",
        factory = viewModelFactory {
            initializer { SocialViewModel(uid, socialRepo) }
        }
    )
    val arjunaVm: ArjunaViewModel = viewModel(
        key = "arjuna_$uid",
        factory = viewModelFactory {
            initializer { ArjunaViewModel(uid, lakshyaRepo, practiceStudyRepo) }
        }
    )

    val profileState by lakshyaVm.profileState.collectAsStateWithLifecycle()
    val subjectsState by lakshyaVm.subjectsState.collectAsStateWithLifecycle()
    val chaptersState by lakshyaVm.chaptersState.collectAsStateWithLifecycle()
    val goalsState by lakshyaVm.goalsState.collectAsStateWithLifecycle()
    val logsState by lakshyaVm.logsState.collectAsStateWithLifecycle()
    val busy by lakshyaVm.busy.collectAsStateWithLifecycle()
    val toastMsg by lakshyaVm.toastMessage.collectAsStateWithLifecycle()
    val socialFeedback by socialVm.feedback.collectAsStateWithLifecycle()
    val arjunaToast by arjunaVm.toast.collectAsStateWithLifecycle()

    val resolvedTheme = when (val st = profileState) {
        is UiState.Success -> st.data?.let { AccentThemePreset.fromId(it.themeId) } ?: previewTheme
        else -> previewTheme
    }

    LakshyaTheme(
    darkTheme = com.example.ui.theme.ThemeModeState.shouldUseDarkTheme(),
    accentPreset = resolvedTheme
) {
        when (val pState = profileState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            is UiState.Success -> {
                val profile = pState.data
                if (profile == null) {
                    ProfileSetupScreen(
                        initialName = defaultName,
                        email = email,
                        busy = busy,
                        onPreviewTheme = onPreviewThemeChange,
                        onFinish = { name, level, exam, date, hrs, themeId, loadTpl ->
                            lakshyaVm.completeOnboarding(
                                displayName = name,
                                email = email,
                                academicLevel = level,
                                examTrack = exam,
                                targetDateText = date,
                                dailyGoalHours = hrs,
                                themeId = themeId,
                                loadTemplate = loadTpl
                            )
                        }
                    )
                } else {
                    MainStudyShell(
                        uid = uid,
                        profile = profile,
                        subjects = (subjectsState as? UiState.Success)?.data.orEmpty(),
                        chapters = (chaptersState as? UiState.Success)?.data.orEmpty(),
                        dailyGoals = (goalsState as? UiState.Success)?.data.orEmpty(),
                        studyLogs = (logsState as? UiState.Success)?.data.orEmpty(),
                        lakshyaVm = lakshyaVm,
                        socialVm = socialVm,
                        arjunaVm = arjunaVm,
                        snackbarText = toastMsg ?: socialFeedback ?: arjunaToast,
                        onConsumeSnackbar = {
                            if (toastMsg != null) lakshyaVm.consumeToast()
                            if (socialFeedback != null) socialVm.consumeFeedback()
                            if (arjunaToast != null) arjunaVm.consumeToast()
                        },
                        onSignOut = {
                            signOutSafely(credentialManager, scope, onSignedOut)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainStudyShell(
    uid: String,
    profile: UserProfile,
    subjects: List<com.example.data.Subject>,
    chapters: List<com.example.data.Chapter>,
    dailyGoals: List<com.example.data.DailyGoal>,
    studyLogs: List<com.example.data.StudyLog>,
    lakshyaVm: LakshyaViewModel,
    socialVm: SocialViewModel,
    arjunaVm: ArjunaViewModel,
    snackbarText: String?,
    onConsumeSnackbar: () -> Unit,
    onSignOut: () -> Unit
) {
    var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var practiceTarget by remember { mutableStateOf<PracticeTarget?>(null) }
    var arjunaPrefill by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarText) {
        if (!snackbarText.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarText)
            onConsumeSnackbar()
        }
    }

    if (practiceTarget != null) {
        BackHandler {
            practiceTarget = null
            arjunaVm.clearPracticeQuestion()
        }
    } else if (currentTab != MainTab.DASHBOARD) {
        BackHandler { currentTab = MainTab.DASHBOARD }
    }

    val roomsState by socialVm.openRoomsState.collectAsStateWithLifecycle()
    val activeRoom by socialVm.activeRoomState.collectAsStateWithLifecycle()
    val roomParticipants by socialVm.roomParticipantsState.collectAsStateWithLifecycle()
    val roomMessages by socialVm.roomMessagesState.collectAsStateWithLifecycle()
    val groupsState by socialVm.groupsState.collectAsStateWithLifecycle()
    val selectedGroup by socialVm.selectedGroup.collectAsStateWithLifecycle()
    val groupMessagesState by socialVm.groupMessagesState.collectAsStateWithLifecycle()
    val leaderboardState by socialVm.leaderboardState.collectAsStateWithLifecycle()

    val arjunaMessagesState by arjunaVm.messagesState.collectAsStateWithLifecycle()
    val arjunaLessonsState by arjunaVm.lessonsState.collectAsStateWithLifecycle()
    val arjunaStreamState by arjunaVm.streamState.collectAsStateWithLifecycle()
    val practiceQuestion by arjunaVm.practiceQuestion.collectAsStateWithLifecycle()
    val practiceSummary by arjunaVm.practiceSummary.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Crossfade(
                    targetState = practiceTarget,
                    label = "practice_screen_crossfade",
                    modifier = Modifier.weight(1f)
                ) { target ->
                    if (target != null) {
                        PracticeScreen(
                            examTrack = profile.examTrack,
                            subject = target.subject,
                            chapter = target.chapter,
                            questionState = practiceQuestion,
                            studySummary = practiceSummary,
                            onGenerateQuestion = { difficulty ->
                                arjunaVm.generatePracticeQuestion(
                                    examTrack = profile.examTrack,
                                    subject = target.subject,
                                    topic = target.chapter.title,
                                    difficulty = difficulty
                                )
                            },
                            onLoadMistakeReview = { arjunaVm.loadNextMistakeReview() },
                            onRecordAnswer = { question, selectedIndex, isReview ->
                                arjunaVm.recordPracticeAnswer(question, selectedIndex, isReview)
                            },
                            onBack = {
                                practiceTarget = null
                                arjunaVm.clearPracticeQuestion()
                            }
                        )
                    } else when (currentTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            profile = profile,
                            subjects = subjects,
                            chapters = chapters,
                            dailyGoals = dailyGoals,
                            studyLogs = studyLogs,
                            onOpenSyllabus = { currentTab = MainTab.SYLLABUS },
                            onOpenRooms = { currentTab = MainTab.COMMUNITY },
                            onOpenArjuna = { currentTab = MainTab.ARJUNA },
                            onOpenReminders = { currentTab = MainTab.PROFILE },
                            onAddDailyGoal = { lakshyaVm.addDailyGoal(it) },
                            onToggleGoal = { lakshyaVm.toggleDailyGoal(it) },
                            onDeleteGoal = { lakshyaVm.deleteDailyGoal(it) },
                            onLogMinutes = { lakshyaVm.logStudyMinutes(it) }
                        )
                        MainTab.SYLLABUS -> SyllabusScreen(
                            examTrack = profile.examTrack,
                            subjects = subjects,
                            chapters = chapters,
                            onToggleStage = { ch, st -> lakshyaVm.toggleStage(ch, st) },
                            onAddSubject = { name, col -> lakshyaVm.addSubject(name, col) },
                            onDeleteSubject = { lakshyaVm.deleteSubject(it) },
                            onAddChapter = { sid, t, d, n -> lakshyaVm.addChapter(sid, t, d, n) },
                            onUpdateChapter = { cid, t, d, n -> lakshyaVm.updateChapter(cid, t, d, n) },
                            onDeleteChapter = { lakshyaVm.deleteChapter(it) },
                            onLoadTemplate = { lakshyaVm.loadExamTemplate(it) },
                            onPracticeChapter = { chapter, subject ->
                                practiceTarget = PracticeTarget(chapter, subject)
                            }
                        )
                        MainTab.COMMUNITY -> SocialScreen(
                            myUid = uid,
                            profile = profile,
                            roomsState = roomsState,
                            activeRoom = activeRoom,
                            roomParticipants = roomParticipants,
                            roomMessages = roomMessages,
                            groupsState = groupsState,
                            selectedGroup = selectedGroup,
                            groupMessagesState = groupMessagesState,
                            leaderboardState = leaderboardState,
                            onRefreshLeaderboard = { socialVm.refreshLeaderboard(profile) },
                            onAddFriend = { code -> socialVm.addFriend(code, profile) },
                            onCreateGroup = { n, e, d -> socialVm.createGroup(n, e, d) },
                            onJoinGroup = { code -> socialVm.joinGroup(code) },
                            onSelectGroup = { socialVm.selectGroup(it) },
                            onSendGroupMessage = { tag, txt -> socialVm.sendGroupMessage(profile.displayName, tag, txt) },
                            onAskArjunaAboutDoubt = { prompt ->
                                arjunaPrefill = prompt
                                currentTab = MainTab.ARJUNA
                            },
                            onCreateRoom = { title, exam, f, b ->
                                socialVm.createAndEnterRoom(title, exam, f, b, profile.displayName)
                            },
                            onEnterRoom = { room -> socialVm.enterRoom(room, profile.displayName, profile.examTrack) },
                            onLeaveRoom = { socialVm.leaveActiveRoom() },
                            onStartRoomTimer = { socialVm.startOrResumeTimer() },
                            onPauseRoomTimer = { rem -> socialVm.pauseTimer(rem) },
                            onResetRoomTimer = { ph -> socialVm.resetTimer(ph) },
                            onUpdateRoomStatus = { st -> socialVm.updateMyRoomStatus(st, profile.displayName, profile.examTrack) },
                            onSendRoomChat = { txt, kind -> socialVm.sendRoomChat(profile.displayName, txt, kind) },
                            onLogMinutes = { mins -> lakshyaVm.logStudyMinutes(mins) }
                        )
                        MainTab.ARJUNA -> ArjunaScreen(
                            profile = profile,
                            messagesState = arjunaMessagesState,
                            lessonsState = arjunaLessonsState,
                            streamState = arjunaStreamState,
                            prefillPrompt = arjunaPrefill,
                            onPrefillConsumed = { arjunaPrefill = null },
                            onSendPrompt = { prompt -> arjunaVm.sendPrompt(prompt, profile, chapters) },
                            onMarkHelpful = { arjunaVm.markHelpful(it) },
                            onSubmitCorrection = { msg, cat, mist, corr, retry ->
                                arjunaVm.submitCorrection(msg, cat, mist, corr, retry, profile, chapters)
                            },
                            onToggleLesson = { arjunaVm.toggleLesson(it) },
                            onDeleteLesson = { arjunaVm.deleteLesson(it) },
                            onDismissError = { arjunaVm.dismissError() }
                        )
                        MainTab.PROFILE -> ProfileScreen(
                            profile = profile,
                            onSwitchTheme = { lakshyaVm.updateTheme(it) },
                            onSaveProfile = { n, l, e, d, h -> lakshyaVm.updateProfileDetails(n, l, e, d, h) },
                            onSaveReminders = { en, h, m, msg -> lakshyaVm.updateReminderSettings(en, h, m, msg) },
                            onShowMessage = { lakshyaVm.showMessage(it) },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}
