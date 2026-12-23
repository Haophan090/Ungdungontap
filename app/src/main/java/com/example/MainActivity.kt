package com.example

import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chat.ChatScreen
import com.example.chat.ChatViewModel
import com.example.chess.ChessViewModel
import com.example.data.AiTutorRepository
import com.example.data.AppPreferencesAndStats
import com.example.data.OfflineLessonsRepository
import com.example.data.OnlineGameType
import com.example.data.SocialRepository
import com.example.data.StudyRepository
import com.example.data.WebPortalLink
import com.example.data.WebQuestionBankRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.performSignOut
import com.example.model.FlashcardDeck
import com.example.model.StudySet
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.FriendsDirectoryScreen
import com.example.ui.screens.GameHubScreen
import com.example.ui.screens.GradePickerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OfflineLibraryScreen
import com.example.ui.screens.ProfileDialog
import com.example.ui.screens.QuizResultScreen
import com.example.ui.screens.QuizSessionScreen
import com.example.ui.screens.ReferenceLibraryScreen
import com.example.ui.screens.ScanAndBankScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SubjectDetailScreen
import com.example.ui.screens.WebQuizPortalScreen
import com.example.ui.theme.OnThiAiTheme
import com.example.ui.viewmodel.SocialViewModel
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.NetworkMonitor
import com.example.util.StreakReminderScheduler
import com.example.util.TapSoundManager
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.activity.compose.BackHandler
import com.example.ui.components.ChatBubbleIcon
import com.example.ui.components.DraggableFloatingMenuButton
import com.example.ui.components.UnifiedMenuOverlay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private data class NavTab(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private data class WebPortalRouteState(
    val title: String,
    val initialUrl: String,
    val links: List<WebPortalLink>
)

private val mainTabs = listOf(
    NavTab(0, "Trang chủ", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(1, "Quét & Đề", Icons.Rounded.DocumentScanner, Icons.Outlined.DocumentScanner, "nav_scan"),
    NavTab(3, "Trò chuyện", Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_chat"),
    NavTab(4, "Gia sư AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)
        volumeControlStream = AudioManager.STREAM_MUSIC
        TapSoundManager.init(applicationContext)

        enableEdgeToEdge()

        setContent {
            val prefs = remember { AppPreferencesAndStats(applicationContext) }
            val themeMode by prefs.themeMode.collectAsStateWithLifecycle()
            val accentColor by prefs.accentColor.collectAsStateWithLifecycle()
            val fontOption by prefs.fontOption.collectAsStateWithLifecycle()
            val uiScalePreset by prefs.uiScalePreset.collectAsStateWithLifecycle()
            OnThiAiTheme(
                themeMode = themeMode,
                accentColor = accentColor,
                fontOption = fontOption,
                uiScalePreset = uiScalePreset
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    OnThiAiRoot(prefsAndStats = prefs)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            TapSoundManager.release()
        }
    }
}

@Composable
private fun OnThiAiRoot(prefsAndStats: AppPreferencesAndStats) {
    val rootContext = LocalContext.current
    val auth = remember(rootContext) {
        try {
            if (FirebaseApp.getApps(rootContext).isNotEmpty()) Firebase.auth else null
        } catch (_: Exception) {
            null
        }
    }
    val currentUser by remember(auth) {
        auth?.authStateFlow() ?: flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = auth?.currentUser)
    var guestModeEnabled by remember { mutableStateOf(false) }

    val rootScope = rememberCoroutineScope()
    val offlineRepository = remember(rootContext) { OfflineLessonsRepository(rootContext.applicationContext) }
    val isOnline by remember(rootContext) {
        NetworkMonitor.observeIsOnline(rootContext.applicationContext)
    }.collectAsStateWithLifecycle(initialValue = remember(rootContext) { NetworkMonitor.isOnlineNow(rootContext) })
    val offlinePacks by offlineRepository.packs.collectAsStateWithLifecycle()
    var openOfflineFromAuth by remember { mutableStateOf(false) }

    val user = currentUser
    if (user == null && !guestModeEnabled && openOfflineFromAuth) {
        var authOfflineQuiz by remember { mutableStateOf<com.example.model.ActiveQuizSession?>(null) }
        val qSession = authOfflineQuiz
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            if (qSession != null && !qSession.submitted) {
                QuizSessionScreen(
                    session = qSession,
                    onSelectAnswer = { idx, ans ->
                        authOfflineQuiz = qSession.copy(answers = qSession.answers + (idx to ans))
                    },
                    onNavigateQuestion = { idx ->
                        authOfflineQuiz = qSession.copy(
                            currentIndex = idx.coerceIn(0, (qSession.preparedQuestions.size - 1).coerceAtLeast(0))
                        )
                    },
                    onSubmit = { authOfflineQuiz = qSession.copy(submitted = true) },
                    onExit = { authOfflineQuiz = null }
                )
            } else if (qSession != null && qSession.submitted) {
                QuizResultScreen(
                    session = qSession,
                    onRetryShuffled = {
                        val shuffled = qSession.config.questions.shuffled().map { q ->
                            if (q.options.size > 1 && q.resolvedType() == com.example.model.QuestionType.MCQ) {
                                q.copy(options = q.options.shuffled())
                            } else q
                        }
                        authOfflineQuiz = com.example.model.ActiveQuizSession(
                            config = qSession.config,
                            preparedQuestions = shuffled
                        )
                    },
                    onAskAiQuestion = { authOfflineQuiz = null },
                    onDone = { authOfflineQuiz = null }
                )
            } else {
                OfflineLibraryScreen(
                    packs = offlinePacks,
                    isOnline = isOnline,
                    onBack = { openOfflineFromAuth = false },
                    onStartOfflineQuiz = { cfg ->
                        val shuffled = if (cfg.shuffleQuestions) cfg.questions.shuffled() else cfg.questions
                        val prepared = shuffled.map { q ->
                            if (cfg.shuffleOptions && q.resolvedType() == com.example.model.QuestionType.MCQ && q.options.size > 1) {
                                q.copy(options = q.options.shuffled())
                            } else q
                        }
                        authOfflineQuiz = com.example.model.ActiveQuizSession(
                            config = cfg,
                            preparedQuestions = prepared
                        )
                    },
                    onDeletePack = { id ->
                        rootScope.launch { offlineRepository.deletePack(id) }
                    },
                    onClearAll = {
                        rootScope.launch { offlineRepository.clearAll() }
                    }
                )
            }
        }
    } else if (user == null && !guestModeEnabled) {
        AuthScreen(
            onGoogleAuthSuccess = { guestModeEnabled = false },
            onContinueAsGuest = { guestModeEnabled = true },
            offlineCount = offlinePacks.size,
            isOnline = isOnline,
            onOpenOfflineMode = { openOfflineFromAuth = true }
        )
    } else {
        val isGuest = user == null
        val sessionKey = user?.uid ?: "guest_session"
        val displayName = user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")
            ?: "bạn"

        key(sessionKey) {
            val context = LocalContext.current
            val prefs = remember(context) {
                context.getSharedPreferences("onthi_prefs", Context.MODE_PRIVATE)
            }
            val gradePrefKey = "grade_$sessionKey"
            val lastGradePrefKey = "grade_last_selected"
            val initialSavedGrade = remember(sessionKey) {
                val perSession = prefs.getInt(gradePrefKey, -1)
                if (perSession in 6..12) {
                    perSession
                } else {
                    prefs.getInt(lastGradePrefKey, -1).takeIf { it in 6..12 }
                }
            }

            val studyViewModel: StudyViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val repo = if (!isGuest && auth != null) {
                            runCatching {
                                val databaseId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(databaseId)
                                StudyRepository(db, auth)
                            }.getOrNull()
                        } else {
                            null
                        }
                        StudyViewModel(
                            studyRepository = repo,
                            aiRepository = AiTutorRepository(),
                            offlineRepository = offlineRepository,
                            prefsAndStats = prefsAndStats,
                            currentUserId = user?.uid,
                            isGuest = isGuest
                        ).also { vm ->
                            if (initialSavedGrade != null) {
                                vm.setInitialGradeIfPresent(initialSavedGrade)
                            }
                        }
                    }
                }
            )

            val socialRepository = remember(sessionKey, isGuest, auth) {
                if (!isGuest && auth != null) {
                    runCatching {
                        val databaseId = rootContext.applicationContext.getString(R.string.firestore_database_id)
                        SocialRepository(FirebaseFirestore.getInstance(databaseId), auth)
                    }.getOrNull()
                } else {
                    null
                }
            }

            val socialViewModel: SocialViewModel = viewModel(
                key = "social_$sessionKey",
                factory = viewModelFactory {
                    initializer {
                        SocialViewModel(
                            socialRepository = socialRepository,
                            prefsAndStats = prefsAndStats,
                            currentUserId = user?.uid,
                            myDisplayName = displayName,
                            isGuest = isGuest
                        )
                    }
                }
            )

            val chessViewModel: ChessViewModel = viewModel(
                key = "chess_$sessionKey",
                factory = viewModelFactory {
                    initializer {
                        ChessViewModel(
                            aiRepository = AiTutorRepository(),
                            socialRepository = socialRepository,
                            currentUserId = user?.uid,
                            myDisplayName = displayName,
                            isGuest = isGuest
                        )
                    }
                }
            )

            val chatViewModel: ChatViewModel = viewModel(
                key = "chat_$sessionKey",
                factory = viewModelFactory {
                    initializer {
                        ChatViewModel(
                            socialRepository = socialRepository,
                            currentUserId = user?.uid,
                            myDisplayName = displayName,
                            isGuest = isGuest
                        )
                    }
                }
            )



            val selectedGrade by studyViewModel.selectedGrade.collectAsStateWithLifecycle()
            val isSyncingGrade by studyViewModel.isSyncingGrade.collectAsStateWithLifecycle()
            var showGradePicker by remember { mutableStateOf(false) }

            val avatarId by prefsAndStats.avatarId.collectAsStateWithLifecycle()
            val customAvatarPath by prefsAndStats.customAvatarPath.collectAsStateWithLifecycle()
            val onlineStatusEnabled by prefsAndStats.onlineStatusEnabled.collectAsStateWithLifecycle()
            val googlePhotoUrl = user?.photoUrl?.toString()?.takeIf { it.isNotBlank() }

            LaunchedEffect(sessionKey, selectedGrade, isOnline, onlineStatusEnabled, avatarId, googlePhotoUrl) {
                val grade = selectedGrade
                if (!isGuest && grade != null) {
                    socialViewModel.syncProfile(
                        grade = grade,
                        isOnline = isOnline && onlineStatusEnabled,
                        avatarId = avatarId,
                        photoUrl = googlePhotoUrl.orEmpty()
                    )
                }
            }

            if (selectedGrade == null || showGradePicker) {
                GradePickerScreen(
                    initialGrade = selectedGrade,
                    isSyncing = isSyncingGrade,
                    allowBack = selectedGrade != null,
                    onBack = { showGradePicker = false },
                    onConfirmGrade = { grade ->
                        studyViewModel.selectGradeAndSync(grade) {
                            prefs.edit()
                                .putInt(gradePrefKey, grade)
                                .putInt(lastGradePrefKey, grade)
                                .apply()
                            showGradePicker = false
                        }
                    }
                )
            } else {
                MainAppShell(
                    viewModel = studyViewModel,
                    socialViewModel = socialViewModel,
                    chessViewModel = chessViewModel,
                    chatViewModel = chatViewModel,
                    prefsAndStats = prefsAndStats,
                    displayName = displayName,
                    email = user?.email,
                    googlePhotoUrl = googlePhotoUrl,
                    isGuest = isGuest,
                    selectedGrade = selectedGrade,
                    isOnline = isOnline,
                    onOpenGradePicker = { showGradePicker = true },
                    onExitGuest = { guestModeEnabled = false },
                    onUpgradedToGoogle = { guestModeEnabled = false }
                )
            }
        }
    }
}

@Composable
private fun MainAppShell(
    viewModel: StudyViewModel,
    socialViewModel: SocialViewModel,
    chessViewModel: ChessViewModel,
    chatViewModel: ChatViewModel,
    prefsAndStats: AppPreferencesAndStats,
    displayName: String,
    email: String?,
    googlePhotoUrl: String?,
    isGuest: Boolean,
    selectedGrade: Int?,
    isOnline: Boolean,
    onOpenGradePicker: () -> Unit,
    onExitGuest: () -> Unit,
    onUpgradedToGoogle: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val allStudySets by viewModel.allStudySets.collectAsStateWithLifecycle()
    val userStudySets by viewModel.userStudySets.collectAsStateWithLifecycle()
    val userDecks by viewModel.userDecks.collectAsStateWithLifecycle()
    val examResults by viewModel.examResults.collectAsStateWithLifecycle()
    val offlinePacks by viewModel.offlinePacks.collectAsStateWithLifecycle()
    val downloadingOfflineIds by viewModel.downloadingOfflineIds.collectAsStateWithLifecycle()
    val tapSoundStyle by viewModel.tapSoundStyle.collectAsStateWithLifecycle()
    val hapticEnabled by viewModel.hapticEnabled.collectAsStateWithLifecycle()
    val defaultShuffle by viewModel.defaultShuffle.collectAsStateWithLifecycle()
    val defaultDurationMinutes by viewModel.defaultDurationMinutes.collectAsStateWithLifecycle()
    val calculatorMode by viewModel.calculatorMode.collectAsStateWithLifecycle()
    val totalAnswered by viewModel.totalQuestionsAnswered.collectAsStateWithLifecycle()
    val totalWrong by viewModel.totalWrongAnswers.collectAsStateWithLifecycle()
    val starredQuestions by viewModel.starredQuestions.collectAsStateWithLifecycle()
    val wrongQuestions by viewModel.wrongQuestions.collectAsStateWithLifecycle()
    val streakDays by viewModel.currentStreakDays.collectAsStateWithLifecycle()
    val bestStreakDays by viewModel.bestStreakDays.collectAsStateWithLifecycle()
    val studiedToday by viewModel.studiedToday.collectAsStateWithLifecycle()
    val streakReminderEnabled by viewModel.streakReminderEnabled.collectAsStateWithLifecycle()
    val customWebBankUrl by viewModel.customWebBankUrl.collectAsStateWithLifecycle()
    val starredPrompts = remember(starredQuestions) {
        starredQuestions.map { it.prompt.trim().lowercase() }.toSet()
    }

    val unreadNotificationCount by socialViewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val socialStatusMessage by socialViewModel.statusMessage.collectAsStateWithLifecycle()
    val friendsList by socialViewModel.friends.collectAsStateWithLifecycle()
    val directoryUsers by socialViewModel.directoryUsers.collectAsStateWithLifecycle()

    val themeMode by prefsAndStats.themeMode.collectAsStateWithLifecycle()
    val accentColor by prefsAndStats.accentColor.collectAsStateWithLifecycle()
    val fontOption by prefsAndStats.fontOption.collectAsStateWithLifecycle()
    val uiScalePreset by prefsAndStats.uiScalePreset.collectAsStateWithLifecycle()
    val avatarId by prefsAndStats.avatarId.collectAsStateWithLifecycle()
    val customAvatarPath by prefsAndStats.customAvatarPath.collectAsStateWithLifecycle()
    val onlineStatusEnabled by prefsAndStats.onlineStatusEnabled.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }
    var selectedSubjectName by remember { mutableStateOf<String?>(null) }
    var selectedStudySet by remember { mutableStateOf<StudySet?>(null) }
    var selectedDeckForStudy by remember { mutableStateOf<FlashcardDeck?>(null) }
    var webPortalState by remember { mutableStateOf<WebPortalRouteState?>(null) }
    var showOfflineLibrary by remember { mutableStateOf(false) }
    var showReferenceLibrary by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showFriendsDirectory by remember { mutableStateOf(false) }
    var showMenuOverlay by remember { mutableStateOf(false) }
    var aiPrefillPrompt by remember { mutableStateOf("") }
    var showProfileDialog by remember { mutableStateOf(false) }

    LaunchedEffect(streakReminderEnabled) {
        if (streakReminderEnabled) {
            StreakReminderScheduler.scheduleDaily7Am(context)
        }
    }

    LaunchedEffect(socialStatusMessage) {
        val msg = socialStatusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            socialViewModel.consumeStatusMessage()
        }
    }

    fun openCentralWebPortal(
        title: String,
        initialUrl: String? = null,
        links: List<WebPortalLink>
    ) {
        val customUrl = customWebBankUrl.trim()
        val withCustom = if (WebQuestionBankRepository.isValidHttpsUrl(customUrl)) {
            listOf(
                WebPortalLink(
                    id = "custom_link",
                    label = "Link của bạn",
                    url = customUrl,
                    description = "Đường link web tổng hợp bạn đã lưu"
                )
            ) + links.filterNot { it.url == customUrl }
        } else {
            links
        }
        val resolvedInitial = initialUrl?.takeIf { WebQuestionBankRepository.isValidHttpsUrl(it) }
            ?: withCustom.firstOrNull()?.url
            ?: WebQuestionBankRepository.DEFAULT_CENTRAL_PORTAL_URL
        webPortalState = WebPortalRouteState(
            title = title,
            initialUrl = resolvedInitial,
            links = withCustom
        )
    }

    LaunchedEffect(isOnline) {
        viewModel.onConnectivityChanged(isOnline)
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    val showingSecondaryScreen = activeQuiz != null ||
        selectedSubjectName != null ||
        webPortalState != null ||
        showOfflineLibrary ||
        showReferenceLibrary ||
        showSettings ||
        showNotifications ||
        showFriendsDirectory

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && !showingSecondaryScreen
        val hideBottomBarForIme = isImeVisible && (currentTab == 3 || currentTab == 4)

        Scaffold(
            contentWindowInsets = WindowInsets.systemBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!showingSecondaryScreen && !useRail && !hideBottomBarForIme) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentTab == tab.index && !showMenuOverlay
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    showMenuOverlay = false
                                    currentTab = tab.index
                                },
                                icon = {
                                    if (tab.index == 3) {
                                        ChatNavIcon(selected = selected)
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag(tab.testTag)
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
                    .consumeWindowInsets(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(Modifier.weight(0.2f))
                        mainTabs.forEach { tab ->
                            val selected = currentTab == tab.index && !showMenuOverlay
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    showMenuOverlay = false
                                    currentTab = tab.index
                                },
                                icon = {
                                    if (tab.index == 3) {
                                        ChatNavIcon(selected = selected)
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val quiz = activeQuiz
                    when {
                        quiz != null && !quiz.submitted -> {
                            QuizSessionScreen(
                                session = quiz,
                                elapsedSecondsFlow = viewModel.quizElapsedSeconds,
                                remainingSecondsFlow = viewModel.quizRemainingSeconds,
                                starredPrompts = starredPrompts,
                                hapticEnabled = hapticEnabled,
                                calculatorMode = calculatorMode,
                                onSelectCalculatorMode = viewModel::setCalculatorMode,
                                onSelectAnswer = viewModel::selectAnswer,
                                onNavigateQuestion = viewModel::goToQuestion,
                                onToggleStar = { q -> viewModel.toggleStar(q) },
                                onLoadMoreOnlineQuestions = { viewModel.loadMoreOnlineQuestionsForActiveQuiz() },
                                onRetryOnlineLoad = { viewModel.retryOnlineQuizFirstBatch(isOnline) },
                                onSubmit = viewModel::submitQuiz,
                                onExit = { viewModel.clearActiveQuiz() }
                            )
                        }

                        quiz != null && quiz.submitted -> {
                            QuizResultScreen(
                                session = quiz,
                                starredPrompts = starredPrompts,
                                hapticEnabled = hapticEnabled,
                                onToggleStar = { q -> viewModel.toggleStar(q) },
                                onRetryShuffled = {
                                    if (quiz.isOnlineLessonMode) {
                                        viewModel.retryOnlineQuizFirstBatch(isOnline)
                                    } else {
                                        viewModel.startQuiz(
                                            quiz.config.copy(
                                                shuffleQuestions = true,
                                                shuffleOptions = true
                                            )
                                        )
                                    }
                                },
                                onAskAiQuestion = { question ->
                                    viewModel.clearActiveQuiz()
                                    selectedSubjectName = null
                                    selectedStudySet = null
                                    aiPrefillPrompt = "Giải thích chi tiết câu hỏi sau giúp mình:\n\"${question.prompt}\"\nĐáp án đúng là: ${question.correctAnswer}"
                                    currentTab = 4
                                },
                                onDone = { viewModel.clearActiveQuiz() }
                            )
                        }

                        webPortalState != null -> {
                            val portal = webPortalState!!
                            WebQuizPortalScreen(
                                title = portal.title,
                                initialUrl = portal.initialUrl,
                                quickLinks = portal.links,
                                isOnline = isOnline,
                                onLoadJsonQuizFromUrl = { jsonUrl ->
                                    webPortalState = null
                                    viewModel.startQuizFromWebLink(
                                        url = jsonUrl,
                                        title = portal.title,
                                        subject = selectedSubjectName ?: "Tổng hợp"
                                    )
                                },
                                onBack = { webPortalState = null }
                            )
                        }

                        showNotifications -> {
                            NotificationsScreen(
                                socialViewModel = socialViewModel,
                                isGuest = isGuest,
                                onBack = { showNotifications = false },
                                onOpenFriends = {
                                    showNotifications = false
                                    showFriendsDirectory = true
                                },
                                onJoinGameInvite = { _, roomCode ->
                                    showNotifications = false
                                    showFriendsDirectory = false
                                    currentTab = 5
                                    chessViewModel.joinOnlineRoom(roomCode)
                                },
                                onUpgradeWithGoogle = {
                                    showNotifications = false
                                    onUpgradedToGoogle()
                                }
                            )
                        }

                        showFriendsDirectory -> {
                            FriendsDirectoryScreen(
                                socialViewModel = socialViewModel,
                                isGuest = isGuest,
                                onBack = { showFriendsDirectory = false },
                                onInviteFriendToChess = { friend ->
                                    showFriendsDirectory = false
                                    currentTab = 5
                                    chessViewModel.createOnlineRoom(inviteFriend = friend)
                                },
                                onUpgradeWithGoogle = {
                                    showFriendsDirectory = false
                                    onUpgradedToGoogle()
                                }
                            )
                        }

                        showSettings -> {
                            SettingsScreen(
                                displayName = displayName,
                                email = email,
                                isGuest = isGuest,
                                selectedGrade = selectedGrade ?: 11,
                                tapSoundStyle = tapSoundStyle,
                                hapticEnabled = hapticEnabled,
                                defaultShuffle = defaultShuffle,
                                defaultDurationMinutes = defaultDurationMinutes,
                                calculatorMode = calculatorMode,
                                totalAnswered = totalAnswered,
                                totalWrong = totalWrong,
                                starredCount = starredQuestions.size,
                                wrongBankCount = wrongQuestions.size,
                                offlineCount = offlinePacks.size,
                                streakDays = streakDays,
                                bestStreakDays = bestStreakDays,
                                studiedToday = studiedToday,
                                streakReminderEnabled = streakReminderEnabled,
                                onBack = { showSettings = false },
                                onSelectSoundStyle = viewModel::setTapSoundStyle,
                                onToggleHaptic = viewModel::setHapticEnabled,
                                onToggleDefaultShuffle = viewModel::setDefaultShuffle,
                                onSelectDefaultDuration = viewModel::setDefaultDurationMinutes,
                                onSelectCalculatorMode = viewModel::setCalculatorMode,
                                onToggleStreakReminder = viewModel::setStreakReminderEnabled,
                                onStartStarredReview = {
                                    showSettings = false
                                    viewModel.startStarredReviewQuiz()
                                },
                                onStartWrongReview = {
                                    showSettings = false
                                    viewModel.startWrongReviewQuiz()
                                },
                                onClearWrongQuestions = viewModel::clearWrongQuestions,
                                onOpenReferenceLibrary = {
                                    showSettings = false
                                    showReferenceLibrary = true
                                },
                                onOpenOfflineLibrary = {
                                    showSettings = false
                                    showOfflineLibrary = true
                                },
                                onOpenGradePicker = {
                                    showSettings = false
                                    onOpenGradePicker()
                                },
                                onResetStats = viewModel::resetStats,
                                customWebBankUrl = customWebBankUrl,
                                onSaveCustomWebBankUrl = viewModel::setCustomWebBankUrl,
                                onlineStatusEnabled = onlineStatusEnabled,
                                onToggleOnlineStatus = { enabled ->
                                    prefsAndStats.setOnlineStatusEnabled(enabled)
                                    val grade = selectedGrade ?: 11
                                    socialViewModel.syncProfile(
                                        grade = grade,
                                        isOnline = isOnline && enabled,
                                        avatarId = avatarId,
                                        photoUrl = googlePhotoUrl.orEmpty()
                                    )
                                },
                                onOpenWebPortal = {
                                    showSettings = false
                                    val g = selectedGrade ?: 11
                                    openCentralWebPortal(
                                        title = "Web tổng hợp Lớp $g",
                                        initialUrl = customWebBankUrl,
                                        links = WebQuestionBankRepository.centralizedLinksFor("Toán học", g)
                                    )
                                },
                                themeMode = themeMode,
                                accentColor = accentColor,
                                fontOption = fontOption,
                                uiScalePreset = uiScalePreset,
                                onSelectThemeMode = prefsAndStats::setThemeMode,
                                onSelectAccentColor = prefsAndStats::setAccentColor,
                                onSelectFontOption = prefsAndStats::setFontOption,
                                onSelectUiScalePreset = prefsAndStats::setUiScalePreset
                            )
                        }

                        showReferenceLibrary -> {
                            ReferenceLibraryScreen(
                                onBack = { showReferenceLibrary = false }
                            )
                        }

                        showOfflineLibrary -> {
                            OfflineLibraryScreen(
                                packs = offlinePacks,
                                isOnline = isOnline,
                                onBack = { showOfflineLibrary = false },
                                onStartOfflineQuiz = { cfg -> viewModel.startQuiz(cfg) },
                                onDeletePack = viewModel::deleteOfflinePack,
                                onClearAll = viewModel::clearAllOfflinePacks,
                                onBrowseSubjects = {
                                    showOfflineLibrary = false
                                    currentTab = 0
                                }
                            )
                        }

                        selectedSubjectName != null -> {
                            val subj = selectedSubjectName.orEmpty()
                            val activeGrade = selectedGrade ?: 12
                            val matchingSets = remember(allStudySets, subj) {
                                allStudySets.filter {
                                    it.subject.equals(subj, ignoreCase = true)
                                }.ifEmpty { allStudySets.take(2) }
                            }
                            SubjectDetailScreen(
                                subjectName = subj,
                                selectedGrade = activeGrade,
                                sets = matchingSets,
                                initialSelectedSet = selectedStudySet,
                                offlinePacks = offlinePacks,
                                downloadingOfflineIds = downloadingOfflineIds,
                                isOnline = isOnline,
                                defaultShuffle = defaultShuffle,
                                defaultDurationMinutes = defaultDurationMinutes,
                                onBack = {
                                    selectedSubjectName = null
                                    selectedStudySet = null
                                },
                                onStartQuiz = { config ->
                                    viewModel.startQuiz(config)
                                },
                                onStartLessonOnline = { lesson, typeFilter, mode, durationMinutes, shuffleQ, shuffleOpts, sourceMode ->
                                    viewModel.startLessonQuizOnline(
                                        subjectName = subj,
                                        grade = activeGrade,
                                        lesson = lesson,
                                        typeFilter = typeFilter,
                                        mode = mode,
                                        durationMinutes = durationMinutes,
                                        shuffleQuestions = shuffleQ,
                                        shuffleOptions = shuffleOpts,
                                        isOnline = isOnline,
                                        sourceMode = sourceMode
                                    )
                                },
                                onAskAiLesson = { prompt ->
                                    selectedSubjectName = null
                                    selectedStudySet = null
                                    aiPrefillPrompt = prompt
                                    currentTab = 4
                                },
                                onDownloadLessonOffline = { lesson ->
                                    viewModel.downloadLessonForOffline(
                                        subjectName = subj,
                                        grade = activeGrade,
                                        lesson = lesson,
                                        isOnline = isOnline
                                    )
                                },
                                onSaveSetOffline = { set ->
                                    viewModel.saveStudySetOffline(set, activeGrade)
                                },
                                onOpenOfflineLibrary = {
                                    showOfflineLibrary = true
                                }
                            )
                        }

                        currentTab == 0 -> {
                            HomeScreen(
                                viewModel = viewModel,
                                displayName = displayName,
                                isGuest = isGuest,
                                avatarId = avatarId,
                                googlePhotoUrl = googlePhotoUrl,
                                localPhotoPath = customAvatarPath,
                                selectedGrade = selectedGrade,
                                onOpenGradePicker = onOpenGradePicker,
                                onOpenSubject = { subject ->
                                    selectedStudySet = null
                                    selectedSubjectName = subject.name
                                },
                                onOpenStudySet = { set ->
                                    selectedStudySet = set
                                    selectedSubjectName = set.subject
                                },
                                onOpenFlashcards = { deck ->
                                    selectedDeckForStudy = deck
                                    currentTab = 2
                                },
                                onOpenScanTab = { currentTab = 1 },
                                onOpenAiTab = { currentTab = 4 },
                                onOpenChessTab = {
                                    currentTab = 5
                                },
                                onOpenProfile = { showProfileDialog = true },
                                onOpenSettings = { showSettings = true },
                                starredCount = starredQuestions.size,
                                onStartStarredReview = { viewModel.startStarredReviewQuiz() },
                                wrongCount = wrongQuestions.size,
                                onStartWrongReview = { viewModel.startWrongReviewQuiz() },
                                streakDays = streakDays,
                                studiedToday = studiedToday,
                                onOpenReferenceLibrary = { showReferenceLibrary = true },
                                isOnline = isOnline,
                                offlineCount = offlinePacks.size,
                                onOpenOfflineLibrary = { showOfflineLibrary = true },
                                onOpenWebPortal = {
                                    val g = selectedGrade ?: 11
                                    openCentralWebPortal(
                                        title = "Web tổng hợp câu hỏi Lớp $g",
                                        initialUrl = customWebBankUrl,
                                        links = WebQuestionBankRepository.centralizedLinksFor("Toán học", g)
                                    )
                                },
                                unreadNotificationCount = unreadNotificationCount,
                                onOpenNotifications = { showNotifications = true },
                                onOpenFriends = { showFriendsDirectory = true }
                            )
                        }

                        currentTab == 1 -> {
                            ScanAndBankScreen(
                                viewModel = viewModel,
                                onStartQuiz = { config -> viewModel.startQuiz(config) }
                            )
                        }

                        currentTab == 2 -> {
                            BackHandler { currentTab = 0 }
                            FlashcardsScreen(
                                viewModel = viewModel,
                                initialDeck = selectedDeckForStudy,
                                onConsumeInitialDeck = { selectedDeckForStudy = null }
                            )
                        }

                        currentTab == 3 -> {
                            ChatScreen(
                                viewModel = chatViewModel,
                                directoryUsers = directoryUsers,
                                isGuest = isGuest,
                                onBack = { currentTab = 0 },
                                onOpenFriendsCenter = { showFriendsDirectory = true },
                                onOpenChessRoom = { roomCode ->
                                    currentTab = 5
                                    chessViewModel.joinOnlineRoom(roomCode)
                                }
                            )
                        }

                        currentTab == 4 -> {
                            AiTutorScreen(
                                viewModel = viewModel,
                                prefillPrompt = aiPrefillPrompt,
                                onConsumePrefill = { aiPrefillPrompt = "" }
                            )
                        }

                        else -> {
                            BackHandler { currentTab = 0 }
                            GameHubScreen(
                                chessViewModel = chessViewModel,
                                friends = friendsList,
                                isGuest = isGuest,
                                onOpenFriendsCenter = { showFriendsDirectory = true }
                            )
                        }
                    }
                }
            }
        }

        // Small draggable circular 3-line floating Menu button
        if (!showingSecondaryScreen && !isImeVisible) {
            DraggableFloatingMenuButton(
                isOpen = showMenuOverlay,
                unreadCount = unreadNotificationCount,
                dockToMiddleRight = currentTab == 4,
                onClick = { showMenuOverlay = !showMenuOverlay }
            )
        }

        // Unified Menu Overlay consolidating all removed Home shortcuts
        UnifiedMenuOverlay(
            visible = showMenuOverlay,
            displayName = displayName,
            isGuest = isGuest,
            avatarId = avatarId,
            googlePhotoUrl = googlePhotoUrl,
            localPhotoPath = customAvatarPath,
            friends = friendsList,
            directoryUsers = directoryUsers,
            offlineCount = offlinePacks.size,
            starredCount = starredQuestions.size,
            wrongCount = wrongQuestions.size,
            onDismiss = { showMenuOverlay = false },
            onOpenFlashcards = { currentTab = 2 },
            onOpenChat = { currentTab = 3 },
            onOpenChess = { currentTab = 5 },
            onOpenFriends = { showFriendsDirectory = true },
            onOpenOffline = { showOfflineLibrary = true },
            onOpenWebPortal = {
                val g = selectedGrade ?: 11
                openCentralWebPortal(
                    title = "Web tổng hợp câu hỏi Lớp $g",
                    initialUrl = customWebBankUrl,
                    links = WebQuestionBankRepository.centralizedLinksFor("Toán học", g)
                )
            },
            onOpenReference = { showReferenceLibrary = true },
            onOpenStarred = { viewModel.startStarredReviewQuiz() },
            onOpenWrong = { viewModel.startWrongReviewQuiz() },
            onOpenProfile = { showProfileDialog = true },
            onOpenSettings = { showSettings = true }
        )
    }

    if (showProfileDialog) {
        val bestFriend = remember(friendsList) {
            friendsList.maxWithOrNull(
                compareBy<com.example.data.FriendshipRecord> { it.intimacyPoints }
                    .thenBy { com.example.data.StreakIntimacyHelper.effectiveStreakCount(it) }
            )
        }
        ProfileDialog(
            displayName = displayName,
            email = email,
            isGuest = isGuest,
            avatarId = avatarId,
            googlePhotoUrl = googlePhotoUrl,
            localPhotoPath = customAvatarPath,
            savedSetsCount = userStudySets.size,
            savedDecksCount = userDecks.size,
            examCount = examResults.size,
            friendsCount = friendsList.size,
            bestFriendName = bestFriend?.friendName.orEmpty(),
            bestStreakCount = bestFriend?.let { com.example.data.StreakIntimacyHelper.effectiveStreakCount(it) } ?: 0,
            bestIntimacyPoints = bestFriend?.intimacyPoints ?: 0,
            onSelectAvatar = { newId, newLocalPath ->
                prefsAndStats.setAvatarSelection(newId, newLocalPath)
                if (!isGuest) {
                    val grade = selectedGrade ?: 11
                    socialViewModel.syncProfile(
                        grade = grade,
                        isOnline = isOnline && onlineStatusEnabled,
                        avatarId = newId,
                        photoUrl = googlePhotoUrl.orEmpty()
                    )
                }
            },
            onOpenFriends = {
                showProfileDialog = false
                showFriendsDirectory = true
            },
            onUpgradeWithGoogle = {
                showProfileDialog = false
                onUpgradedToGoogle()
            },
            onOpenSettings = {
                showProfileDialog = false
                showSettings = true
            },
            onSignOut = {
                showProfileDialog = false
                if (isGuest) {
                    onExitGuest()
                } else {
                    performSignOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = onExitGuest
                    )
                }
            },
            onDismiss = { showProfileDialog = false }
        )
    }
}

@Composable
private fun ChatNavIcon(selected: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .semantics { contentDescription = "Trò chuyện" }
    ) {
        ChatBubbleIcon(
            selected = selected,
            modifier = Modifier.size(25.dp)
        )
    }
}

