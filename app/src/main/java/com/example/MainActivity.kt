package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.isFirebaseReady
import com.example.auth.performSignOut
import com.example.auth.safeCreateCredentialManager
import com.example.auth.safeFirebaseAuth
import com.example.data.firebase.DoinondinRepository
import com.example.data.local.AppPreferences
import com.example.data.model.DarkModePref
import com.example.data.model.PrayerLog
import com.example.data.model.SystemConfig
import com.example.data.model.todayDateKey
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.ParentChecklistScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.PrayerScreen
import com.example.ui.screens.SettingsAdminScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.DoinondinTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("ড্যাশবোর্ড", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    TASKS("কাজ", Icons.Rounded.CheckBox, Icons.Outlined.CheckBox, "nav_tasks"),
    FINANCE("হিসাব", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
    PRAYER("নামাজ", Icons.Rounded.NightsStay, Icons.Outlined.NightsStay, "nav_prayer"),
    PARENT("অভিভাবক", Icons.Rounded.FamilyRestroom, Icons.Outlined.FamilyRestroom, "nav_parent")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context.applicationContext) }
    val localDarkMode by preferences.darkModeFlow.collectAsStateWithLifecycle(initialValue = DarkModePref.SYSTEM)
    val systemDark = isSystemInDarkTheme()
    val useDark = when (localDarkMode) {
        DarkModePref.SYSTEM -> systemDark
        DarkModePref.LIGHT -> false
        DarkModePref.DARK -> true
    }

    val firebaseReady = remember(context) { isFirebaseReady(context) }
    val firebaseAuth = remember(context, firebaseReady) {
        if (firebaseReady) safeFirebaseAuth(context) else null
    }
    var currentUser by remember(firebaseAuth) {
        mutableStateOf<FirebaseUser?>(runCatching { firebaseAuth?.currentUser }.getOrNull())
    }
    DisposableEffect(firebaseAuth) {
        if (firebaseAuth != null) {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = runCatching { auth.currentUser }.getOrNull()
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        } else {
            onDispose {}
        }
    }

    DoinondinTheme(darkTheme = useDark) {
        val user = currentUser
        if (!firebaseReady || user == null) {
            AuthScreen(
                firebaseConfigMissing = !firebaseReady,
                onAuthSuccess = { signedInUser ->
                    currentUser = signedInUser ?: runCatching { safeFirebaseAuth(context)?.currentUser }.getOrNull()
                }
            )
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedAppShell(
                    userId = uid,
                    userEmail = user.email ?: "",
                    userDisplayName = user.displayName ?: "ব্যবহারকারী",
                    isEmailVerified = user.isEmailVerified,
                    preferences = preferences,
                    localDarkMode = localDarkMode,
                    isDarkThemeActive = useDark
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppShell(
    userId: String,
    userEmail: String,
    userDisplayName: String,
    isEmailVerified: Boolean,
    preferences: AppPreferences,
    localDarkMode: DarkModePref,
    isDarkThemeActive: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { safeCreateCredentialManager(context) }

    val firestoreDb = remember(context, userId) {
        runCatching {
            val databaseId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(databaseId)
        }.onFailure { e ->
            android.util.Log.e("MainActivity", "Failed to initialize Firestore", e)
        }.getOrNull()
    }
    if (firestoreDb == null) {
        AuthScreen(
            firebaseConfigMissing = true,
            onAuthSuccess = { _ -> }
        )
        return
    }

    val vm: MainViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                MainViewModel(
                    repository = DoinondinRepository(firestoreDb),
                    preferences = AppPreferences(app),
                    currentUserId = userId,
                    currentUserEmail = userEmail,
                    currentUserDisplayName = userDisplayName,
                    isEmailVerified = isEmailVerified
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val tasksState by vm.tasksState.collectAsStateWithLifecycle()
    val txState by vm.transactionsState.collectAsStateWithLifecycle()
    val prayerState by vm.prayerLogsState.collectAsStateWithLifecycle()
    val parentState by vm.parentChecksState.collectAsStateWithLifecycle()
    val sysConfigState by vm.systemConfigState.collectAsStateWithLifecycle()
    val financeSummary by vm.financeSummary.collectAsStateWithLifecycle()
    val pinUnlocked by vm.isPinUnlockedThisSession.collectAsStateWithLifecycle()
    val manualLock by vm.manualPinLockRequested.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val transactions = (txState as? UiState.Success)?.data.orEmpty()
    val prayerLogs = (prayerState as? UiState.Success)?.data.orEmpty()
    val parentChecks = (parentState as? UiState.Success)?.data.orEmpty()
    val sysConfig = (sysConfigState as? UiState.Success)?.data ?: SystemConfig()

    val todayPrayerLog: PrayerLog = remember(prayerLogs, profile?.prayerLocationName, profile?.autoPrayerEnabled) {
        prayerLogs.firstOrNull { it.dateKey == todayDateKey() } ?: vm.getTodayPrayerLog()
    }

    // Automatically mark ended waqts once loaded when auto-tracking is enabled
    LaunchedEffect(todayPrayerLog.dateKey, todayPrayerLog.autoTrackEnabled) {
        if (profile != null && todayPrayerLog.autoTrackEnabled) {
            vm.syncAutoEndOfWaqtIfNeeded(todayPrayerLog)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val signOutAction = {
        performSignOut(credentialManager = credentialManager, scope = scope, context = context)
    }

    // Security PIN Gate
    val requiresPinLock = profile?.pinEnabled == true && (!pinUnlocked || manualLock)
    if (requiresPinLock) {
        PinLockScreen(
            onVerifyPin = { vm.verifyAndUnlockPin(it) },
            onSignOutClick = signOutAction
        )
        return
    }

    var activeTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var showSettings by remember { mutableStateOf(false) }
    var openAddTask by remember { mutableStateOf(false) }
    var openAddTx by remember { mutableStateOf(false) }

    if (showSettings) {
        SettingsAdminScreen(
            userEmail = userEmail,
            profile = profile,
            darkModePref = localDarkMode,
            isSuperAdmin = vm.isSuperAdmin,
            systemConfig = sysConfig,
            onBack = { showSettings = false },
            onChangeDarkMode = { vm.updateDarkMode(it) },
            onSaveProfile = { name, budget, cash, savings ->
                vm.updateBudgetAndBalances(name, budget, cash, savings)
            },
            onSetPin = { vm.setOrUpdatePin(it) },
            onDisablePin = { vm.disablePin() },
            onLockNow = { showSettings = false; vm.lockAppNow() },
            onSaveSystemConfig = { vm.saveSystemConfig(it) },
            onSignOut = signOutAction
        )
        return
    }

    // Custom tab state back handling to return cleanly to Dashboard
    BackHandler(enabled = activeTab != AppTab.DASHBOARD) {
        activeTab = AppTab.DASHBOARD
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val scaffoldContent: @Composable () -> Unit = {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            if (activeTab == AppTab.DASHBOARD) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_nittodin_logo),
                                        contentDescription = "নিত্যদিন লোগো",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                    )
                                    Text(
                                        text = "নিত্যদিন",
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                }
                            } else {
                                Text(
                                    text = activeTab.labelBn,
                                    style = MaterialTheme.typography.headlineMedium
                                )
                            }
                        },
                        actions = {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "ক্লাউড সিংক সক্রিয়",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 4.dp).size(20.dp)
                            )
                            if (profile?.pinEnabled == true) {
                                IconButton(
                                    onClick = { vm.lockAppNow() },
                                    modifier = Modifier.testTag("top_lock_button")
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "অ্যাপ লক করুন")
                                }
                            }
                            IconButton(
                                onClick = {
                                    val next = if (isDarkThemeActive) DarkModePref.LIGHT else DarkModePref.DARK
                                    vm.updateDarkMode(next)
                                },
                                modifier = Modifier.testTag("top_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isDarkThemeActive) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = "থিম পরিবর্তন করুন"
                                )
                            }
                            IconButton(
                                onClick = { showSettings = true },
                                modifier = Modifier.testTag("top_settings_button")
                            ) {
                                Icon(
                                    imageVector = if (vm.isSuperAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Settings,
                                    contentDescription = "সেটিংস ও এডমিন প্যানেল",
                                    tint = if (vm.isSuperAdmin) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.labelBn
                                            )
                                        },
                                        label = { Text(tab.labelBn, maxLines = 1) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) +
                                slideInVertically(animationSpec = tween(240)) { it / 28 })
                                .togetherWith(fadeOut(animationSpec = tween(160)))
                        },
                        label = "tab_transition"
                    ) { tab ->
                        when (tab) {
                            AppTab.DASHBOARD -> DashboardScreen(
                                displayName = profile?.displayName ?: userDisplayName,
                                systemConfig = sysConfig,
                                summary = financeSummary,
                                tasks = tasks,
                                prayerLog = todayPrayerLog,
                                parentChecks = parentChecks,
                                onNavigateToTasks = { activeTab = AppTab.TASKS },
                                onNavigateToFinance = { activeTab = AppTab.FINANCE },
                                onNavigateToPrayer = { activeTab = AppTab.PRAYER },
                                onNavigateToParent = { activeTab = AppTab.PARENT },
                                onQuickAddTransaction = {
                                    openAddTx = true
                                    activeTab = AppTab.FINANCE
                                },
                                onQuickAddTask = {
                                    openAddTask = true
                                    activeTab = AppTab.TASKS
                                },
                                onToggleTask = { t, done -> vm.toggleTask(t, done) },
                                onOpenSettings = { showSettings = true }
                            )
                            AppTab.TASKS -> TasksScreen(
                                tasks = tasks,
                                autoOpenAddSheet = openAddTask,
                                onAutoOpenConsumed = { openAddTask = false },
                                onSaveTask = { vm.saveTask(it) },
                                onToggleTask = { t, done -> vm.toggleTask(t, done) },
                                onDeleteTask = { vm.deleteTask(it) },
                                onLogTaskAsExpense = { vm.logTaskAsExpense(it) }
                            )
                            AppTab.FINANCE -> FinanceScreen(
                                profile = profile,
                                summary = financeSummary,
                                transactions = transactions,
                                autoOpenAddSheet = openAddTx,
                                onAutoOpenConsumed = { openAddTx = false },
                                onSaveTransaction = { vm.saveTransaction(it) },
                                onToggleSettled = { vm.toggleSettled(it) },
                                onDeleteTransaction = { vm.deleteTransaction(it) },
                                onUpdateBudget = { name, budget, cash, savings ->
                                    vm.updateBudgetAndBalances(name, budget, cash, savings)
                                }
                            )
                            AppTab.PRAYER -> PrayerScreen(
                                cityName = profile?.prayerLocationName ?: "ঢাকা",
                                todayLog = todayPrayerLog,
                                recentLogs = prayerLogs,
                                onSaveLog = { log, city -> vm.savePrayerLog(log, city) },
                                onToggleDone = { waqt, done -> vm.togglePrayerDone(todayPrayerLog, waqt, done) }
                            )
                            AppTab.PARENT -> ParentChecklistScreen(
                                items = parentChecks,
                                onSaveItem = { vm.saveParentCheck(it) },
                                onToggleItem = { item, done -> vm.toggleParentCheck(item, done) },
                                onDeleteItem = { vm.deleteParentCheck(it) },
                                onSeedStarter = { child -> vm.seedStarterParentChecklist(child) }
                            )
                        }
                    }
                }
            }
        }

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail {
                    AppTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { activeTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.labelBn
                                )
                            },
                            label = { Text(tab.labelBn) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    scaffoldContent()
                }
            }
        } else {
            scaffoldContent()
        }
    }
}
