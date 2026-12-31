package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.core.LocaleHelper
import com.example.di.AppContainer
import com.example.domain.model.AppLanguage
import com.example.domain.model.SessionContext
import com.example.domain.model.UserRole
import com.example.feature.auth.AuthViewModel
import com.example.feature.auth.ForgotPasswordScreen
import com.example.feature.auth.LoginScreen
import com.example.feature.auth.OnboardingScreen
import com.example.feature.auth.RegisterScreen
import com.example.feature.auth.ResetPasswordScreen
import com.example.feature.auth.SplashScreen
import com.example.feature.auth.WelcomeScreen
import com.example.feature.contributions.ContributionDetailScreen
import com.example.feature.contributions.ContributionsListScreen
import com.example.feature.contributions.ContributionsViewModel
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.dashboard.DashboardViewModel
import com.example.feature.delays.DelaysScreen
import com.example.feature.delays.DelaysViewModel
import com.example.feature.finance.FinanceScreen
import com.example.feature.finance.FinanceViewModel
import com.example.feature.members.MemberDetailScreen
import com.example.feature.members.MembersListScreen
import com.example.feature.members.MembersViewModel
import com.example.feature.notifications.NotificationsScreen
import com.example.feature.notifications.NotificationsViewModel
import com.example.feature.payments.PaymentsListScreen
import com.example.feature.payments.PaymentsViewModel
import com.example.feature.reports.ReportsScreen
import com.example.feature.reports.ReportsViewModel
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.SettingsViewModel
import com.example.ui.theme.AccentGoldSoft
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextSecondary

object JappaleRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val RESET_PASSWORD = "reset_password"
    const val DASHBOARD = "dashboard"
    const val MEMBERS = "members"
    const val MEMBER_DETAIL = "member_detail/{memberId}"
    const val CONTRIBUTIONS = "contributions"
    const val CONTRIBUTION_DETAIL = "contribution_detail/{contributionId}"
    const val PAYMENTS = "payments"
    const val FINANCE = "finance"
    const val DELAYS = "delays"
    const val REPORTS = "reports"
    const val NOTIFICATIONS = "notifications"
    const val MORE = "more"
}

private data class MainNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun JappaleApp(container: AppContainer) {
    val language by container.preferences.language.collectAsStateWithLifecycle(initialValue = AppLanguage.FR)
    val currency by container.preferences.currency.collectAsStateWithLifecycle(initialValue = "FCFA")
    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, language.code) {
        LocaleHelper.createLocalizedContext(baseContext, language.code)
    }

    CompositionLocalProvider(LocalContext provides localizedContext) {
        val authViewModel = remember { AuthViewModel(container.authRepository, container.preferences) }
        val session by authViewModel.session.collectAsStateWithLifecycle()
        val isRestoring by authViewModel.isRestoring.collectAsStateWithLifecycle()
        val onboardingDone by authViewModel.onboardingDone.collectAsStateWithLifecycle()
        val hasAnyAccount by authViewModel.hasAnyAccount.collectAsStateWithLifecycle()
        val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()

        val navController = rememberNavController()

        NavHost(
            navController = navController,
            startDestination = JappaleRoutes.SPLASH
        ) {
            composable(JappaleRoutes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        if (!isRestoring) {
                            val next = when {
                                session != null -> "main_shell"
                                !onboardingDone -> JappaleRoutes.ONBOARDING
                                else -> JappaleRoutes.WELCOME
                            }
                            navController.navigate(next) {
                                popUpTo(JappaleRoutes.SPLASH) { inclusive = true }
                            }
                        }
                    }
                )
                LaunchedEffect(isRestoring) {
                    if (!isRestoring) {
                        val next = when {
                            session != null -> "main_shell"
                            !onboardingDone -> JappaleRoutes.ONBOARDING
                            else -> JappaleRoutes.WELCOME
                        }
                        navController.navigate(next) {
                            popUpTo(JappaleRoutes.SPLASH) { inclusive = true }
                        }
                    }
                }
            }

            composable(JappaleRoutes.ONBOARDING) {
                OnboardingScreen(
                    onComplete = {
                        authViewModel.completeOnboarding()
                        navController.navigate(JappaleRoutes.WELCOME) {
                            popUpTo(JappaleRoutes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            composable(JappaleRoutes.WELCOME) {
                WelcomeScreen(
                    hasAnyAccount = hasAnyAccount,
                    onLoginClick = {
                        authViewModel.clearMessages()
                        navController.navigate(JappaleRoutes.LOGIN)
                    },
                    onRegisterClick = {
                        authViewModel.clearMessages()
                        navController.navigate(JappaleRoutes.REGISTER)
                    }
                )
            }

            composable(JappaleRoutes.LOGIN) {
                LoginScreen(
                    uiState = authUiState,
                    onLogin = { email, password, remember ->
                        authViewModel.login(email, password, remember) {
                            navController.navigate("main_shell") {
                                popUpTo(JappaleRoutes.WELCOME) { inclusive = true }
                            }
                        }
                    },
                    onForgotPassword = {
                        authViewModel.clearMessages()
                        navController.navigate(JappaleRoutes.FORGOT_PASSWORD)
                    },
                    onGoRegister = {
                        authViewModel.clearMessages()
                        navController.navigate(JappaleRoutes.REGISTER)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(JappaleRoutes.REGISTER) {
                RegisterScreen(
                    uiState = authUiState,
                    onCreateAssociation = { f, l, e, p, pw, cpw, assocName, addr, rem ->
                        authViewModel.registerCreateAssociation(f, l, e, p, pw, cpw, assocName, addr, rem) {
                            navController.navigate("main_shell") {
                                popUpTo(JappaleRoutes.WELCOME) { inclusive = true }
                            }
                        }
                    },
                    onJoinAssociation = { f, l, e, p, pw, cpw, code, rem ->
                        authViewModel.registerJoinAssociation(f, l, e, p, pw, cpw, code, rem) {
                            navController.navigate("main_shell") {
                                popUpTo(JappaleRoutes.WELCOME) { inclusive = true }
                            }
                        }
                    },
                    onGoLogin = {
                        authViewModel.clearMessages()
                        navController.navigate(JappaleRoutes.LOGIN)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(JappaleRoutes.FORGOT_PASSWORD) {
                ForgotPasswordScreen(
                    uiState = authUiState,
                    onVerify = { email, phone ->
                        authViewModel.verifyForReset(email, phone) {
                            navController.navigate(JappaleRoutes.RESET_PASSWORD)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(JappaleRoutes.RESET_PASSWORD) {
                ResetPasswordScreen(
                    uiState = authUiState,
                    onReset = { newPass, confirm ->
                        authViewModel.resetPassword(newPass, confirm) {
                            navController.navigate(JappaleRoutes.LOGIN) {
                                popUpTo(JappaleRoutes.FORGOT_PASSWORD) { inclusive = true }
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("main_shell") {
                val activeSession = session
                if (activeSession == null) {
                    LaunchedEffect(Unit) {
                        navController.navigate(JappaleRoutes.WELCOME) {
                            popUpTo("main_shell") { inclusive = true }
                        }
                    }
                } else {
                    MainWorkspaceShell(
                        session = activeSession,
                        container = container,
                        currency = currency,
                        onLogout = {
                            authViewModel.logout {
                                navController.navigate(JappaleRoutes.WELCOME) {
                                    popUpTo("main_shell") { inclusive = true }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainWorkspaceShell(
    session: SessionContext,
    container: AppContainer,
    currency: String,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val dashboardVm = remember(session.associationId, session.profileId) {
        DashboardViewModel(session, container.dataRepository, container.networkStatusMonitor)
    }
    val membersVm = remember(session.associationId, session.profileId) {
        MembersViewModel(session, container.dataRepository, container.mediaStorageHelper)
    }
    val contributionsVm = remember(session.associationId, session.profileId) {
        ContributionsViewModel(session, container.dataRepository)
    }
    val paymentsVm = remember(session.associationId, session.profileId) {
        PaymentsViewModel(session, container.dataRepository, container.csvReportExporter, container.networkStatusMonitor)
    }
    val delaysVm = remember(session.associationId, session.profileId) {
        DelaysViewModel(session, container.dataRepository, container.csvReportExporter)
    }
    val financeVm = remember(session.associationId, session.profileId) {
        FinanceViewModel(session, container.dataRepository, container.mediaStorageHelper)
    }
    val reportsVm = remember(session.associationId, session.profileId) {
        ReportsViewModel(session, container.authRepository, container.dataRepository, container.pdfReceiptGenerator, container.csvReportExporter)
    }
    val notificationsVm = remember(session.associationId, session.profileId) {
        NotificationsViewModel(session, container.dataRepository)
    }
    val settingsVm = remember(session.associationId, session.profileId) {
        SettingsViewModel(session, container.authRepository, container.dataRepository, container.preferences, container.mediaStorageHelper)
    }

    val tabs = remember(session.role) {
        if (session.role == UserRole.MEMBER) {
            listOf(
                MainNavTab(JappaleRoutes.DASHBOARD, R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                MainNavTab(JappaleRoutes.CONTRIBUTIONS, R.string.nav_contributions, Icons.Filled.AddCard, Icons.Outlined.AddCard),
                MainNavTab(JappaleRoutes.PAYMENTS, R.string.nav_payments, Icons.Filled.Payments, Icons.Outlined.Payments),
                MainNavTab(JappaleRoutes.MORE, R.string.nav_more, Icons.Filled.Menu, Icons.Outlined.Menu)
            )
        } else {
            listOf(
                MainNavTab(JappaleRoutes.DASHBOARD, R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                MainNavTab(JappaleRoutes.MEMBERS, R.string.nav_members, Icons.Filled.Group, Icons.Outlined.Group),
                MainNavTab(JappaleRoutes.PAYMENTS, R.string.nav_payments, Icons.Filled.Payments, Icons.Outlined.Payments),
                MainNavTab(JappaleRoutes.FINANCE, R.string.nav_finance, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
                MainNavTab(JappaleRoutes.MORE, R.string.nav_more, Icons.Filled.Menu, Icons.Outlined.Menu)
            )
        }
    }

    val showChrome = tabs.any { it.route == currentRoute }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(JappaleRoutes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = BackgroundLight,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = SurfaceWhite,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NavyDark,
                                    selectedTextColor = NavyDark,
                                    indicatorColor = AccentGoldSoft,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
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
                    NavigationRail(
                        containerColor = SurfaceWhite,
                        modifier = Modifier.background(SurfaceWhite)
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NavyDark,
                                    selectedTextColor = NavyDark,
                                    indicatorColor = AccentGoldSoft,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = JappaleRoutes.DASHBOARD
                    ) {
                        composable(JappaleRoutes.DASHBOARD) {
                            val state by dashboardVm.uiState.collectAsStateWithLifecycle()
                            DashboardScreen(
                                session = session,
                                uiState = state,
                                currency = currency,
                                onOpenNotifications = { navController.navigate(JappaleRoutes.NOTIFICATIONS) },
                                onOpenMembers = { navigateToTab(JappaleRoutes.MEMBERS) },
                                onOpenContributions = { navController.navigate(JappaleRoutes.CONTRIBUTIONS) },
                                onOpenPayments = { navigateToTab(JappaleRoutes.PAYMENTS) },
                                onOpenDelays = { navController.navigate(JappaleRoutes.DELAYS) },
                                onOpenFinance = { navigateToTab(JappaleRoutes.FINANCE) },
                                onOpenReports = { navController.navigate(JappaleRoutes.REPORTS) }
                            )
                        }

                        composable(JappaleRoutes.MEMBERS) {
                            val state by membersVm.uiState.collectAsStateWithLifecycle()
                            MembersListScreen(
                                session = session,
                                uiState = state,
                                onOpenMember = { id -> navController.navigate("member_detail/$id") },
                                onAddMember = membersVm::addMember,
                                onPickPhoto = membersVm::savePhoto,
                                onClearMessage = membersVm::clearMessage
                            )
                        }

                        composable(
                            route = JappaleRoutes.MEMBER_DETAIL,
                            arguments = listOf(navArgument("memberId") { type = NavType.StringType })
                        ) { entry ->
                            val memberId = entry.arguments?.getString("memberId").orEmpty()
                            val detailFlow = remember(memberId) { membersVm.observeDetail(memberId) }
                            val detail by detailFlow.collectAsStateWithLifecycle()
                            val msg by membersVm.message.collectAsStateWithLifecycle()
                            MemberDetailScreen(
                                session = session,
                                detailState = detail,
                                currency = currency,
                                message = msg,
                                onBack = { navController.popBackStack() },
                                onUpdateMember = membersVm::updateMember,
                                onToggleStatus = membersVm::toggleStatus,
                                onPickPhoto = membersVm::savePhoto,
                                onClearMessage = membersVm::clearMessage
                            )
                        }

                        composable(JappaleRoutes.CONTRIBUTIONS) {
                            val state by contributionsVm.uiState.collectAsStateWithLifecycle()
                            ContributionsListScreen(
                                session = session,
                                uiState = state,
                                currency = currency,
                                onOpenDetail = { id -> navController.navigate("contribution_detail/$id") },
                                onCreate = contributionsVm::createContribution,
                                onClearMessage = contributionsVm::clearMessage
                            )
                        }

                        composable(
                            route = JappaleRoutes.CONTRIBUTION_DETAIL,
                            arguments = listOf(navArgument("contributionId") { type = NavType.StringType })
                        ) { entry ->
                            val contribId = entry.arguments?.getString("contributionId").orEmpty()
                            val detailFlow = remember(contribId) { contributionsVm.observeDetail(contribId) }
                            val detail by detailFlow.collectAsStateWithLifecycle()
                            ContributionDetailScreen(
                                session = session,
                                detail = detail,
                                currency = currency,
                                onBack = { navController.popBackStack() },
                                onUpdateStatus = { id, name, desc, due, status ->
                                    contributionsVm.updateContribution(id, name, desc, due, status) {}
                                }
                            )
                        }

                        composable(JappaleRoutes.PAYMENTS) {
                            val state by paymentsVm.uiState.collectAsStateWithLifecycle()
                            PaymentsListScreen(
                                session = session,
                                uiState = state,
                                currency = currency,
                                onRecordPayments = paymentsVm::recordPayments,
                                onVerifyPayment = paymentsVm::verifyPayment,
                                onCancelPayment = paymentsVm::cancelPayment,
                                onUpdateDetails = paymentsVm::updatePaymentDetails,
                                onSharePdf = paymentsVm::shareReceiptPdf,
                                onPrintPdf = paymentsVm::printReceiptPdf,
                                onClearMessage = paymentsVm::clearMessage
                            )
                        }

                        composable(JappaleRoutes.FINANCE) {
                            val state by financeVm.uiState.collectAsStateWithLifecycle()
                            FinanceScreen(
                                session = session,
                                uiState = state,
                                currency = currency,
                                onAddExpense = financeVm::addExpense,
                                onAddCategory = financeVm::addCategory,
                                onCancelExpense = financeVm::cancelExpense,
                                onSaveJustification = financeVm::saveJustification,
                                onClearMessage = financeVm::clearMessage
                            )
                        }

                        composable(JappaleRoutes.DELAYS) {
                            val state by delaysVm.uiState.collectAsStateWithLifecycle()
                            DelaysScreen(
                                session = session,
                                uiState = state,
                                currency = currency,
                                onBack = { navController.popBackStack() },
                                onSendReminder = delaysVm::sendReminder
                            )
                        }

                        composable(JappaleRoutes.REPORTS) {
                            val state by reportsVm.uiState.collectAsStateWithLifecycle()
                            ReportsScreen(
                                uiState = state,
                                currency = currency,
                                onBack = { navController.popBackStack() },
                                onExport = reportsVm::exportReport
                            )
                        }

                        composable(JappaleRoutes.NOTIFICATIONS) {
                            val state by notificationsVm.uiState.collectAsStateWithLifecycle()
                            NotificationsScreen(
                                session = session,
                                uiState = state,
                                onBack = { navController.popBackStack() },
                                onMarkRead = notificationsVm::markRead,
                                onMarkAllRead = notificationsVm::markAllRead,
                                onSendAnnouncement = notificationsVm::sendAnnouncement,
                                onClearMessage = notificationsVm::clearMessage
                            )
                        }

                        composable(JappaleRoutes.MORE) {
                            val state by settingsVm.uiState.collectAsStateWithLifecycle()
                            SettingsScreen(
                                session = session,
                                uiState = state,
                                onOpenDelays = { navController.navigate(JappaleRoutes.DELAYS) },
                                onOpenReports = { navController.navigate(JappaleRoutes.REPORTS) },
                                onOpenNotifications = { navController.navigate(JappaleRoutes.NOTIFICATIONS) },
                                onSetLanguage = settingsVm::setLanguage,
                                onSetCurrency = settingsVm::setCurrency,
                                onUpdateNotifPrefs = settingsVm::updateNotificationPrefs,
                                onUpdateProfile = settingsVm::updateProfile,
                                onUpdateAssociation = settingsVm::updateAssociation,
                                onChangePassword = settingsVm::changePassword,
                                onUpdateUserRole = settingsVm::updateUserRole,
                                onCreateUser = settingsVm::createUserAccess,
                                onSaveMedia = settingsVm::saveMedia,
                                onLogout = onLogout,
                                onClearMessage = settingsVm::clearMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
