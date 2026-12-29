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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.Exam
import com.example.data.ExamRepository
import com.example.data.InMemoryDemoExamDataSource
import com.example.data.ReminderStage
import com.example.reminders.ExamAlarmScheduler
import com.example.ui.AppDestination
import com.example.ui.AppTab
import com.example.ui.ExamViewModel
import com.example.ui.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AddEditExamScreen
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.ExamDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ExamReminderTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val deepLinkExamId = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ExamAlarmScheduler.ensureNotificationChannels(this)
        deepLinkExamId.value = intent?.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_ID)?.takeIf { it.isNotBlank() }

        setContent {
            ExamReminderTheme {
                val pendingExamId by deepLinkExamId.collectAsStateWithLifecycle()
                ExamReminderApp(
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

@Composable
fun ExamReminderApp(
    deepLinkExamId: String?,
    onConsumeDeepLink: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isDemoMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isDemoMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                AuthenticatedShell(
                    accountKey = user.uid,
                    displayName = user.displayName.orEmpty(),
                    email = user.email.orEmpty(),
                    isDemoMode = false,
                    deepLinkExamId = deepLinkExamId,
                    onConsumeDeepLink = onConsumeDeepLink,
                    onExitDemo = {}
                )
            }
        }

        isDemoMode -> {
            key(InMemoryDemoExamDataSource.DEMO_USER_ID) {
                AuthenticatedShell(
                    accountKey = InMemoryDemoExamDataSource.DEMO_USER_ID,
                    displayName = InMemoryDemoExamDataSource.DEMO_DISPLAY_NAME,
                    email = InMemoryDemoExamDataSource.DEMO_EMAIL,
                    isDemoMode = true,
                    deepLinkExamId = null,
                    onConsumeDeepLink = {},
                    onExitDemo = { isDemoMode = false }
                )
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = {
                    isDemoMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onTryDemo = { isDemoMode = true }
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    accountKey: String,
    displayName: String,
    email: String,
    isDemoMode: Boolean,
    deepLinkExamId: String?,
    onConsumeDeepLink: () -> Unit,
    onExitDemo: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: ExamViewModel = viewModel(
        key = accountKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (isDemoMode) {
                    InMemoryDemoExamDataSource(accountKey)
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    ExamRepository(db)
                }
                ExamViewModel(dataSource, accountKey)
            }
        }
    )

    val examsState by viewModel.examsState.collectAsStateWithLifecycle()
    val filteredExams by viewModel.filteredExams.collectAsStateWithLifecycle()
    val scheduledAlerts by viewModel.scheduledAlerts.collectAsStateWithLifecycle()
    val preferences by viewModel.preferencesState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.EXAMS) }
    var destination by remember { mutableStateOf<AppDestination>(AppDestination.Tabs) }
    var armedAlarmCount by remember { mutableIntStateOf(0) }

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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ExamAlarmScheduler.openNotificationSettings(context)
        }
    }

    // Automatically request POST_NOTIFICATIONS once on first authenticated launch if missing
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Keep real AlarmManager alarms synced with Firestore exam list (skip in Demo Mode)
    LaunchedEffect(examsState, isDemoMode) {
        if (examsState is UiState.Success) {
            val exams = (examsState as UiState.Success<List<Exam>>).data
            armedAlarmCount = if (isDemoMode) {
                val now = System.currentTimeMillis()
                exams.sumOf { it.upcomingReminderCount(now) }
            } else {
                ExamAlarmScheduler.syncAlarmsForExams(context, exams)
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
                floatingActionButton = {
                    if (showChrome && currentTab == AppTab.EXAMS) {
                        ExtendedFloatingActionButton(
                            onClick = { destination = AppDestination.AddEditExam(null) },
                            containerColor = MaterialTheme.colorScheme.onBackground,
                            contentColor = MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(18.dp),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(R.string.add_exam),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            modifier = Modifier.testTag("fab_add_exam")
                        )
                    }
                },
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
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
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
                                        isDemoMode = isDemoMode,
                                        onExitDemo = onExitDemo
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

                                    AppTab.SETTINGS -> SettingsScreen(
                                        displayName = displayName,
                                        email = email,
                                        isDemoMode = isDemoMode,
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
                                            if (isDemoMode) {
                                                val now = System.currentTimeMillis()
                                                armedAlarmCount = allExams.sumOf { it.upcomingReminderCount(now) }
                                                viewModel.emitFeedback("Previewing $armedAlarmCount demo alerts (sign in for real alarms)")
                                            } else {
                                                val count = ExamAlarmScheduler.syncAlarmsForExams(context, allExams)
                                                armedAlarmCount = count
                                                viewModel.emitFeedback("Synced $count upcoming device alarms")
                                            }
                                        },
                                        onSignOut = {
                                            if (isDemoMode) {
                                                onExitDemo()
                                            } else {
                                                signOut(
                                                    credentialManager = credentialManager,
                                                    scope = scope,
                                                    onBeforeSignOut = {
                                                        ExamAlarmScheduler.cancelAllAlarms(context)
                                                    }
                                                )
                                            }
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
                                        viewModel.saveExam(draft) { savedId ->
                                            destination = AppDestination.ExamDetail(savedId)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.EXAMS -> if (selected) Icons.Rounded.School else Icons.Outlined.School
        AppTab.ALERTS -> if (selected) Icons.Rounded.Notifications else Icons.Outlined.Notifications
        AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}
