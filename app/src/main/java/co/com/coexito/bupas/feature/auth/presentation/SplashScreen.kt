package co.com.coexito.bupas.feature.auth.presentation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.com.coexito.bupas.BuildConfig
import co.com.coexito.bupas.core.designsystem.components.CoeBrandMark
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import kotlinx.coroutines.delay

/**
 * Pantalla de arranque (SPEC-001 · Lámina 01) con verificación de sesión y estado offline listo.
 */
@Composable
fun SplashRoute(
    sessionGuardState: SessionGuardState,
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var targetProgress by remember { mutableFloatStateOf(0.25f) }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 650),
        label = "SplashProgress"
    )

    LaunchedEffect(Unit) {
        delay(250)
        targetProgress = 0.72f
        delay(450)
        targetProgress = 1f
    }

    LaunchedEffect(sessionGuardState, targetProgress) {
        if (targetProgress >= 1f && sessionGuardState != SessionGuardState.Loading) {
            delay(180)
            when (sessionGuardState) {
                is SessionGuardState.Authenticated -> onNavigateToHome()
                SessionGuardState.Unauthenticated -> onNavigateToLogin()
                SessionGuardState.Loading -> Unit
            }
        }
    }

    SplashScreen(
        progress = animatedProgress,
        versionName = BuildConfig.VERSION_NAME,
        modifier = modifier
    )
}

@Composable
fun SplashScreen(
    progress: Float,
    versionName: String,
    modifier: Modifier = Modifier
) {
    val gradientStart = BupasTheme.extendedColors.primaryGradientStart
    val gradientEnd = BupasTheme.extendedColors.primaryGradientEnd
    val accentOrange = MaterialTheme.colorScheme.secondary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(gradientStart, gradientEnd)))
    ) {
        SplashAmbientShapes(accentOrange = accentOrange, onPrimary = onPrimary)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = onPrimary.copy(alpha = 0.14f),
                    modifier = Modifier.size(96.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                        CoeBrandMark(
                            containerColor = accentOrange,
                            emblemColor = onPrimary,
                            modifier = Modifier.size(68.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Mayoristas Coexito",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = onPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "APP MÓVIL · BUPAS",
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 2.4.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = onPrimary.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(accentOrange)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Contigo siempre en movimiento",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = onPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Logística reversiva de baterías",
                    style = MaterialTheme.typography.bodySmall,
                    color = onPrimary.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Preparando datos locales...",
                        style = MaterialTheme.typography.bodySmall,
                        color = onPrimary.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "${(progress * 100).toInt()} %",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = onPrimary
                    )
                }
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = onPrimary,
                    trackColor = onPrimary.copy(alpha = 0.22f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "v$versionName · Android",
                        style = MaterialTheme.typography.labelSmall,
                        color = onPrimary.copy(alpha = 0.72f)
                    )
                    Surface(
                        color = onPrimary.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "• Offline listo",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashAmbientShapes(
    accentOrange: Color,
    onPrimary: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            color = accentOrange.copy(alpha = 0.16f),
            radius = size.width * 0.42f,
            center = Offset(size.width * 0.92f, size.height * 0.08f)
        )
        drawCircle(
            color = onPrimary.copy(alpha = 0.06f),
            radius = size.width * 0.34f,
            center = Offset(size.width * 0.72f, size.height * 0.25f)
        )
        drawCircle(
            color = onPrimary.copy(alpha = 0.05f),
            radius = size.width * 0.46f,
            center = Offset(size.width * 0.12f, size.height * 0.92f)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SplashScreenPreview() {
    BupasTheme {
        SplashScreen(progress = 0.62f, versionName = "1.0.0")
    }
}
