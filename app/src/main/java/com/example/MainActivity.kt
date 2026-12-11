package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.localization.AppLanguage
import com.example.localization.LanguageManager
import com.example.localization.LocalEthipayStrings
import com.example.ui.components.StatusPill
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.PaymentScreen
import com.example.ui.screens.QrScreen
import com.example.ui.screens.ReceiptDialog
import com.example.ui.screens.SchedulesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmsImportDialog
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberDemo
import com.example.ui.theme.EthipayTheme
import com.example.ui.viewmodel.EthipayViewModel
import kotlinx.serialization.Serializable

@Serializable
sealed interface EthipayRoute {
    @Serializable data object Home : EthipayRoute
    @Serializable data object Pay : EthipayRoute
    @Serializable data object Schedules : EthipayRoute
    @Serializable data object History : EthipayRoute
    @Serializable data object Accounts : EthipayRoute
    @Serializable data object Qr : EthipayRoute
    @Serializable data object Settings : EthipayRoute
}

private data class TopNavItem(
    val route: EthipayRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EthipayTheme(darkTheme = true) {
                EthipayRootApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EthipayRootApp(
    viewModel: EthipayViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.appLanguage) {
        LanguageManager.getStrings(uiState.appLanguage)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    var showSmsImportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    CompositionLocalProvider(LocalEthipayStrings provides strings) {
        if (uiState.isLocked) {
            LockScreen(onUnlocked = viewModel::unlockApp)
            return@CompositionLocalProvider
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination

        val primaryNavItems = remember(strings) {
            listOf(
                TopNavItem(
                    route = EthipayRoute.Home,
                    label = strings.navHome,
                    selectedIcon = Icons.Filled.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    tag = "nav_home"
                ),
                TopNavItem(
                    route = EthipayRoute.Pay,
                    label = strings.navPay,
                    selectedIcon = Icons.Filled.Send,
                    unselectedIcon = Icons.Outlined.Send,
                    tag = "nav_pay"
                ),
                TopNavItem(
                    route = EthipayRoute.Schedules,
                    label = strings.navSchedules,
                    selectedIcon = Icons.Filled.EventRepeat,
                    unselectedIcon = Icons.Outlined.EventRepeat,
                    tag = "nav_schedules"
                ),
                TopNavItem(
                    route = EthipayRoute.History,
                    label = strings.navHistory,
                    selectedIcon = Icons.Filled.History,
                    unselectedIcon = Icons.Outlined.History,
                    tag = "nav_history"
                )
            )
        }

        val isSecondaryRoute = currentDestination?.let { dest ->
            dest.hasRoute(EthipayRoute.Accounts::class) ||
                dest.hasRoute(EthipayRoute.Qr::class) ||
                dest.hasRoute(EthipayRoute.Settings::class)
        } == true

        fun navigateTopLevel(route: EthipayRoute) {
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
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        navigationIcon = {
                            if (isSecondaryRoute) {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.testTag("top_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column {
                                    Text(
                                        text = strings.appTitle,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    if (!isSecondaryRoute) {
                                        Text(
                                            text = strings.tagline,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusPill(
                                    text = strings.demoBadge,
                                    containerColor = AmberContainer,
                                    contentColor = AmberDemo
                                )
                            }
                        },
                        actions = {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.toggleLanguage() }
                                    .testTag("header_language_toggle")
                            ) {
                                Text(
                                    text = if (uiState.appLanguage == AppLanguage.EN) "አማ" else "EN",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            if (currentDestination?.hasRoute(EthipayRoute.Settings::class) != true) {
                                IconButton(
                                    onClick = { navController.navigate(EthipayRoute.Settings) },
                                    modifier = Modifier.testTag("header_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = strings.settings,
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail && !isSecondaryRoute) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            primaryNavItems.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.tag)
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
                    if (useRail && !isSecondaryRoute) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            primaryNavItems.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = EthipayRoute.Home,
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                        ) {
                            composable<EthipayRoute.Home> {
                                DashboardScreen(
                                    uiState = uiState,
                                    onNavigateToPay = { navigateTopLevel(EthipayRoute.Pay) },
                                    onNavigateToQr = { navController.navigate(EthipayRoute.Qr) },
                                    onOpenSmsImport = { showSmsImportDialog = true },
                                    onNavigateToAccounts = { navController.navigate(EthipayRoute.Accounts) },
                                    onNavigateToSchedules = { navigateTopLevel(EthipayRoute.Schedules) },
                                    onNavigateToHistory = { navigateTopLevel(EthipayRoute.History) },
                                    onOpenReceipt = viewModel::openReceipt
                                )
                            }

                            composable<EthipayRoute.Pay> {
                                PaymentScreen(
                                    uiState = uiState,
                                    onSimulatePayment = { provider, recipient, amount, desc ->
                                        viewModel.simulatePayment(provider, recipient, amount, desc)
                                    },
                                    onConsumePrefill = viewModel::consumeQrPrefill
                                )
                            }

                            composable<EthipayRoute.Schedules> {
                                SchedulesScreen(
                                    uiState = uiState,
                                    onCreateSchedule = viewModel::createSchedule,
                                    onToggleSchedule = viewModel::toggleSchedule,
                                    onDeleteSchedule = viewModel::deleteSchedule
                                )
                            }

                            composable<EthipayRoute.History> {
                                HistoryScreen(
                                    uiState = uiState,
                                    onOpenReceipt = viewModel::openReceipt,
                                    onOpenSmsImport = { showSmsImportDialog = true }
                                )
                            }

                            composable<EthipayRoute.Accounts> {
                                AccountsScreen(
                                    uiState = uiState,
                                    onSaveAccount = viewModel::saveAccount,
                                    onDeleteAccount = viewModel::deleteAccount
                                )
                            }

                            composable<EthipayRoute.Qr> {
                                QrScreen(
                                    onPrefillPayment = { payload ->
                                        viewModel.setQrPrefill(payload)
                                        navigateTopLevel(EthipayRoute.Pay)
                                    },
                                    onFeedback = viewModel::showMessage
                                )
                            }

                            composable<EthipayRoute.Settings> {
                                SettingsScreen(
                                    uiState = uiState,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onToggleBiometric = viewModel::setBiometricLock,
                                    onRestoreStarterAccounts = viewModel::restoreStarterAccounts,
                                    onClearAllData = viewModel::clearAllLocalData,
                                    onShowMessage = viewModel::showMessage
                                )
                            }
                        }
                    }
                }
            }

            val receiptTx = uiState.activeReceipt
            if (receiptTx != null) {
                ReceiptDialog(
                    transaction = receiptTx,
                    onDismiss = {
                        viewModel.dismissReceipt()
                        navigateTopLevel(EthipayRoute.Home)
                    },
                    onCopied = viewModel::showMessage
                )
            }

            if (showSmsImportDialog) {
                SmsImportDialog(
                    onDismiss = { showSmsImportDialog = false },
                    onParseAndSave = { rawSms ->
                        viewModel.importSms(rawSms) {
                            showSmsImportDialog = false
                            navigateTopLevel(EthipayRoute.History)
                        }
                    }
                )
            }
        }
    }
}
