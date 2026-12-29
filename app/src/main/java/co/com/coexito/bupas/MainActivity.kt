package co.com.coexito.bupas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.com.coexito.bupas.core.config.AppEnvironment
import co.com.coexito.bupas.core.designsystem.components.BupasEnvironmentBanner
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.core.network.ConnectivityObserver
import co.com.coexito.bupas.app.navigation.BupasNavHost
import co.com.coexito.bupas.app.debug.HttpTraceOverlay
import co.com.coexito.bupas.core.network.ConnectivityBannerHost
import co.com.coexito.bupas.feature.profile.presentation.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var connectivityObserver: ConnectivityObserver

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
            val showEndpointMonitor = !AppEnvironment.fromRaw(BuildConfig.ENVIRONMENT).isProduction

            BupasTheme(themeMode = themeMode) {
                Scaffold(
                    topBar = {
                        BupasEnvironmentBanner(
                            environment = AppEnvironment.fromRaw(BuildConfig.ENVIRONMENT)
                        )
                    }
                ) { contentPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding)
                            .consumeWindowInsets(contentPadding)
                    ) {
                        BupasNavHost(
                            themeMode = themeMode,
                            onThemeModeSelected = themeViewModel::onThemeModeSelected
                        )
                        if (showEndpointMonitor) {
                            HttpTraceOverlay()
                        }
                        ConnectivityBannerHost(
                            isOnlineFlow = connectivityObserver.isOnline,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                }
            }
        }
    }
}
