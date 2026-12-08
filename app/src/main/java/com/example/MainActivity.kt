package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.FirestoreHabitDataSource
import com.example.data.HabitRepository
import com.example.data.UserPreferences
import com.example.data.UserPreferencesStore
import com.example.data.local.CadenceLocalDatabase
import com.example.data.local.LocalHabitDataSource
import com.example.domain.ImportedHabitBundle
import com.example.model.Habit
import com.example.ui.components.DayDetailDialog
import com.example.ui.components.HabitDetailDialog
import com.example.ui.components.HabitEditorDialog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackupExportScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.CadenceTheme
import com.example.util.DateKey
import com.example.viewmodel.CadenceDashboardData
import com.example.viewmodel.CadenceViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class CadenceTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("Today", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    STATS("Stats", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph),
    JOURNAL("Notes", Icons.Rounded.EditNote, Icons.Outlined.EditNote),
    BACKUP("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { UserPreferencesStore(context.applicationContext) }
    val prefs by prefsStore.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())

    val darkTheme = when (prefs.themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }

    CadenceTheme(darkTheme = darkTheme) {
        var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
        DisposableEffect(Unit) {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }

        val user = currentUser
        when {
            user != null -> {
                key(user.uid) {
                    CadenceShell(
                        user = user,
                        isLocalOnly = false,
                        prefsStore = prefsStore
                    )
                }
            }
            prefs.localOnlyMode -> {
                key("local_only") {
                    CadenceShell(
                        user = null,
                        isLocalOnly = true,
                        prefsStore = prefsStore
                    )
                }
            }
            else -> {
                AuthScreen(
                    onAuthSuccess = {
                        scope.launch { prefsStore.setLocalOnlyMode(false) }
                        currentUser = Firebase.auth.currentUser
                    },
                    onContinueWithoutGoogle = {
                        scope.launch { prefsStore.setLocalOnlyMode(true) }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CadenceShell(
    user: FirebaseUser?,
    isLocalOnly: Boolean,
    prefsStore: UserPreferencesStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val sessionKey = if (user != null) "cloud_${user.uid}" else "local_only"

    val viewModel: CadenceViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (user != null) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    FirestoreHabitDataSource(HabitRepository(db), user.uid)
                } else {
                    val dao = CadenceLocalDatabase.getInstance(app.applicationContext).habitDao()
                    LocalHabitDataSource(dao)
                }
                CadenceViewModel(
                    dataSource = dataSource,
                    prefsStore = UserPreferencesStore(app.applicationContext),
                    sessionKey = sessionKey
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val selectedStatsHabitId by viewModel.selectedStatsHabitId.collectAsStateWithLifecycle()
    val trendWindowDays by viewModel.trendWindowDays.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val isBackupRunning by viewModel.isBackupRunning.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(CadenceTab.TODAY) }
    var showHabitEditor by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var inspectingHabitId by remember { mutableStateOf<String?>(null) }
    var inspectingDay by remember { mutableStateOf<DateKey?>(null) }
    var pendingLocalMergeBundle by remember { mutableStateOf<ImportedHabitBundle?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // If user just signed in with Google after previously creating local habits, offer one-tap merge
    LaunchedEffect(user?.uid, userPreferences.skipLocalMergePrompt) {
        if (user != null && !userPreferences.skipLocalMergePrompt) {
            val localSource = LocalHabitDataSource(
                CadenceLocalDatabase.getInstance(context.applicationContext).habitDao()
            )
            val localBundle = localSource.loadAllLocalBundle()
            if (localBundle != null && localBundle.habits.isNotEmpty()) {
                pendingLocalMergeBundle = localBundle
            }
        }
    }

    var showQuickMenu by remember { mutableStateOf(false) }

    LaunchedEffect(userPreferences.showDailyNotes) {
        if (!userPreferences.showDailyNotes && currentTab == CadenceTab.JOURNAL) {
            currentTab = CadenceTab.TODAY
        }
    }

    val visibleTabs = remember(userPreferences.showDailyNotes) {
        if (userPreferences.showDailyNotes) {
            CadenceTab.entries
        } else {
            CadenceTab.entries.filter { it != CadenceTab.JOURNAL }
        }
    }

    BackHandler(enabled = currentTab != CadenceTab.TODAY) {
        currentTab = CadenceTab.TODAY
    }

    val dashboardData = (dashboardState as? UiState.Success)?.data ?: CadenceDashboardData()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (currentTab) {
                                CadenceTab.TODAY -> stringResource(R.string.app_name)
                                CadenceTab.STATS -> "Statistics"
                                CadenceTab.JOURNAL -> "Daily Notes"
                                CadenceTab.BACKUP -> "Settings"
                            },
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    actions = {
                        Box {
                            IconButton(
                                onClick = { showQuickMenu = true },
                                modifier = Modifier.testTag("quick_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Display options"
                                )
                            }
                            DropdownMenu(
                                expanded = showQuickMenu,
                                onDismissRequest = { showQuickMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Simple mode") },
                                    trailingIcon = {
                                        Switch(
                                            checked = userPreferences.simpleMode,
                                            onCheckedChange = { viewModel.setSimpleMode(it) },
                                            modifier = Modifier.testTag("menu_simple_mode_switch")
                                        )
                                    },
                                    onClick = { viewModel.setSimpleMode(!userPreferences.simpleMode) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Daily notes") },
                                    trailingIcon = {
                                        Switch(
                                            checked = userPreferences.showDailyNotes,
                                            onCheckedChange = { viewModel.setShowDailyNotes(it) }
                                        )
                                    },
                                    onClick = { viewModel.setShowDailyNotes(!userPreferences.showDailyNotes) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Progress graph") },
                                    trailingIcon = {
                                        Switch(
                                            checked = userPreferences.showTrendGraph,
                                            onCheckedChange = { viewModel.setShowTrendGraph(it) }
                                        )
                                    },
                                    onClick = { viewModel.setShowTrendGraph(!userPreferences.showTrendGraph) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Year grid") },
                                    trailingIcon = {
                                        Switch(
                                            checked = userPreferences.showYearGrid,
                                            onCheckedChange = { viewModel.setShowYearGrid(it) }
                                        )
                                    },
                                    onClick = { viewModel.setShowYearGrid(!userPreferences.showYearGrid) }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("All settings") },
                                    onClick = {
                                        showQuickMenu = false
                                        currentTab = CadenceTab.BACKUP
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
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
            },
            floatingActionButton = {
                if (currentTab == CadenceTab.TODAY) {
                    FloatingActionButton(
                        onClick = {
                            editingHabit = null
                            showHabitEditor = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_habit_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create new habit")
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        when (val state = dashboardState) {
                            is UiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }

                            is UiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Unable to load habits",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                text = state.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            is UiState.Success -> {
                                val data = state.data
                                when (currentTab) {
                                    CadenceTab.TODAY -> TodayScreen(
                                        habits = data.habits,
                                        entries = data.entries,
                                        dayNotes = data.dayNotes,
                                        selectedDate = selectedDate,
                                        simpleMode = userPreferences.simpleMode,
                                        showDailyNotes = userPreferences.showDailyNotes,
                                        onSelectDate = viewModel::selectDate,
                                        onShiftDate = viewModel::shiftDate,
                                        onToggleHabit = viewModel::toggleHabitOnDate,
                                        onOpenHabitDetail = { inspectingHabitId = it.id },
                                        onOpenDayDetail = { inspectingDay = it },
                                        onOpenNewHabit = {
                                            editingHabit = null
                                            showHabitEditor = true
                                        }
                                    )

                                    CadenceTab.STATS -> AnalyticsScreen(
                                        habits = data.habits,
                                        entries = data.entries,
                                        dayNotes = data.dayNotes,
                                        selectedHabitId = selectedStatsHabitId,
                                        trendWindowDays = trendWindowDays,
                                        selectedMonth = selectedMonth,
                                        selectedYear = selectedYear,
                                        selectedDate = selectedDate,
                                        simpleMode = userPreferences.simpleMode,
                                        showTrendGraph = userPreferences.showTrendGraph,
                                        showYearGrid = userPreferences.showYearGrid,
                                        onSelectHabit = viewModel::selectStatsHabit,
                                        onSelectTrendWindow = viewModel::setTrendWindowDays,
                                        onShiftMonth = viewModel::shiftMonth,
                                        onShiftYear = viewModel::shiftYear,
                                        onDayClick = { d ->
                                            viewModel.selectDate(d)
                                            inspectingDay = d
                                        },
                                        onOpenHabitDetail = { inspectingHabitId = it.id }
                                    )

                                    CadenceTab.JOURNAL -> JournalScreen(
                                        habits = data.habits,
                                        entries = data.entries,
                                        dayNotes = data.dayNotes,
                                        selectedDate = selectedDate,
                                        onOpenDayDetail = { inspectingDay = it }
                                    )

                                    CadenceTab.BACKUP -> BackupExportScreen(
                                        isGoogleConnected = !isLocalOnly && user != null,
                                        userEmail = user?.email,
                                        userName = user?.displayName,
                                        habits = data.habits,
                                        entries = data.entries,
                                        dayNotes = data.dayNotes,
                                        backups = data.backups,
                                        preferences = userPreferences,
                                        isBackupRunning = isBackupRunning,
                                        selectedYear = selectedYear,
                                        onToggleSimpleMode = viewModel::setSimpleMode,
                                        onToggleDailyNotes = viewModel::setShowDailyNotes,
                                        onToggleTrendGraph = viewModel::setShowTrendGraph,
                                        onToggleYearGrid = viewModel::setShowYearGrid,
                                        onToggleAutoBackup = viewModel::setAutoDailyBackup,
                                        onBackupNow = viewModel::backupNow,
                                        onRestoreBackup = viewModel::restoreBackup,
                                        onDeleteBackup = viewModel::deleteBackup,
                                        onImportBundle = { bundle -> viewModel.importBundle(bundle) },
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onConnectGoogle = {
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = {
                                                    scope.launch {
                                                        prefsStore.setLocalOnlyMode(false)
                                                    }
                                                },
                                                onAuthError = { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                },
                                                scope = scope
                                            )
                                        },
                                        onSwitchToLocalMode = {
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = {
                                                    scope.launch { prefsStore.setLocalOnlyMode(true) }
                                                }
                                            )
                                        },
                                        onSignOut = {
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = {
                                                    scope.launch { prefsStore.setLocalOnlyMode(false) }
                                                }
                                            )
                                        },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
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

    if (showHabitEditor) {
        HabitEditorDialog(
            initialHabit = editingHabit,
            onDismiss = { showHabitEditor = false },
            onSave = { name, desc, icon, colorHex, target, days, archived ->
                viewModel.saveHabit(
                    editingHabitId = editingHabit?.id,
                    name = name,
                    description = desc,
                    iconName = icon,
                    colorHex = colorHex,
                    targetPerDay = target,
                    frequencyDays = days,
                    archived = archived
                )
                showHabitEditor = false
                editingHabit = null
            }
        )
    }

    inspectingDay?.let { dayKey ->
        val existingNote = dashboardData.dayNotes.firstOrNull { it.date == dayKey.iso }
        DayDetailDialog(
            date = dayKey,
            habits = dashboardData.habits,
            entries = dashboardData.entries,
            existingDayNote = existingNote,
            onSaveDayNote = { note, mood ->
                viewModel.saveDayNote(dayKey.iso, note, mood)
            },
            onUpdateHabitEntry = { habitId, count, note ->
                viewModel.updateHabitEntry(habitId, dayKey.iso, count, note)
            },
            onDismiss = { inspectingDay = null }
        )
    }

    inspectingHabitId?.let { hid ->
        val habit = dashboardData.habits.firstOrNull { it.id == hid }
        if (habit != null) {
            HabitDetailDialog(
                habit = habit,
                allHabits = dashboardData.habits,
                entries = dashboardData.entries,
                dayNotes = dashboardData.dayNotes,
                selectedMonth = selectedMonth,
                selectedYear = selectedYear,
                selectedDate = selectedDate,
                onShiftMonth = viewModel::shiftMonth,
                onShiftYear = viewModel::shiftYear,
                onDayClick = { d ->
                    viewModel.selectDate(d)
                    inspectingDay = d
                },
                onEdit = {
                    editingHabit = habit
                    inspectingHabitId = null
                    showHabitEditor = true
                },
                onToggleArchive = {
                    viewModel.toggleArchiveHabit(habit)
                    inspectingHabitId = null
                },
                onDelete = {
                    viewModel.deleteHabit(habit.id)
                    inspectingHabitId = null
                },
                onDismiss = { inspectingHabitId = null }
            )
        }
    }

    pendingLocalMergeBundle?.let { bundle ->
        AlertDialog(
            onDismissRequest = { pendingLocalMergeBundle = null },
            title = { Text("Sync Local Habits to Google?") },
            text = {
                Text(
                    "Found ${bundle.habits.size} habits, ${bundle.entries.size} check-ins, and ${bundle.dayNotes.size} notes saved locally on this device. Merge them into your Google account?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.importBundle(bundle, "Synced local data to Google account")
                        scope.launch {
                            LocalHabitDataSource(
                                CadenceLocalDatabase.getInstance(context.applicationContext).habitDao()
                            ).clearAllLocalData()
                            prefsStore.setSkipLocalMergePrompt(true)
                        }
                        pendingLocalMergeBundle = null
                    }
                ) {
                    Text("Merge to Cloud")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        scope.launch { prefsStore.setSkipLocalMergePrompt(true) }
                        pendingLocalMergeBundle = null
                    }
                ) {
                    Text("Skip")
                }
            }
        )
    }
}
