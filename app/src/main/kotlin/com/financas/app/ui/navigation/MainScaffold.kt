package com.financas.app.ui.navigation

import androidx.compose.ui.draw.clipToBounds
import com.financas.app.ui.motion.overlayExit
import com.financas.app.ui.motion.overlayEnter
import com.financas.app.ui.motion.tabPassage
import androidx.compose.runtime.key
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.withTransaction
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.PendingTransactionEntity
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.di.AppContainer
import com.financas.app.domain.model.AppDesign
import com.financas.app.domain.usecase.PendingRetention
import com.financas.app.ui.components.FinflowProfileAvatar
import com.financas.app.ui.components.FinflowTopBar
import com.financas.app.ui.components.MonthSelector
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.EnStrings
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalAppStrings
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.i18n.PtStrings
import com.financas.app.ui.screens.account.AccountScreen
import com.financas.app.ui.screens.account.AccountViewModel
import com.financas.app.ui.screens.addsheet.AddTransactionBottomSheet
import com.financas.app.ui.screens.addsheet.AddTransactionViewModel
import com.financas.app.ui.screens.analytics.AnalyticsLens
import com.financas.app.ui.screens.analytics.AnalyticsScreen
import com.financas.app.ui.screens.analytics.AnalyticsViewModel
import com.financas.app.ui.screens.budgets.BudgetsGoalsScreen
import com.financas.app.ui.screens.budgets.BudgetsViewModel
import com.financas.app.ui.screens.budgets.WealthTab
import com.financas.app.ui.screens.home.HomeScreen
import com.financas.app.ui.screens.home.HomeViewModel
import com.financas.app.ui.screens.transactions.TransactionsScreen
import com.financas.app.ui.screens.transactions.TransactionsViewModel
import com.financas.app.ui.screens.trips.TripsView
import com.financas.app.ui.screens.trips.TripsViewModel
import com.financas.app.ui.theme.BlockInk
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTheme
import com.financas.app.ui.theme.LocalAppDesign
import java.time.YearMonth
import kotlinx.coroutines.launch

enum class NavTab(val icon: ImageVector, val visualOrder: Int) {
    HOME(Icons.Outlined.GridView, 0),
    TRANSACTIONS(Icons.AutoMirrored.Outlined.ReceiptLong, 1),
    ANALYTICS(Icons.Outlined.PieChart, 2),
    BUDGETS(Icons.Outlined.AccountBalanceWallet, 3),
    ACCOUNT(Icons.Outlined.Settings, 4)
}

private val pagerTabs = listOf(NavTab.HOME, NavTab.TRANSACTIONS, NavTab.ANALYTICS, NavTab.BUDGETS)

private fun shiftYearMonth(ym: Int, months: Long): Int {
    val shifted = YearMonth.of(ym / 100, ym % 100).plusMonths(months)
    return shifted.year * 100 + shifted.monthValue
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    container: AppContainer,
    modifier: Modifier = Modifier
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var pendingIdToClearOnSave by remember { mutableStateOf<Long?>(null) }

    val pagerState = rememberPagerState(pageCount = { pagerTabs.size })
    val coroutineScope = rememberCoroutineScope()
    val selectedTab = pagerTabs[pagerState.currentPage]
    var showAccount by remember { mutableStateOf(false) }

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.provideFactory(
            transactionDao = container.transactionDao,
            categoryDao = container.categoryDao,
            budgetDao = container.budgetDao,
            goalDao = container.goalDao,
            monthlyAnalyticsCalculator = container.monthlyAnalyticsCalculator,
            pendingTransactionDao = container.pendingTransactionDao,
            investmentAssetDao = container.investmentAssetDao,
            investmentPortfolioCalculator = container.investmentPortfolioCalculator,
            userProfileStore = container.userProfileStore,
            tripDao = container.tripDao
        )
    )

    val transactionsViewModel: TransactionsViewModel = viewModel(
        factory = TransactionsViewModel.provideFactory(
            transactionDao = container.transactionDao,
            categoryDao = container.categoryDao,
            investmentAssetDao = container.investmentAssetDao,
            tripDao = container.tripDao
        )
    )

    val addTransactionViewModel: AddTransactionViewModel = viewModel(
        factory = AddTransactionViewModel.provideFactory(
            transactionDao = container.transactionDao,
            categoryDao = container.categoryDao,
            smartPrefillEngine = container.smartPrefillEngine,
            contextTagsStore = container.contextTagsStore,
            investmentAssetDao = container.investmentAssetDao,
            tripDao = container.tripDao
        )
    )

    val analyticsViewModel: AnalyticsViewModel = viewModel(
        factory = AnalyticsViewModel.provideFactory(
            transactionDao = container.transactionDao,
            categoryDao = container.categoryDao,
            budgetDao = container.budgetDao,
            goalDao = container.goalDao,
            monthlyAnalyticsCalculator = container.monthlyAnalyticsCalculator,
            userProfileStore = container.userProfileStore
        )
    )

    val tripsViewModel: com.financas.app.ui.screens.trips.TripsViewModel = viewModel(
        factory = com.financas.app.ui.screens.trips.TripsViewModel.provideFactory(
            tripDao = container.tripDao,
            transactionDao = container.transactionDao,
            categoryDao = container.categoryDao,
            userProfileStore = container.userProfileStore
        )
    )

    val budgetsViewModel: BudgetsViewModel = viewModel(
        factory = BudgetsViewModel.provideFactory(
            budgetDao = container.budgetDao,
            goalDao = container.goalDao,
            categoryDao = container.categoryDao,
            transactionDao = container.transactionDao,
            investmentAssetDao = container.investmentAssetDao,
            investmentPortfolioCalculator = container.investmentPortfolioCalculator,
            portfolioMarketSyncUseCase = container.portfolioMarketSyncUseCase,
            isAutoMarketSyncEnabled = { container.userProfileStore.isMarketQuotesAutoSyncEnabled() }
        )
    )

    val accountViewModel: AccountViewModel = viewModel(
        factory = AccountViewModel.provideFactory(
            categoryDao = container.categoryDao,
            transactionDao = container.transactionDao,
            budgetDao = container.budgetDao,
            goalDao = container.goalDao,
            biometricLockGate = container.biometricLockGate,
            backupSerializer = container.backupSerializer,
            contextTagsStore = container.contextTagsStore,
            pendingTransactionDao = container.pendingTransactionDao,
            investmentAssetDao = container.investmentAssetDao,
            userProfileStore = container.userProfileStore,
            appUpdateManager = container.appUpdateManager,
            settingsBackupManager = container.settingsBackupManager,
            autoBackupManager = container.autoBackupManager,
            tripDao = container.tripDao,
            runInTransaction = { block -> container.database.withTransaction { block() } }
        )
    )

    LaunchedEffect(Unit) {
        runCatching {
            container.pendingTransactionDao.deleteReceivedBefore(
                com.financas.app.domain.usecase.PendingRetention.cutoffMillis(System.currentTimeMillis())
            )
        }
    }

    LaunchedEffect(Unit) {
        if (!container.userProfileStore.isAutoUpdateCheckEnabled()) return@LaunchedEffect
        container.appUpdateManager.checkForUpdates(
            currentVersion = com.financas.app.BuildConfig.VERSION_NAME,
            notifyIfAvailable = true
        )
    }

    val userProfileStore = container.userProfileStore
    val profilePhotoUri by userProfileStore.profilePhotoFlow.collectAsState()
    val userName by userProfileStore.userNameFlow.collectAsState()
    val appLanguageCode by userProfileStore.appLanguageFlow.collectAsState()
    val isPrivacyMode by userProfileStore.privacyModeFlow.collectAsState()
    val scaffoldContext = androidx.compose.ui.platform.LocalContext.current
    val appLanguage = AppLanguage.fromCode(appLanguageCode)
    val appStrings = if (appLanguage == AppLanguage.PT) PtStrings else EnStrings

    val startNewEntry = {
        addTransactionViewModel.startNewEntry()
        editingTransaction = null
        pendingIdToClearOnSave = null
        showAddSheet = true
    }

    val startEdit: (TransactionEntity) -> Unit = { tx ->
        addTransactionViewModel.startEdit(tx)
        editingTransaction = tx
        pendingIdToClearOnSave = null
        showAddSheet = true
    }

    val startPendingEdit: (PendingTransactionEntity) -> Unit = { pending ->
        addTransactionViewModel.startFromPending(pending)
        editingTransaction = null
        pendingIdToClearOnSave = pending.id
        showAddSheet = true
    }

    val propagateMonth: (Int) -> Unit = { ym ->
        homeViewModel.setYearMonth(ym)
        transactionsViewModel.setYearMonth(ym)
        analyticsViewModel.setYearMonth(ym)
        budgetsViewModel.setYearMonth(ym)
    }

    CompositionLocalProvider(
        LocalAppStrings provides appStrings,
        LocalAppLanguage provides appLanguage,
        LocalPrivacyMode provides isPrivacyMode
    ) {
        key(appLanguage) {
            BackHandler(enabled = showAccount) {
                showAccount = false
            }

            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = FinflowBackground,
                bottomBar = {
                    FinflowBottomNavBar(
                        selectedTab = if (showAccount) NavTab.ACCOUNT else selectedTab,
                        onSelectTab = { tab ->
                            showAccount = false
                            coroutineScope.launch { pagerState.animateScrollToPage(tab.visualOrder) }
                        },
                        onAddClick = startNewEntry
                    )
                }
            ) { paddingValues ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    FinflowFixedHeader(
                        selectedTab = if (showAccount) NavTab.ACCOUNT else selectedTab,
                        homeViewModel = homeViewModel,
                        transactionsViewModel = transactionsViewModel,
                        analyticsViewModel = analyticsViewModel,
                        budgetsViewModel = budgetsViewModel,
                        onMonthChanged = propagateMonth,
                        isPrivacyMode = isPrivacyMode,
                        onTogglePrivacy = {
                            com.financas.app.ui.screens.account.requestPrivacyModeChange(scaffoldContext, !isPrivacyMode) {
                                container.userProfileStore.setPrivacyModeEnabled(it)
                            }
                        },
                        onOpenAccount = { showAccount = true },
                        onCloseAccount = { showAccount = false },
                        photoUri = profilePhotoUri,
                        userName = userName
                    )

                    Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            Box(Modifier.fillMaxSize().tabPassage { page - pagerState.currentPage - pagerState.currentPageOffsetFraction }) {
                                when (pagerTabs[page]) {
                                    NavTab.HOME -> {
                                        HomeScreen(
                                            viewModel = homeViewModel,
                                            onNavigateToTransactions = { ym ->
                                                transactionsViewModel.setYearMonth(ym)
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(NavTab.TRANSACTIONS.visualOrder)
                                                }
                                            },
                                            onNavigateToInvestments = {
                                                budgetsViewModel.selectTab(WealthTab.INVESTMENTS)
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(NavTab.BUDGETS.visualOrder)
                                                }
                                            },
                                            onOpenCategory = { categoryId ->
                                                if (categoryId == null) {
                                                    analyticsViewModel.setActiveLens(AnalyticsLens.MES)
                                                } else if (transactionsViewModel.uiState.value.categoryFilter != categoryId) {
                                                    transactionsViewModel.onCategoryFilterChanged(categoryId)
                                                }
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(
                                                        if (categoryId == null) NavTab.ANALYTICS.visualOrder else NavTab.TRANSACTIONS.visualOrder
                                                    )
                                                }
                                            },
                                            onEdit = startEdit,
                                            onEditPending = startPendingEdit
                                        )
                                    }
                                    NavTab.TRANSACTIONS -> {
                                        TransactionsScreen(
                                            viewModel = transactionsViewModel,
                                            onEdit = startEdit
                                        )
                                    }
                                    NavTab.ANALYTICS -> {
                                        AnalyticsScreen(
                                            viewModel = analyticsViewModel,
                                            onGlobalMonthChanged = propagateMonth,
                                            tripsContent = { com.financas.app.ui.screens.trips.TripsView(tripsViewModel) { tripId ->
                                                startNewEntry()
                                                addTransactionViewModel.onTripSelected(tripId)
                                            } }
                                        )
                                    }
                                    NavTab.BUDGETS -> {
                                        BudgetsGoalsScreen(
                                            viewModel = budgetsViewModel
                                        )
                                    }
                                    NavTab.ACCOUNT -> Unit
                                }
                            }
                        }

                        val design = LocalAppDesign.current
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showAccount,
                            enter = overlayEnter(design),
                            exit = overlayExit(design)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(FinflowBackground)
                            ) {
                                AccountScreen(
                                    viewModel = accountViewModel
                                )
                            }
                        }
                    }
                }
            }

            if (showAddSheet) {
                AddTransactionBottomSheet(
                    viewModel = addTransactionViewModel,
                    onDismissRequest = {
                        showAddSheet = false
                        editingTransaction = null
                        pendingIdToClearOnSave = null
                    },
                    onSaveSuccess = {
                        showAddSheet = false
                        editingTransaction = null
                        pendingIdToClearOnSave?.let { id ->
                            homeViewModel.discardPending(id)
                            pendingIdToClearOnSave = null
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FinflowFixedHeader(
    selectedTab: NavTab,
    homeViewModel: HomeViewModel,
    transactionsViewModel: TransactionsViewModel,
    analyticsViewModel: AnalyticsViewModel,
    budgetsViewModel: BudgetsViewModel,
    onMonthChanged: (Int) -> Unit,
    isPrivacyMode: Boolean,
    onTogglePrivacy: () -> Unit,
    onOpenAccount: () -> Unit,
    onCloseAccount: () -> Unit,
    photoUri: String?,
    userName: String?
) {
    val homeUiState by homeViewModel.uiState.collectAsState()
    val analyticsUiState by analyticsViewModel.uiState.collectAsState()
    val budgetsUiState by budgetsViewModel.uiState.collectAsState()
    val strings = LocalAppStrings.current
    val onAccount = selectedTab == NavTab.ACCOUNT
    val showsYear = selectedTab == NavTab.ANALYTICS && analyticsUiState.activeLens == AnalyticsLens.ANO
    val fixedTitle = when {
        onAccount -> strings.navAccount
        selectedTab == NavTab.ANALYTICS && analyticsUiState.activeLens == AnalyticsLens.VIAGENS -> strings.navAnalytics
        selectedTab == NavTab.BUDGETS && budgetsUiState.selectedTab == WealthTab.INVESTMENTS -> strings.navWealth
        else -> null
    }

    FinflowTopBar(
        title = fixedTitle,
        onBack = if (onAccount) onCloseAccount else null,
        leading = {
            if (showsYear) {
                val year = analyticsUiState.annualAnalysis.selectedYear
                IconButton(onClick = { analyticsViewModel.selectAnnualPreviousYear() }) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = tr("Ano anterior", "Previous year"), tint = FinflowTextPrimary)
                }
                Text(year.toString(), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                IconButton(onClick = { analyticsViewModel.selectAnnualNextYear() }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = tr("Ano seguinte", "Next year"), tint = FinflowTextPrimary)
                }
            } else {
                MonthSelector(
                    monthTitle = homeUiState.monthTitle,
                    selectedYearMonth = homeUiState.selectedYearMonth,
                    onPreviousMonth = { onMonthChanged(shiftYearMonth(homeUiState.selectedYearMonth, -1L)) },
                    onNextMonth = { onMonthChanged(shiftYearMonth(homeUiState.selectedYearMonth, 1L)) },
                    onSelectYearMonth = { onMonthChanged(it) }
                )
            }
        }
    ) {
        IconButton(onClick = onTogglePrivacy) {
            Icon(
                imageVector = if (isPrivacyMode) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = if (isPrivacyMode) tr("Mostrar valores", "Show amounts") else tr("Ocultar valores", "Hide amounts"),
                tint = FinflowTextPrimary
            )
        }
        if (!onAccount) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(FinflowShapes.Control)
                    .clickable(onClickLabel = strings.navAccount, onClick = onOpenAccount),
                contentAlignment = Alignment.Center
            ) {
                FinflowProfileAvatar(
                    photoUri = photoUri,
                    userName = userName ?: "",
                    onClick = onOpenAccount,
                    size = 34.dp
                )
            }
        }
    }
}

@Composable
fun FinflowBottomNavBar(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    onAddClick: () -> Unit
) {
    when (LocalAppDesign.current) {
        AppDesign.BLOCKS -> BlocksNavBar(selectedTab, onSelectTab, onAddClick)
        AppDesign.CLASSIC -> ClassicNavBar(selectedTab, onSelectTab, onAddClick)
        AppDesign.STATEMENT -> StatementNavBar(selectedTab, onSelectTab, onAddClick)
        AppDesign.LEVEL -> LevelNavBar(selectedTab, onSelectTab, onAddClick)
    }
}

@Composable
private fun BlocksNavBar(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    onAddClick: () -> Unit
) {
    val barColor = if (FinflowTheme.colors.isDark) FinflowTheme.colors.surfaceContainerLow else BlockInk
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(FinflowBackground)
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .clip(FinflowShapes.Nav)
                .background(barColor)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            navEntries().forEach { entry -> FinflowNavItem(entry.label, entry.icon, selectedTab == entry.tab) { onSelectTab(entry.tab) } }
        }
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(FinflowShapes.Nav)
                .background(BlockPalette.Tomato.container)
                .clickable(role = Role.Button, onClick = onAddClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = tr("Novo movimento", "New transaction"),
                tint = BlockPalette.Tomato.content,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun RowScope.FinflowNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val weight by animateFloatAsState(if (isSelected) 2.7f else 1f, tween(220), label = "navWeight")
    val container by animateColorAsState(if (isSelected) Color(0xFFFFFFFF) else Color.Transparent, tween(180), label = "navContainer")
    val content = if (isSelected) BlockInk else Color(0xFFFFFFFF)
    Row(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .clip(FinflowShapes.Control)
            .background(container)
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = if (isSelected) null else label, tint = content, modifier = Modifier.size(23.dp))
        if (isSelected) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = content, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
        }
    }
}
