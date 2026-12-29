package co.com.coexito.bupas.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import co.com.coexito.bupas.feature.auth.presentation.SessionGuardState

/**
 * Guardián de sesión único y reutilizable para todo el grafo de navegación.
 *
 * Centraliza la política de acceso:
 *  - sesión no verificada ⇒ expulsa a Login limpiando el back stack;
 *  - sesión verificada sobre Login ⇒ redirige a la bandeja de órdenes.
 *
 * No debe duplicarse por pantalla: se invoca una sola vez dentro de [BupasNavHost].
 */
@Composable
fun SessionGuard(
    sessionState: SessionGuardState,
    navController: NavHostController
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route

    LaunchedEffect(sessionState, currentRoute) {
        when (sessionState) {
            SessionGuardState.Loading -> Unit
            SessionGuardState.Unauthenticated -> {
                if (currentRoute != null && !BupasDestination.isPublic(currentRoute)) {
                    navController.navigateClearingStack(BupasDestination.Login.route)
                }
            }
            is SessionGuardState.Authenticated -> {
                if (currentRoute == BupasDestination.Login.route) {
                    navController.navigateClearingStack(BupasDestination.MainShell.route)
                }
            }
        }
    }
}

/**
 * Navega a [route] eliminando por completo el back stack previo, evitando el reingreso
 * con el botón Atrás tras un login o una salida segura.
 */
fun NavHostController.navigateClearingStack(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { inclusive = true }
        launchSingleTop = true
    }
}
