package co.com.coexito.bupas.core.navigation

import android.net.Uri

sealed class BupasDestination(val route: String) {
    data object Splash : BupasDestination("splash")
    data object Login : BupasDestination("login")
    data object RecoverPassword : BupasDestination("recover_password")
    data object MainShell : BupasDestination("main_shell")
    data object OrdersInbox : BupasDestination("orders_inbox")
    data object SyncCenter : BupasDestination("sync_center")
    data object CreateOrder : BupasDestination("create_order")
    data object OrderDetail : BupasDestination(ORDER_DETAIL_ROUTE) {
        fun createRoute(numeroSolicitud: String): String =
            "order_detail/${Uri.encode(numeroSolicitud)}"
    }
    data object FieldCollection : BupasDestination(FIELD_COLLECTION_ROUTE) {
        fun createRoute(numeroSolicitud: String): String =
            "field_collection/${Uri.encode(numeroSolicitud)}"
    }
    data object ActaCertificate : BupasDestination(ACTA_CERTIFICATE_ROUTE) {
        fun createRoute(numeroSolicitud: String): String =
            "acta_certificate/${Uri.encode(numeroSolicitud)}"
    }

    companion object {
        private const val ORDER_DETAIL_ROUTE = "order_detail/{numeroSolicitud}"
        private const val FIELD_COLLECTION_ROUTE = "field_collection/{numeroSolicitud}"
        private const val ACTA_CERTIFICATE_ROUTE = "acta_certificate/{numeroSolicitud}"

        private val publicRoutes: Set<String> = setOf(
            "splash",
            "login",
            "recover_password"
        )

        fun isPublic(route: String?): Boolean = route in publicRoutes
    }
}
