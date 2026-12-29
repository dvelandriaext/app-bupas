package co.com.coexito.bupas.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import co.com.coexito.bupas.core.designsystem.theme.ThemeMode
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.feature.auth.presentation.LoginRoute
import co.com.coexito.bupas.feature.auth.presentation.RecoverPasswordRoute
import co.com.coexito.bupas.feature.auth.presentation.SessionGuardState
import co.com.coexito.bupas.feature.auth.presentation.SessionViewModel
import co.com.coexito.bupas.feature.auth.presentation.SplashRoute
import co.com.coexito.bupas.feature.certificate.presentation.ActaRespelRoute
import co.com.coexito.bupas.feature.collection.presentation.FieldCollectionRoute
import co.com.coexito.bupas.app.shell.MainShellRoute
import co.com.coexito.bupas.feature.ordercreation.presentation.CreateOrderWizardRoute
import co.com.coexito.bupas.feature.orders.presentation.OrderDetailRoute
import co.com.coexito.bupas.feature.orders.presentation.OrderQueryRoute
import co.com.coexito.bupas.feature.orders.presentation.OrdersInboxRoute
import co.com.coexito.bupas.feature.orders.presentation.OrdersInboxUiEvent
import co.com.coexito.bupas.feature.orders.presentation.OrdersInboxViewModel
import co.com.coexito.bupas.feature.sync.presentation.SyncCenterScreen
import co.com.coexito.bupas.feature.sync.presentation.SyncStatusViewModel

@Composable
fun BupasNavHost(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    navController: NavHostController = rememberNavController(),
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val sessionGuardState by sessionViewModel.sessionState.collectAsStateWithLifecycle()

    SessionGuard(
        sessionState = sessionGuardState,
        navController = navController
    )

    NavHost(
        navController = navController,
        startDestination = BupasDestination.Splash.route,
        enterTransition = BupasTransitions.enterTransition,
        exitTransition = BupasTransitions.exitTransition,
        popEnterTransition = BupasTransitions.popEnterTransition,
        popExitTransition = BupasTransitions.popExitTransition
    ) {
        composable(route = BupasDestination.Splash.route) {
            SplashRoute(
                sessionGuardState = sessionGuardState,
                onNavigateToLogin = {
                    navController.navigateClearingStack(BupasDestination.Login.route)
                },
                onNavigateToHome = {
                    navController.navigateClearingStack(BupasDestination.MainShell.route)
                }
            )
        }

        composable(route = BupasDestination.Login.route) {
            LoginRoute(
                themeMode = themeMode,
                onThemeModeSelected = onThemeModeSelected,
                onLoginSuccess = {
                    navController.navigateClearingStack(BupasDestination.MainShell.route)
                },
                onNavigateToRecoverPassword = {
                    navController.navigate(BupasDestination.RecoverPassword.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(route = BupasDestination.MainShell.route) {
            val activeSession = (sessionGuardState as? SessionGuardState.Authenticated)?.session
            MainShellRoute(
                session = activeSession,
                themeMode = themeMode,
                onThemeModeSelected = onThemeModeSelected,
                onNavigateToDetail = { numeroSolicitud ->
                    navController.navigate(BupasDestination.OrderDetail.createRoute(numeroSolicitud)) {
                        launchSingleTop = true
                    }
                },
                onNavigateToFieldCollection = { numeroSolicitud ->
                    navController.navigate(BupasDestination.FieldCollection.createRoute(numeroSolicitud)) {
                        launchSingleTop = true
                    }
                },
                onNavigateToActa = { numeroSolicitud ->
                    navController.navigate(BupasDestination.ActaCertificate.createRoute(numeroSolicitud)) {
                        launchSingleTop = true
                    }
                },
                onNavigateToSyncCenter = {
                    navController.navigate(BupasDestination.SyncCenter.route) {
                        launchSingleTop = true
                    }
                },
                onNavigateToCreateOrder = {
                    navController.navigate(BupasDestination.CreateOrder.route) {
                        launchSingleTop = true
                    }
                },
                onSafeLogout = {
                    sessionViewModel.performSafeLogout()
                }
            )
        }

        composable(route = BupasDestination.SyncCenter.route) {
            val activeSession = (sessionGuardState as? SessionGuardState.Authenticated)?.session
            val isDriver = activeSession?.role == BupasUserRole.CONDUCTOR
            val ordersViewModel: OrdersInboxViewModel? = if (isDriver) hiltViewModel() else null
            val syncStatusViewModel: SyncStatusViewModel = hiltViewModel()
            val ordersState = ordersViewModel?.uiState?.collectAsStateWithLifecycle()?.value
            val initialSyncState by syncStatusViewModel.syncState.collectAsStateWithLifecycle()
            val queuedOrders by syncStatusViewModel.queuedOrders.collectAsStateWithLifecycle()
            val isResendingQueued by syncStatusViewModel.isResendingQueuedOrders.collectAsStateWithLifecycle()
            val queuedFeedback by syncStatusViewModel.queuedSyncFeedback.collectAsStateWithLifecycle()
            SyncCenterScreen(
                orders = ordersState?.orders.orEmpty(),
                isOfflineMode = ordersState?.isOfflineMode ?: false,
                isSyncing = (ordersState?.isSyncingPending ?: false) || isResendingQueued,
                onSyncNowClick = {
                    if (isDriver && ordersState?.orders?.any { it.isPendingSync } == true) {
                        ordersViewModel?.onEvent(OrdersInboxUiEvent.OnSyncPendingClick)
                    }
                    if (queuedOrders.any { it.status != co.com.coexito.bupas.feature.ordercreation.domain.model.QueuedOrderStatus.SENT }) {
                        syncStatusViewModel.resendAllQueuedOrders()
                    }
                },
                onOpenOrderDetail = { numeroSolicitud ->
                    navController.navigate(BupasDestination.OrderDetail.createRoute(numeroSolicitud)) {
                        launchSingleTop = true
                    }
                },
                onBackClick = { navController.popBackStack() },
                initialSyncState = initialSyncState,
                queuedOrders = queuedOrders,
                queuedSyncFeedback = queuedFeedback,
                onRefreshCatalogsClick = { syncStatusViewModel.refreshAllCatalogs() },
                onRetryResourceClick = { resourceName -> syncStatusViewModel.retryResource(resourceName) },
                onResendQueuedOrderClick = { key -> syncStatusViewModel.resendQueuedOrder(key) },
                onDeleteQueuedOrderClick = { key -> syncStatusViewModel.removeQueuedOrder(key) },
                onDismissQueuedFeedbackClick = { syncStatusViewModel.dismissQueuedSyncFeedback() }
            )
        }

        composable(route = BupasDestination.CreateOrder.route) {
            val activeSession = (sessionGuardState as? SessionGuardState.Authenticated)?.session
            CreateOrderWizardRoute(
                cedi = activeSession?.cedi ?: "CEDIS CALI",
                onBackClick = { navController.popBackStack() },
                onFinished = { navController.popBackStack() },
                onNavigateToSyncCenter = {
                    navController.navigate(BupasDestination.SyncCenter.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(route = BupasDestination.RecoverPassword.route) {
            RecoverPasswordRoute(
                onBackToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(route = BupasDestination.OrdersInbox.route) {
            val currentSession = (sessionGuardState as? SessionGuardState.Authenticated)?.session
            val isDriver = currentSession == null || currentSession.role == BupasUserRole.CONDUCTOR
            val subtitle = if (currentSession != null) {
                "${currentSession.fullName} · ${currentSession.cedi} (${currentSession.role.displayName})"
            } else {
                "Rol: Conductor en Campo"
            }

            if (isDriver) {
                OrdersInboxRoute(
                    driverSubtitle = subtitle,
                    themeMode = themeMode,
                    onThemeModeSelected = onThemeModeSelected,
                    onNavigateToDetail = { numeroSolicitud ->
                        navController.navigate(BupasDestination.OrderDetail.createRoute(numeroSolicitud)) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToActa = { numeroSolicitud ->
                        navController.navigate(BupasDestination.ActaCertificate.createRoute(numeroSolicitud)) {
                            launchSingleTop = true
                        }
                    },
                    onSafeLogout = {
                        sessionViewModel.performSafeLogout()
                    }
                )
            } else {
                OrderQueryRoute(
                    userSubtitle = subtitle,
                    themeMode = themeMode,
                    onThemeModeSelected = onThemeModeSelected,
                    onNavigateToDetail = { numeroSolicitud ->
                        navController.navigate(BupasDestination.OrderDetail.createRoute(numeroSolicitud)) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToActa = { numeroSolicitud ->
                        navController.navigate(BupasDestination.ActaCertificate.createRoute(numeroSolicitud)) {
                            launchSingleTop = true
                        }
                    },
                    onSafeLogout = {
                        sessionViewModel.performSafeLogout()
                    }
                )
            }
        }

        composable(
            route = BupasDestination.OrderDetail.route,
            arguments = listOf(
                navArgument("numeroSolicitud") { type = NavType.StringType }
            )
        ) {
            val currentSession = (sessionGuardState as? SessionGuardState.Authenticated)?.session
            val isDriver = currentSession == null || currentSession.role == BupasUserRole.CONDUCTOR
            OrderDetailRoute(
                isDriver = isDriver,
                onBackClick = { navController.popBackStack() },
                onNavigateToFieldCollection = { numeroSolicitud ->
                    navController.navigate(BupasDestination.FieldCollection.createRoute(numeroSolicitud)) {
                        launchSingleTop = true
                    }
                },
                onNavigateToActa = { numeroSolicitud ->
                    navController.navigate(BupasDestination.ActaCertificate.createRoute(numeroSolicitud)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = BupasDestination.FieldCollection.route,
            arguments = listOf(
                navArgument("numeroSolicitud") { type = NavType.StringType }
            )
        ) {
            FieldCollectionRoute(
                onBackClick = { navController.popBackStack() },
                onNavigateToActa = { numeroSolicitud ->
                    navController.navigate(BupasDestination.ActaCertificate.createRoute(numeroSolicitud)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = BupasDestination.ActaCertificate.route,
            arguments = listOf(
                navArgument("numeroSolicitud") { type = NavType.StringType }
            )
        ) {
            ActaRespelRoute(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
