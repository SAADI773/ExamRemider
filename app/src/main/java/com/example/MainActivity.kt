package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.Exam
import com.example.data.LocalAccount
import com.example.data.LocalExamRepository
import com.example.data.PageIntroId
import com.example.data.ReminderStage
import com.example.data.StudyWorkspaceRepository
import com.example.reminders.ExamAlarmScheduler
import com.example.ui.AppDestination
import com.example.ui.AppTab
import com.example.ui.ExamViewModel
import com.example.ui.UiState
import com.example.ui.components.AiAssistantV2Dialog
import com.example.ui.components.PageIntroOverlay
import com.example.ui.components.RunningAnimeCatOverlay
import com.example.ui.components.StarterSplashScreen
import com.example.ui.components.UpcomingExamsDrawerContent
import com.example.ui.screens.AddEditExamScreen
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.ExamDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyMaterialsScreen
import com.example.ui.screens.TodoScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.AppAccentPalette
import com.example.ui.theme.ExamReminderTheme
import com.example.ui.theme.ExamThemeTokens
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val deepLinkExamId = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ExamAlarmScheduler.ensureNotificationChannels(this)
        deepLinkExamId.value = intent?.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_ID)?.takeIf { it.isNotBlank() }

        setContent {
            val context = LocalContext.current
            val repository = remember(context) { LocalExamRepository(context.applicationContext) }
            val workspaceRepository = remember(context) { StudyWorkspaceRepository(context.applicationContext) }
            val themeMode by repository.themeMode.collectAsStateWithLifecycle()
            val accentPalette by repository.accentPalette.collectAsStateWithLifecycle()
            val pendingExamId by deepLinkExamId.collectAsStateWithLifecycle()

            ExamReminderTheme(
                themeMode = themeMode,
                accentPalette = accentPalette
            ) {
                ExamReminderApp(
                    repository = repository,
                    workspaceRepository = workspaceRepository,
                    themeMode = themeMode,
                    accentPalette = accentPalette,
                    deepLinkExamId = pendingExamId,
                    onConsumeDeepLink = { deepLinkExamId.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_ID)?.takeIf { it.isNotBlank() }?.let {
            deepLinkExamId.value = it
        }
    }
}

private enum class RootStage { SPLASH, WELCOME, SHELL }

@Composable
fun ExamReminderApp(
    repository: LocalExamRepository,
    workspaceRepository: StudyWorkspaceRepository,
    themeMode: ThemeMode,
    accentPalette: AppAccentPalette,
    deepLinkExamId: String?,
    onConsumeDeepLink: () -> Unit
) {
    val savedAccounts by repository.accounts.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeAccount by repository.activeAccount.collectAsStateWithLifecycle()
    val seenIntros by repository.seenIntros.collectAsStateWithLifecycle()
    val catCompanionEnabled by repository.catCompanionEnabled.collectAsStateWithLifecycle()
    var showSplash by remember { mutableStateOf(true) }

    val rootStage = when {
        showSplash -> RootStage.SPLASH
        activeAccount == null -> RootStage.WELCOME
        else -> RootStage.SHELL
    }

    AnimatedContent(
        targetState = rootStage,
        transitionSpec = {
            (fadeIn(tween(360, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.96f, animationSpec = tween(360, easing = FastOutSlowInEasing))) togetherWith
                (fadeOut(tween(260, easing = FastOutSlowInEasing)) +
                    scaleOut(targetScale = 1.03f, animationSpec = tween(260, easing = FastOutSlowInEasing)))
        },
        label = "root_stage_transition"
    ) { stage ->
        when (stage) {
            RootStage.SPLASH -> {
                StarterSplashScreen(onFinished = { showSplash = false })
            }

            RootStage.WELCOME -> {
                val isDark = ExamThemeTokens.isDark
                WelcomeScreen(
                    savedAccounts = savedAccounts,
                    onCreateAccount = { name, email, dept ->
                        repository.createAccount(name, email, dept)
                    },
                    onSignInIdentifier = { identifier ->
                        repository.signInToExistingAccount(identifier)
                    },
                    onSelectSavedAccount = { account ->
                        repository.enterExistingAccount(account)
                    },
                    onTryDemo = {
                        repository.enterDemoAccount()
                    },
                    isDarkTheme = isDark,
                    onToggleTheme = {
                        repository.setThemeMode(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                    },
                    isSupabaseConfigured = repository.isSupabaseConfigured,
                    onSupabaseSignUp = { name, email, password, dept ->
                        repository.signUpWithSupabase(name, email, password, dept)
                    },
                    onSupabaseSignIn = { email, password ->
                        repository.signInWithSupabase(email, password)
                    },
                    catCompanionEnabled = catCompanionEnabled
                )
            }

            RootStage.SHELL -> {
                val account = activeAccount
                if (account != null) {
                    key(account.id) {
                        AuthenticatedShell(
                            repository = repository,
                            workspaceRepository = workspaceRepository,
                            account = account,
                            themeMode = themeMode,
                            accentPalette = accentPalette,
                            seenIntros = seenIntros,
                            catCompanionEnabled = catCompanionEnabled,
                            deepLinkExamId = if (account.isDemo) null else deepLinkExamId,
                            onConsumeDeepLink = if (account.isDemo) ({}) else onConsumeDeepLink
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    repository: LocalExamRepository,
    workspaceRepository: StudyWorkspaceRepository,
    account: LocalAccount,
    themeMode: ThemeMode,
    accentPalette: AppAccentPalette,
    seenIntros: Set<String>,
    catCompanionEnabled: Boolean,
    deepLinkExamId: String?,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val isDarkTheme = ExamThemeTokens.isDark

    val viewModel: ExamViewModel = viewModel(
        key = account.id,
        factory = viewModelFactory {
            initializer {
                ExamViewModel(repository, account.id)
            }
        }
    )

    val examsState by viewModel.examsState.collectAsStateWithLifecycle()
    val filteredExams by viewModel.filteredExams.collectAsStateWithLifecycle()
    val scheduledAlerts by viewModel.scheduledAlerts.collectAsStateWithLifecycle()
    val preferences by viewModel.preferencesState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val selectedDayKey by viewModel.selectedDayKey.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val syncStatus by repository.syncStatus.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(AppTab.EXAMS) }
    var destination by remember { mutableStateOf<AppDestination>(AppDestination.Tabs) }
    var armedAlarmCount by remember { mutableIntStateOf(0) }
    var showAiV2Dialog by remember { mutableStateOf(false) }

    LaunchedEffect(account.id) {
        workspaceRepository.ensureDemoSeeded(account.id)
    }

    val todos by workspaceRepository.observeTodos(account.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val folders by workspaceRepository.observeFolders(account.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val materials by workspaceRepository.observeMaterials(account.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val activeTodoCount = todos.count { !it.completed }

    var hasNotifPermission by remember {
        mutableStateOf(ExamAlarmScheduler.hasNotificationPermission(context))
    }
    var canExactAlarm by remember {
        mutableStateOf(ExamAlarmScheduler.canScheduleExactAlarms(context))
    }

    // Refresh permissions when returning from system Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = ExamAlarmScheduler.hasNotificationPermission(context)
                canExactAlarm = ExamAlarmScheduler.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || ExamAlarmScheduler.hasNotificationPermission(context)
        if (granted) {
            viewModel.emitFeedback("Notifications enabled for your exam alerts")
        } else {
            viewModel.emitFeedback("Notifications are off. Enable them in Settings to hear alerts.")
        }
    }

    val requestNotificationPermission: () -> Unit = {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                ExamAlarmScheduler.openNotificationSettings(context)
            }
        } catch (_: Exception) {
            ExamAlarmScheduler.openNotificationSettings(context)
        }
    }

    val homeIntroSeen = PageIntroId.HOME.key in seenIntros

    // Ask once for notification permission on real local accounts after the first-time intro closes
    LaunchedEffect(account.isDemo, homeIntroSeen) {
        if (!account.isDemo && homeIntroSeen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Automatically sync cloud-backed accounts with Supabase when entering the shell
    LaunchedEffect(account.id, account.isCloudBacked) {
        if (account.isCloudBacked && repository.isSupabaseConfigured) {
            repository.syncWithSupabase()
        }
    }

    // Keep real AlarmManager alarms synced off the main thread for local student accounts
    LaunchedEffect(examsState, account.isDemo) {
        if (examsState is UiState.Success) {
            val exams = (examsState as UiState.Success<List<Exam>>).data
            armedAlarmCount = if (account.isDemo) {
                val now = System.currentTimeMillis()
                exams.sumOf { it.upcomingReminderCount(now) }
            } else {
                withContext(Dispatchers.IO) {
                    runCatching { ExamAlarmScheduler.syncAlarmsForExams(context, exams) }
                        .getOrDefault(0)
                }
            }
        }
    }

    // Deep link from notification tap -> open that Exam's detail screen
    LaunchedEffect(deepLinkExamId, examsState) {
        val id = deepLinkExamId ?: return@LaunchedEffect
        val list = (examsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (list.any { it.id == id }) {
            destination = AppDestination.ExamDetail(id)
            onConsumeDeepLink()
        }
    }

    // Show user feedback snackbars
    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val sendTestAlert: (Exam?, ReminderStage) -> Unit = { exam, stage ->
        if (!hasNotifPermission) {
            requestNotificationPermission()
        } else {
            val targetTitle = exam?.title ?: "Calculus Midterm (Sample)"
            val targetCode = exam?.courseCode ?: "MATH-201"
            val targetRoom = exam?.room ?: "Hall A"
            val targetSeat = exam?.seat ?: "12"
            val targetTime = exam?.examTimeMillis ?: (System.currentTimeMillis() + stage.offsetMillis)
            val posted = ExamAlarmScheduler.showNotification(
                context = context,
                examId = exam?.id.orEmpty(),
                title = targetTitle,
                courseCode = targetCode,
                room = targetRoom,
                seat = targetSeat,
                examTimeMillis = targetTime,
                stage = stage,
                isTest = true
            )
            viewModel.emitFeedback(
                if (posted) "Test notification sent! Check your status bar."
                else "Unable to post notification. Check permissions."
            )
        }
    }

    val allExams = (examsState as? UiState.Success)?.data.orEmpty()
    val showChrome = destination is AppDestination.Tabs
    val firstName = account.fullName.trim().substringBefore(" ")

    val activeIntro = when (destination) {
        is AppDestination.Tabs -> when (currentTab) {
            AppTab.EXAMS -> PageIntroId.HOME
            AppTab.ALERTS -> PageIntroId.ALERTS
            AppTab.TODO -> PageIntroId.HOME
            AppTab.FOLDERS -> PageIntroId.HOME
            AppTab.SETTINGS -> PageIntroId.SETTINGS
        }
        is AppDestination.ExamDetail -> PageIntroId.EXAM_DETAIL
        is AppDestination.AddEditExam -> PageIntroId.ADD_EDIT
    }
    val showIntroOverlay = (currentTab == AppTab.EXAMS || currentTab == AppTab.ALERTS || currentTab == AppTab.SETTINGS || destination !is AppDestination.Tabs) &&
        activeIntro.key !in seenIntros

    val upcomingForDrawer = remember(allExams, nowMillis / 60_000L) {
        allExams.filter {
            !it.completed && (it.examTimeMillis > nowMillis || it.isInProgress(nowMillis))
        }.sortedBy { it.examTimeMillis }
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val handleSignOut: () -> Unit = {
        if (!account.isDemo) {
            ExamAlarmScheduler.cancelAllAlarms(context)
        }
        repository.signOut()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showChrome,
        drawerContent = {
            UpcomingExamsDrawerContent(
                upcomingExams = upcomingForDrawer,
                nowMillis = nowMillis,
                currentTab = currentTab,
                isDemoMode = account.isDemo,
                onClose = { scope.launch { drawerState.close() } },
                onSelectExam = { examId ->
                    scope.launch { drawerState.close() }
                    destination = AppDestination.ExamDetail(examId)
                },
                onAddExamClick = {
                    scope.launch { drawerState.close() }
                    destination = AppDestination.AddEditExam(null)
                },
                onSelectTab = { tab ->
                    scope.launch { drawerState.close() }
                    destination = AppDestination.Tabs
                    currentTab = tab
                },
                onOpenAiAssistantV2 = {
                    scope.launch { drawerState.close() }
                    showAiV2Dialog = true
                },
                todoActiveCount = activeTodoCount,
                folderCount = folders.size
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWide && showChrome) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = { TabIcon(tab, selected) },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                        if (!isWide && showChrome) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = { TabIcon(tab, selected) },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = destination to currentTab,
                            transitionSpec = {
                                val (fromDest, fromTab) = initialState
                                val (toDest, toTab) = targetState
                                val spec = tween<androidx.compose.ui.unit.IntOffset>(
                                    durationMillis = 300,
                                    easing = FastOutSlowInEasing
                                )
                                val fadeSpec = tween<Float>(durationMillis = 240)
                                val scaleSpec = tween<Float>(
                                    durationMillis = 300,
                                    easing = FastOutSlowInEasing
                                )

                                when {
                                    fromDest is AppDestination.Tabs && toDest !is AppDestination.Tabs -> {
                                        // Push into Detail or Add/Edit screen
                                        (slideInHorizontally(spec) { it / 3 } +
                                            scaleIn(scaleSpec, initialScale = 0.94f) +
                                            fadeIn(fadeSpec)) togetherWith
                                            (slideOutHorizontally(spec) { -it / 5 } +
                                                scaleOut(scaleSpec, targetScale = 0.96f) +
                                                fadeOut(fadeSpec))
                                    }

                                    fromDest !is AppDestination.Tabs && toDest is AppDestination.Tabs -> {
                                        // Pop back to Tabs
                                        (slideInHorizontally(spec) { -it / 4 } +
                                            scaleIn(scaleSpec, initialScale = 0.96f) +
                                            fadeIn(fadeSpec)) togetherWith
                                            (slideOutHorizontally(spec) { it / 3 } +
                                                scaleOut(scaleSpec, targetScale = 0.94f) +
                                                fadeOut(fadeSpec))
                                    }

                                    fromDest is AppDestination.Tabs && toDest is AppDestination.Tabs -> {
                                        // Directional slide across tabs
                                        val forward = toTab.ordinal >= fromTab.ordinal
                                        val dir = if (forward) 1 else -1
                                        (slideInHorizontally(spec) { dir * (it / 5) } +
                                            scaleIn(scaleSpec, initialScale = 0.96f) +
                                            fadeIn(fadeSpec)) togetherWith
                                            (slideOutHorizontally(spec) { -dir * (it / 5) } +
                                                scaleOut(scaleSpec, targetScale = 0.96f) +
                                                fadeOut(fadeSpec))
                                    }

                                    else -> {
                                        // Detail <-> Add/Edit swap
                                        (slideInHorizontally(spec) { it / 4 } +
                                            scaleIn(scaleSpec, initialScale = 0.95f) +
                                            fadeIn(fadeSpec)) togetherWith
                                            (slideOutHorizontally(spec) { -it / 4 } +
                                                scaleOut(scaleSpec, targetScale = 0.95f) +
                                                fadeOut(fadeSpec))
                                    }
                                }
                            },
                            label = "app_navigation"
                        ) { (dest, tab) ->
                            when (dest) {
                                is AppDestination.Tabs -> {
                                    when (tab) {
                                        AppTab.EXAMS -> HomeScreen(
                                            examsState = examsState,
                                            filteredExams = filteredExams,
                                            searchQuery = searchQuery,
                                            selectedFilter = selectedFilter,
                                            nowMillis = nowMillis,
                                            hasNotificationPermission = hasNotifPermission,
                                            onRequestNotificationPermission = requestNotificationPermission,
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onFilterSelected = viewModel::selectFilter,
                                            onExamClick = { id -> destination = AppDestination.ExamDetail(id) },
                                            onAddExamClick = { destination = AppDestination.AddEditExam(null) },
                                            isDemoMode = account.isDemo,
                                            onExitDemo = handleSignOut,
                                            isDarkTheme = isDarkTheme,
                                            onToggleTheme = {
                                                repository.setThemeMode(
                                                    if (isDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK
                                                )
                                            },
                                            greetingName = firstName,
                                            onOpenAlerts = { currentTab = AppTab.ALERTS },
                                            onSendTestAlert = {
                                                sendTestAlert(
                                                    allExams.firstOrNull { !it.completed && it.examTimeMillis > nowMillis },
                                                    ReminderStage.ONE_HOUR
                                                )
                                            },
                                            onReplayGuides = {
                                                repository.resetAllIntros()
                                            },
                                            onToggleExamCompleted = { examId, done ->
                                                viewModel.toggleCompleted(examId, done)
                                            },
                                            onDeleteExam = { examId ->
                                                val removed = allExams.firstOrNull { it.id == examId }
                                                viewModel.deleteExam(
                                                    examId = examId,
                                                    emitRemovedFeedback = removed == null
                                                ) {
                                                    if (removed != null) {
                                                        scope.launch {
                                                            snackbarHostState.currentSnackbarData?.dismiss()
                                                            val res = snackbarHostState.showSnackbar(
                                                                message = "Removed \"${removed.title}\"",
                                                                actionLabel = "Undo",
                                                                duration = SnackbarDuration.Short
                                                            )
                                                            if (res == SnackbarResult.ActionPerformed) {
                                                                viewModel.restoreExam(removed)
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            selectedDayKey = selectedDayKey,
                                            onSelectDayKey = viewModel::selectDayKey,
                                            onClearAllFilters = viewModel::clearAllFilters,
                                            onRetryLoad = viewModel::retryLoad,
                                            onRestoreDemoData = viewModel::restoreDemoExams,
                                            onOpenSidebar = { scope.launch { drawerState.open() } },
                                            accountEmail = account.email,
                                            isCloudBacked = account.isCloudBacked,
                                            onOpenSettings = { currentTab = AppTab.SETTINGS }
                                        )

                                        AppTab.ALERTS -> AlertsScreen(
                                            alerts = scheduledAlerts,
                                            nowMillis = nowMillis,
                                            hasNotificationPermission = hasNotifPermission,
                                            canExactAlarm = canExactAlarm,
                                            onRequestNotificationPermission = requestNotificationPermission,
                                            onOpenExactAlarmSettings = { ExamAlarmScheduler.openExactAlarmSettings(context) },
                                            onToggleStage = viewModel::toggleReminderStage,
                                            onExamClick = { id -> destination = AppDestination.ExamDetail(id) },
                                            onSendTestAlert = {
                                                sendTestAlert(
                                                    allExams.firstOrNull { !it.completed && it.examTimeMillis > nowMillis },
                                                    ReminderStage.ONE_HOUR
                                                )
                                            }
                                        )

                                        AppTab.TODO -> TodoScreen(
                                            todos = todos,
                                            onAddTodo = { draft ->
                                                workspaceRepository.addTodo(account.id, draft)
                                                    .onSuccess { viewModel.emitFeedback("Task added to your To-Do list") }
                                            },
                                            onToggleTodo = { id, done ->
                                                workspaceRepository.toggleTodo(account.id, id, done)
                                            },
                                            onDeleteTodo = { id ->
                                                val removed = workspaceRepository.deleteTodo(account.id, id)
                                                if (removed != null) {
                                                    scope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        val res = snackbarHostState.showSnackbar(
                                                            message = "Deleted \"${removed.title}\"",
                                                            actionLabel = "Undo",
                                                            duration = SnackbarDuration.Short
                                                        )
                                                        if (res == SnackbarResult.ActionPerformed) {
                                                            workspaceRepository.restoreTodo(account.id, removed)
                                                        }
                                                    }
                                                }
                                            },
                                            onClearCompleted = {
                                                workspaceRepository.clearCompletedTodos(account.id)
                                                viewModel.emitFeedback("Completed tasks cleared")
                                            },
                                            onOpenSidebar = { scope.launch { drawerState.open() } }
                                        )

                                        AppTab.FOLDERS -> StudyMaterialsScreen(
                                            folders = folders,
                                            materials = materials,
                                            onCreateFolder = { name, desc, subjectKey ->
                                                workspaceRepository.createFolder(account.id, name, desc, subjectKey)
                                                    .onSuccess { viewModel.emitFeedback("Folder \"$name\" created") }
                                            },
                                            onDeleteFolder = { folderId ->
                                                workspaceRepository.deleteFolder(account.id, folderId)
                                                viewModel.emitFeedback("Folder deleted")
                                            },
                                            onAddMaterial = { draft ->
                                                workspaceRepository.addMaterial(account.id, draft)
                                                    .onSuccess { viewModel.emitFeedback("Material saved to folder") }
                                            },
                                            onToggleMaterialDone = { id, done ->
                                                workspaceRepository.toggleMaterialDone(account.id, id, done)
                                            },
                                            onDeleteMaterial = { id ->
                                                workspaceRepository.deleteMaterial(account.id, id)
                                                viewModel.emitFeedback("Material removed")
                                            },
                                            onOpenSidebar = { scope.launch { drawerState.open() } },
                                            onFeedback = viewModel::emitFeedback
                                        )

                                        AppTab.SETTINGS -> SettingsScreen(
                                            displayName = account.fullName,
                                            email = account.email,
                                            isDemoMode = account.isDemo,
                                            preferences = preferences,
                                            armedAlarmCount = armedAlarmCount,
                                            hasNotificationPermission = hasNotifPermission,
                                            canExactAlarm = canExactAlarm,
                                            onRequestNotificationPermission = requestNotificationPermission,
                                            onOpenNotificationSettings = { ExamAlarmScheduler.openNotificationSettings(context) },
                                            onOpenExactAlarmSettings = { ExamAlarmScheduler.openExactAlarmSettings(context) },
                                            onPreferencesChange = viewModel::updateDefaultPreferences,
                                            onSendTestAlert = {
                                                sendTestAlert(
                                                    allExams.firstOrNull { !it.completed && it.examTimeMillis > nowMillis },
                                                    ReminderStage.ONE_DAY
                                                )
                                            },
                                            onRescheduleAll = {
                                                if (account.isDemo) {
                                                    val now = System.currentTimeMillis()
                                                    armedAlarmCount = allExams.sumOf { it.upcomingReminderCount(now) }
                                                    viewModel.emitFeedback("Previewing $armedAlarmCount demo alerts (create an account for real alarms)")
                                                } else {
                                                    val count = ExamAlarmScheduler.syncAlarmsForExams(context, allExams)
                                                    armedAlarmCount = count
                                                    viewModel.emitFeedback("Synced $count upcoming device alarms")
                                                }
                                            },
                                            onSignOut = handleSignOut,
                                            themeMode = themeMode,
                                            accentPalette = accentPalette,
                                            onThemeModeChange = repository::setThemeMode,
                                            onAccentPaletteChange = repository::setAccentPalette,
                                            onReplayGuides = {
                                                repository.resetAllIntros()
                                                viewModel.emitFeedback("Page guides reset — showing this page's story")
                                            },
                                            isCloudBacked = account.isCloudBacked,
                                            isSupabaseConfigured = repository.isSupabaseConfigured,
                                            syncStatus = syncStatus,
                                            onSyncNow = {
                                                scope.launch {
                                                    repository.syncWithSupabase()
                                                        .onSuccess { count ->
                                                            viewModel.emitFeedback("Synced $count exams with Supabase")
                                                        }
                                                        .onFailure { err ->
                                                            viewModel.emitFeedback(err.message ?: "Supabase sync failed")
                                                        }
                                                }
                                            },
                                            onTestSupabaseConnection = {
                                                scope.launch {
                                                    repository.checkSupabaseConnection()
                                                        .onSuccess { msg -> viewModel.emitFeedback(msg) }
                                                        .onFailure { err ->
                                                            viewModel.emitFeedback(err.message ?: "Unable to reach Supabase")
                                                        }
                                                }
                                            },
                                            catCompanionEnabled = catCompanionEnabled,
                                            onCatCompanionEnabledChange = { enabled ->
                                                repository.setCatCompanionEnabled(enabled)
                                                viewModel.emitFeedback(
                                                    if (enabled) "Mochi the study cat is back! 🐾"
                                                    else "Study cat turned off. Enable anytime in Settings."
                                                )
                                            }
                                        )
                                    }
                                }

                                is AppDestination.ExamDetail -> {
                                    val exam = allExams.firstOrNull { it.id == dest.examId }
                                    if (exam == null) {
                                        LaunchedEffect(dest.examId) {
                                            destination = AppDestination.Tabs
                                        }
                                    } else {
                                        ExamDetailScreen(
                                            exam = exam,
                                            nowMillis = nowMillis,
                                            onBack = { destination = AppDestination.Tabs },
                                            onEdit = { destination = AppDestination.AddEditExam(exam.id) },
                                            onDelete = {
                                                viewModel.deleteExam(exam.id) {
                                                    destination = AppDestination.Tabs
                                                }
                                            },
                                            onToggleCompleted = { done ->
                                                viewModel.toggleCompleted(exam.id, done)
                                            },
                                            onToggleStage = { stage, enabled ->
                                                viewModel.toggleReminderStage(exam.id, stage, enabled)
                                            },
                                            onSendTestNotification = { target, stage ->
                                                sendTestAlert(target, stage)
                                            }
                                        )
                                    }
                                }

                                is AppDestination.AddEditExam -> {
                                    val existing = dest.examId?.let { id -> allExams.firstOrNull { it.id == id } }
                                    AddEditExamScreen(
                                        existingExam = existing,
                                        defaults = preferences,
                                        isSaving = isSaving,
                                        onBack = {
                                            destination = if (existing != null) {
                                                AppDestination.ExamDetail(existing.id)
                                            } else {
                                                AppDestination.Tabs
                                            }
                                        },
                                        onSave = { draft ->
                                            viewModel.saveExam(draft) { _ ->
                                                currentTab = AppTab.EXAMS
                                                destination = AppDestination.Tabs
                                            }
                                        }
                                    )
                                }
                            }
                        }

                    }
                }
            }

            // Full-screen roaming anime cat mascot (moves freely across the entire screen, including over nav bar!)
            val nextUpcomingExam = remember(allExams, nowMillis / 60_000L) {
                allExams.filter { !it.completed && it.examTimeMillis > nowMillis }
                    .minByOrNull { it.examTimeMillis }
            }
            val dynamicCatMessage = remember(nextUpcomingExam?.id, nowMillis / 60_000L) {
                nextUpcomingExam?.let { exam ->
                    val diffHours = ((exam.examTimeMillis - nowMillis) / 3_600_000L).coerceAtLeast(0L)
                    val shortName = exam.title.take(18)
                    if (diffHours >= 24L) {
                        "Next: $shortName in ${diffHours / 24L}d! Fighting~"
                    } else if (diffHours >= 1L) {
                        "Next: $shortName in ${diffHours}h! Meow~"
                    } else {
                        "$shortName starts soon! You got this! ✨"
                    }
                }
            }
            RunningAnimeCatOverlay(
                enabled = catCompanionEnabled && !showIntroOverlay && destination !is AppDestination.AddEditExam && !showAiV2Dialog,
                bottomPadding = 4.dp,
                dynamicMessage = dynamicCatMessage,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            )
        }

        // AI Assistant v2.0 Coming Soon popup (triggered from the Sidebar)
        if (showAiV2Dialog) {
            AiAssistantV2Dialog(onDismiss = { showAiV2Dialog = false })
        }

        // First-time per-page story & function intro overlay with Skip option
        AnimatedVisibility(
            visible = showIntroOverlay,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            PageIntroOverlay(
                intro = activeIntro,
                onGotIt = { repository.markIntroSeen(activeIntro) },
                onSkipAll = {
                    repository.skipAllIntros()
                    viewModel.emitFeedback("Guides skipped — replay anytime from Settings")
                }
            )
        }
    }
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.EXAMS -> if (selected) Icons.Rounded.School else Icons.Outlined.School
        AppTab.ALERTS -> if (selected) Icons.Rounded.Notifications else Icons.Outlined.Notifications
        AppTab.TODO -> if (selected) Icons.Rounded.TaskAlt else Icons.Outlined.TaskAlt
        AppTab.FOLDERS -> if (selected) Icons.Rounded.Folder else Icons.Outlined.Folder
        AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}
