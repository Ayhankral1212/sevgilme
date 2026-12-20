package com.example.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.NeedItemEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.PriorityLevel
import com.example.data.model.ThemeMode
import com.example.ui.components.AddEditNeedItemDialog
import com.example.ui.components.AddEditSavingsGoalDialog
import com.example.ui.components.AddMoneyDialog
import com.example.ui.components.AdjustGoalSavingsDialog
import com.example.ui.components.EditTransactionDialog
import com.example.ui.components.ManualBalanceAdjustDialog
import com.example.ui.components.NeedSavingsDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NeedsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PrePurchaseCheckDialog
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.DengeTheme
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val NEEDS = "needs"
    const val TRANSACTIONS = "transactions"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
}

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val mainDestinations = listOf(
    NavDestination(Routes.HOME, "Ana Sayfa", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(Routes.NEEDS, "İhtiyaçlarım", Icons.Rounded.Checklist, Icons.Outlined.Checklist, "nav_needs"),
    NavDestination(Routes.TRANSACTIONS, "İşlemler", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_transactions"),
    NavDestination(Routes.REPORTS, "Raporlar", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_reports"),
    NavDestination(Routes.SETTINGS, "Ayarlar", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
)

@Composable
fun DengeApp(viewModel: DengeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingPrePurchase by viewModel.pendingPrePurchaseItem.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val isDarkTheme = when (state.preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            when (msg) {
                is UiMessage.Success -> snackbarHostState.showSnackbar(msg.text)
                is UiMessage.Error -> snackbarHostState.showSnackbar(msg.text)
            }
        }
    }

    // Global dialog state
    var showAddIncome by remember { mutableStateOf(false) }
    var showAddExpense by remember { mutableStateOf(false) }
    var showAdjustBalance by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showNeedDialog by remember { mutableStateOf(false) }
    var editingNeed by remember { mutableStateOf<NeedItemEntity?>(null) }
    var defaultNeedPriority by remember { mutableStateOf(PriorityLevel.URGENT) }
    var savingsTargetNeed by remember { mutableStateOf<NeedItemEntity?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var adjustingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    DengeTheme(darkTheme = isDarkTheme) {
        if (state.isLoading) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator()
            }
            return@DengeTheme
        }

        // First-launch onboarding gate
        val needsOnboarding = !state.preferences.onboardingCompleted && !state.snapshot.hasInitialBalance
        if (needsOnboarding) {
            OnboardingScreen(
                currencyDisplay = state.preferences.currencyDisplay,
                onSaveInitialBalance = { amount, note -> viewModel.completeOnboarding(amount, note) },
            )
            return@DengeTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

        fun navigateTab(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(snackbarData = data)
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            mainDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.safeDrawing),
                        ) {
                            Spacer(Modifier.weight(1f))
                            mainDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.weight(1f),
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                snapshot = state.snapshot,
                                currencyDisplay = state.preferences.currencyDisplay,
                                onAddIncome = { showAddIncome = true },
                                onAddExpense = { showAddExpense = true },
                                onAdjustBalance = { showAdjustBalance = true },
                                onOpenPriorityList = { priority ->
                                    viewModel.setNeedsFilterTab(priority.levelNumber)
                                    navigateTab(Routes.NEEDS)
                                },
                                onOpenGoalsTab = {
                                    viewModel.setNeedsFilterTab(5)
                                    navigateTab(Routes.NEEDS)
                                },
                                onOpenPrePurchase = { viewModel.openPrePurchaseCheck(it) },
                            )
                        }

                        composable(Routes.NEEDS) {
                            NeedsScreen(
                                needItems = state.needItems,
                                savingsGoals = state.savingsGoals,
                                selectedTab = state.needsFilterTab,
                                defaultSort = state.preferences.defaultNeedSort,
                                currencyDisplay = state.preferences.currencyDisplay,
                                onSelectTab = { viewModel.setNeedsFilterTab(it) },
                                onAddNeed = { prio ->
                                    editingNeed = null
                                    defaultNeedPriority = prio
                                    showNeedDialog = true
                                },
                                onEditNeed = { item ->
                                    editingNeed = item
                                    defaultNeedPriority = item.priority
                                    showNeedDialog = true
                                },
                                onChangePriority = { id, newPrio -> viewModel.changeNeedPriority(id, newPrio) },
                                onUpdateSavings = { item -> savingsTargetNeed = item },
                                onPurchaseClick = { item -> viewModel.openPrePurchaseCheck(item) },
                                onToggleDefer = { id, deferred -> viewModel.setNeedDeferred(id, deferred) },
                                onDeleteNeed = { item -> viewModel.deleteNeedItem(item) },
                                onAddGoal = {
                                    editingGoal = null
                                    showGoalDialog = true
                                },
                                onEditGoal = { goal ->
                                    editingGoal = goal
                                    showGoalDialog = true
                                },
                                onAdjustGoal = { goal -> adjustingGoal = goal },
                                onToggleGoalCompleted = { id, done -> viewModel.toggleGoalCompleted(id, done) },
                                onDeleteGoal = { goal -> viewModel.deleteSavingsGoal(goal) },
                            )
                        }

                        composable(Routes.TRANSACTIONS) {
                            TransactionsScreen(
                                transactions = state.transactions,
                                needItems = state.needItems,
                                currencyDisplay = state.preferences.currencyDisplay,
                                onTransactionClick = { editingTransaction = it },
                                onUndoPurchase = { viewModel.undoPurchase(it) },
                            )
                        }

                        composable(Routes.REPORTS) {
                            ReportsScreen(
                                transactions = state.transactions,
                                needItems = state.needItems,
                                currencyDisplay = state.preferences.currencyDisplay,
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                preferences = state.preferences,
                                initialBalanceKurus = state.snapshot.initialBalanceKurus,
                                currentBalanceKurus = state.snapshot.currentBalanceKurus,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetCurrencyDisplay = { viewModel.setCurrencyDisplay(it) },
                                onSetDefaultSort = { viewModel.setDefaultNeedSort(it) },
                                onSetRemindersEnabled = { viewModel.setRemindersEnabled(context, it) },
                                onSetDailyControlReminder = { viewModel.setDailyControlReminder(it) },
                                onSetExpenseLogReminder = { viewModel.setExpenseLogReminder(it) },
                                onSetUrgentNeedReminder = { viewModel.setUrgentNeedReminder(it) },
                                onSetSavingsGoalReminder = { viewModel.setSavingsGoalReminder(it) },
                                onSetReminderTime = { h, m -> viewModel.setReminderTime(context, h, m) },
                                onAdjustBalance = { showAdjustBalance = true },
                                onExportJson = { viewModel.createBackupJson() },
                                onExportCsv = { viewModel.createTransactionsCsv() },
                                onImportJson = { viewModel.restoreBackupJson(it) },
                                onClearAllData = { viewModel.clearAllData() },
                                onNotifyMessage = { text, _ ->
                                    scope.launch { snackbarHostState.showSnackbar(text) }
                                },
                            )
                        }
                    }
                }
            }
        }

        // ---- Global Dialogs ----

        if (showAddIncome) {
            AddMoneyDialog(
                isIncome = true,
                currentBalanceKurus = state.snapshot.currentBalanceKurus,
                currencyDisplay = state.preferences.currencyDisplay,
                onDismiss = { showAddIncome = false },
                onSave = { amount, cat, title, dateKey, note ->
                    showAddIncome = false
                    viewModel.addIncome(amount, cat, title, dateKey, note)
                },
            )
        }

        if (showAddExpense) {
            AddMoneyDialog(
                isIncome = false,
                currentBalanceKurus = state.snapshot.currentBalanceKurus,
                currencyDisplay = state.preferences.currencyDisplay,
                onDismiss = { showAddExpense = false },
                onSave = { amount, cat, title, dateKey, note ->
                    showAddExpense = false
                    viewModel.addExpense(amount, cat, title, dateKey, note)
                },
            )
        }

        if (showAdjustBalance) {
            ManualBalanceAdjustDialog(
                currentBalanceKurus = state.snapshot.currentBalanceKurus,
                currencyDisplay = state.preferences.currencyDisplay,
                onDismiss = { showAdjustBalance = false },
                onSave = { newBal, note, dateKey ->
                    showAdjustBalance = false
                    viewModel.adjustBalanceManually(newBal, note, dateKey)
                },
            )
        }

        editingTransaction?.let { tx ->
            EditTransactionDialog(
                transaction = tx,
                onDismiss = { editingTransaction = null },
                onSave = { updated ->
                    editingTransaction = null
                    viewModel.updateTransaction(updated)
                },
                onDelete = { toDelete ->
                    editingTransaction = null
                    viewModel.deleteTransaction(toDelete)
                },
            )
        }

        if (showNeedDialog) {
            AddEditNeedItemDialog(
                initialItem = editingNeed,
                defaultPriority = defaultNeedPriority,
                onDismiss = { showNeedDialog = false },
                onSave = { item ->
                    showNeedDialog = false
                    viewModel.saveNeedItem(item)
                },
            )
        }

        savingsTargetNeed?.let { item ->
            NeedSavingsDialog(
                item = item,
                currencyDisplay = state.preferences.currencyDisplay,
                onDismiss = { savingsTargetNeed = null },
                onSave = { newAllocated ->
                    savingsTargetNeed = null
                    viewModel.updateNeedSavings(item.id, newAllocated)
                },
            )
        }

        pendingPrePurchase?.let { item ->
            val analysis = viewModel.evaluatePrePurchase(item)
            PrePurchaseCheckDialog(
                analysis = analysis,
                currencyDisplay = state.preferences.currencyDisplay,
                onCancel = { viewModel.closePrePurchaseCheck() },
                onBuyLater = {
                    viewModel.setNeedDeferred(item.id, true)
                    viewModel.closePrePurchaseCheck()
                },
                onConfirmPurchase = { actualPrice, dateKey, note ->
                    viewModel.purchaseNeedItem(item.id, actualPrice, dateKey, note)
                },
            )
        }

        if (showGoalDialog) {
            AddEditSavingsGoalDialog(
                initialGoal = editingGoal,
                onDismiss = { showGoalDialog = false },
                onSave = { goal ->
                    showGoalDialog = false
                    viewModel.saveSavingsGoal(goal)
                },
            )
        }

        adjustingGoal?.let { goal ->
            val history by viewModel.observeSavingsHistory(goal.id)
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val liveGoal = state.savingsGoals.firstOrNull { it.id == goal.id } ?: goal
            AdjustGoalSavingsDialog(
                goal = liveGoal,
                history = history,
                currencyDisplay = state.preferences.currencyDisplay,
                onDismiss = { adjustingGoal = null },
                onApply = { delta, note, recordTransfer ->
                    viewModel.adjustGoalSavings(liveGoal.id, delta, note, recordTransfer)
                },
            )
        }
    }
}
