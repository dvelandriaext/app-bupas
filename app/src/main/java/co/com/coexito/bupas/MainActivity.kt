package co.com.coexito.bupas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.com.coexito.bupas.core.config.AppEnvironment
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.core.navigation.BupasNavHost
import co.com.coexito.bupas.presentation.debug.HttpTraceOverlay
import co.com.coexito.bupas.presentation.theme.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
            val showEndpointMonitor = !AppEnvironment.fromRaw(BuildConfig.ENVIRONMENT).isProduction

            BupasTheme(themeMode = themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BupasNavHost(
                        themeMode = themeMode,
                        onThemeModeSelected = themeViewModel::onThemeModeSelected
                    )
                    if (showEndpointMonitor) {
                        HttpTraceOverlay()
                    }
                }
            }
        }
    }
}
