package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.Consultation
import com.example.model.ConsultationStatus
import com.example.model.RequestStatus
import com.example.model.SavingsBalance
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.SubscriptionTier
import com.example.ui.auth.signOutUser
import com.example.ui.components.ConsultantChatFab
import com.example.ui.components.ConsultantQuickConnectSheet
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.ConsultantPortalScreen
import com.example.ui.screens.ConsultationChatScreen
import com.example.ui.screens.ConsultationsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PlanningScreen
import com.example.ui.screens.QuickRecordMode
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.viewmodel.FundFlowViewModel
import com.example.ui.viewmodel.UiState
import java.math.BigDecimal
import java.util.Date

object Routes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val PLAN = "plan"
    const val ACCOUNT = "account"
    const val SUBSCRIPTIONS = "subscriptions"
    const val CONSULTATIONS = "consultations"
    const val CONSULTANT_PORTAL = "consultant_portal"
    const val ADMIN_CONSOLE = "admin_console"
    const val CHAT = "chat"
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopLevelItems = listOf(
    BottomNavItem(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavItem(Routes.TRANSACTIONS, "Records", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    BottomNavItem(Routes.PLAN, "Plan", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph),
    BottomNavItem(Routes.ACCOUNT, "Account", Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle)
)

@Composable
fun FundFlowApp(
    currentUserUid: String,
    viewModel: FundFlowViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showChrome = currentRoute in TopLevelItems.map { it.route }

    val userState by viewModel.userState.collectAsStateWithLifecycle()
    val savingsBalanceState by viewModel.savingsBalanceState.collectAsStateWithLifecycle()
    val expenseRecordsState by viewModel.expenseRecordsState.collectAsStateWithLifecycle()
    val budgetsState by viewModel.budgetsState.collectAsStateWithLifecycle()
    val goalsState by viewModel.goalsState.collectAsStateWithLifecycle()
    val forecastsState by viewModel.forecastsState.collectAsStateWithLifecycle()
    val subscriptionState by viewModel.subscriptionState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
    val stats by viewModel.statsState.collectAsStateWithLifecycle()
    val forecastState by viewModel.forecastState.collectAsStateWithLifecycle()
    val myStudentRequestsState by viewModel.myStudentRequestsState.collectAsStateWithLifecycle()
    val myConsultantAppState by viewModel.myConsultantAppState.collectAsStateWithLifecycle()
    val myConsultationsState by viewModel.myConsultationsState.collectAsStateWithLifecycle()
    val openQueueState by viewModel.consultantOpenQueue.collectAsStateWithLifecycle()
    val assignedQueueState by viewModel.consultantAssignedQueue.collectAsStateWithLifecycle()
    val officerStudentQueueState by viewModel.officerStudentQueue.collectAsStateWithLifecycle()
    val officerConsultantQueueState by viewModel.officerConsultantQueue.collectAsStateWithLifecycle()
    val approvedConsultantsState by viewModel.approvedConsultantsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val isOfficer by viewModel.isOfficer.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val user = (userState as? UiState.Success)?.data
    val savingsBalance = (savingsBalanceState as? UiState.Success)?.data
        ?: SavingsBalance("", currentUserUid, BigDecimal.ZERO)
    val expenseRecords = (expenseRecordsState as? UiState.Success)?.data.orEmpty()
    val budgets = (budgetsState as? UiState.Success)?.data.orEmpty()
    val goals = (goalsState as? UiState.Success)?.data.orEmpty()
    val forecasts = (forecastsState as? UiState.Success)?.data.orEmpty()
    val subscription = (subscriptionState as? UiState.Success)?.data
        ?: Subscription("", currentUserUid, SubscriptionTier.FREE, SubscriptionStatus.ACTIVE, Date(), null)
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val myStudentRequests = (myStudentRequestsState as? UiState.Success)?.data.orEmpty()
    val myConsultantApp = (myConsultantAppState as? UiState.Success)?.data
    val myConsultations = (myConsultationsState as? UiState.Success)?.data.orEmpty()
    val openQueue = (openQueueState as? UiState.Success)?.data.orEmpty()
    val assignedQueue = (assignedQueueState as? UiState.Success)?.data.orEmpty()
    val officerStudentQueue = (officerStudentQueueState as? UiState.Success)?.data.orEmpty()
    val officerConsultantQueue = (officerConsultantQueueState as? UiState.Success)?.data.orEmpty()
    val approvedConsultants = (approvedConsultantsState as? UiState.Success)?.data.orEmpty()
    val activeMessages = (messagesState as? UiState.Success)?.data.orEmpty()

    var pendingQuickMode by remember { mutableStateOf<QuickRecordMode?>(null) }
    var planInitialTab by remember { mutableIntStateOf(2) }
    var activeChatConsultation by remember { mutableStateOf<Consultation?>(null) }
    var showConsultantBubbleSheet by remember { mutableStateOf(false) }
    var autoOpenNewConsultation by remember { mutableStateOf(false) }

    val isApprovedConsultant = myConsultantApp?.status == RequestStatus.APPROVED
    val consultantBubbleBadge = remember(myConsultations, isApprovedConsultant, openQueue) {
        val activeOrOpen = myConsultations.count {
            it.status == ConsultationStatus.ACTIVE || it.status == ConsultationStatus.OPEN
        }
        activeOrOpen + if (isApprovedConsultant) openQueue.size else 0
    }
    val showConsultantFab = showChrome && currentRoute != Routes.TRANSACTIONS

    val liveActiveChat = remember(activeChatConsultation, myConsultations, assignedQueue) {
        val targetId = activeChatConsultation?.consultationId ?: return@remember null
        myConsultations.firstOrNull { it.consultationId == targetId }
            ?: assignedQueue.firstOrNull { it.consultationId == targetId }
            ?: activeChatConsultation
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (showConsultantFab) {
                    ConsultantChatFab(
                        badgeCount = consultantBubbleBadge,
                        onClick = { showConsultantBubbleSheet = true }
                    )
                }
            },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        TopLevelItems.forEach { item ->
                            val selected = currentRoute == item.route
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
                                modifier = Modifier.testTag("nav_${item.route}")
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
                if (showChrome && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        TopLevelItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    composable(Routes.HOME) {
                        DashboardScreen(
                            user = user,
                            subscription = subscription,
                            stats = stats,
                            recentExpenses = expenseRecords,
                            goals = goals,
                            forecasts = forecasts,
                            onQuickAction = { mode ->
                                pendingQuickMode = mode
                                navigateTopLevel(Routes.TRANSACTIONS)
                            },
                            onOpenRecords = { navigateTopLevel(Routes.TRANSACTIONS) },
                            onOpenForecast = {
                                planInitialTab = 2
                                navigateTopLevel(Routes.PLAN)
                            },
                            onOpenAccount = { navigateTopLevel(Routes.ACCOUNT) }
                        )
                    }

                    composable(Routes.TRANSACTIONS) {
                        TransactionsScreen(
                            savingsBalance = savingsBalance,
                            expenseRecords = expenseRecords,
                            currency = user?.currency ?: "MYR",
                            initialQuickMode = pendingQuickMode,
                            onClearInitialQuickMode = { pendingQuickMode = null },
                            onAddBalance = { amount, onDone ->
                                viewModel.addBalance(amount, onDone)
                            },
                            onUpdateSavingsBalance = { amount, onDone ->
                                viewModel.updateSavingsBalance(amount, onDone)
                            },
                            onSaveExpense = viewModel::saveExpenseRecord,
                            onDeleteExpense = viewModel::deleteExpenseRecord
                        )
                    }

                    composable(Routes.PLAN) {
                        PlanningScreen(
                            initialTab = planInitialTab,
                            currency = user?.currency ?: "MYR",
                            monthlyIncomeTarget = user?.monthlyIncomeTarget ?: 0.0,
                            stats = stats,
                            budgets = budgets,
                            goals = goals,
                            forecasts = forecasts,
                            forecastState = forecastState,
                            onSaveBudget = viewModel::saveBudget,
                            onDeleteBudget = viewModel::deleteBudget,
                            onSaveGoal = viewModel::saveSavingsGoal,
                            onDeleteGoal = viewModel::deleteSavingsGoal,
                            onApplyStarterRule = viewModel::applyStarterRule503020,
                            onGenerateForecast = viewModel::generateForecastGuidance,
                            onAutoEvaluateForecast = viewModel::autoEvaluateForecastOnOpen,
                            onOpenConsultation = { navController.navigate(Routes.CONSULTATIONS) }
                        )
                    }

                    composable(Routes.ACCOUNT) {
                        AccountScreen(
                            user = user,
                            subscription = subscription,
                            consultantApp = myConsultantApp,
                            isOfficer = isOfficer,
                            onUpdateProfile = { name, username, phone, dob, gender, currency, income ->
                                viewModel.updateProfile(name, username, phone, dob, gender, currency, income)
                            },
                            onUpdateProfilePhoto = viewModel::updateProfilePhoto,
                            onOpenSubscriptions = { navController.navigate(Routes.SUBSCRIPTIONS) },
                            onOpenConsultations = { navController.navigate(Routes.CONSULTATIONS) },
                            onOpenConsultantPortal = { navController.navigate(Routes.CONSULTANT_PORTAL) },
                            onOpenOfficerConsole = { navController.navigate(Routes.ADMIN_CONSOLE) },
                            onSignOut = { signOutUser(credentialManager, scope) },
                            onDeleteAccountData = {
                                viewModel.deleteAccountData {
                                    signOutUser(credentialManager, scope)
                                }
                            }
                        )
                    }

                    composable(Routes.SUBSCRIPTIONS) {
                        SubscriptionScreen(
                            subscription = subscription,
                            payments = payments,
                            requests = myStudentRequests,
                            currency = user?.currency ?: "MYR",
                            onActivateSubscription = viewModel::activateSubscription,
                            onSubmitStudentRequest = { inst, matricId, studentEmail, fName, img, onDone ->
                                viewModel.submitStudentRequest(
                                    user?.name?.ifBlank { "FundFlow Student" } ?: "FundFlow Student",
                                    inst, matricId, studentEmail, fName, img, onDone
                                )
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.CONSULTATIONS) {
                        ConsultationsScreen(
                            consultations = myConsultations,
                            approvedConsultants = approvedConsultants,
                            autoOpenRequestDialog = autoOpenNewConsultation,
                            onClearAutoOpenRequest = { autoOpenNewConsultation = false },
                            sharedDataPreviewProvider = viewModel::buildSharedDataSummary,
                            onCreateRequest = { topic, question, sharedData, onDone ->
                                viewModel.createConsultationRequest(
                                    user?.name?.ifBlank { "Account Holder" } ?: "Account Holder",
                                    topic, question, sharedData, onDone
                                )
                            },
                            onOpenChat = { cons ->
                                activeChatConsultation = cons
                                viewModel.selectConsultationForChat(cons.consultationId)
                                navController.navigate(Routes.CHAT)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.CONSULTANT_PORTAL) {
                        ConsultantPortalScreen(
                            application = myConsultantApp,
                            openQueue = openQueue,
                            assignedQueue = assignedQueue,
                            onSubmitApplication = viewModel::submitConsultantApplication,
                            onRespondToConsultation = viewModel::respondToConsultation,
                            onOpenChat = { cons ->
                                activeChatConsultation = cons
                                viewModel.selectConsultationForChat(cons.consultationId)
                                navController.navigate(Routes.CHAT)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ADMIN_CONSOLE) {
                        AdminConsoleScreen(
                            studentRequests = officerStudentQueue,
                            consultantApplications = officerConsultantQueue,
                            onReviewStudentRequest = viewModel::reviewStudentRequest,
                            onReviewConsultantApp = viewModel::reviewConsultantApplication,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.CHAT) {
                        val chat = liveActiveChat
                        if (chat != null) {
                            ConsultationChatScreen(
                                consultation = chat,
                                currentUserUid = currentUserUid,
                                messages = activeMessages,
                                onSendMessage = { body, onDone ->
                                    val senderName = if (currentUserUid == chat.holderId) {
                                        user?.name?.ifBlank { "Account Holder" } ?: "Account Holder"
                                    } else {
                                        myConsultantApp?.fullName ?: user?.name?.ifBlank { "Consultant" } ?: "Consultant"
                                    }
                                    viewModel.sendChatMessage(chat, senderName, body, onDone)
                                },
                                onCloseSession = { viewModel.closeConsultation(chat.consultationId) },
                                onBack = {
                                    viewModel.selectConsultationForChat(null)
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConsultantBubbleSheet) {
        ConsultantQuickConnectSheet(
            consultations = myConsultations,
            isApprovedConsultant = isApprovedConsultant,
            openConsultantQueueCount = openQueue.size,
            onOpenChat = { cons ->
                activeChatConsultation = cons
                viewModel.selectConsultationForChat(cons.consultationId)
                navController.navigate(Routes.CHAT)
            },
            onStartNewRequest = {
                autoOpenNewConsultation = true
                navController.navigate(Routes.CONSULTATIONS)
            },
            onViewAllConsultations = {
                navController.navigate(Routes.CONSULTATIONS)
            },
            onOpenConsultantPortal = {
                navController.navigate(Routes.CONSULTANT_PORTAL)
            },
            onDismiss = { showConsultantBubbleSheet = false }
        )
    }
}
