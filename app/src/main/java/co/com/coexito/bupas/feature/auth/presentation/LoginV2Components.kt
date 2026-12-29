package co.com.coexito.bupas.feature.auth.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.com.coexito.bupas.core.designsystem.components.CoeBrandMark
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme

/**
 * Contenedor visual Lámina 03 (Mockups v2):
 * Header azul degradado Coéxito con mensaje de bienvenida + hoja blanca redondeada inferior.
 */
@Composable
fun BupasV2LoginLayout(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    centerContent: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val gradientStart = BupasTheme.extendedColors.primaryGradientStart
    val gradientEnd = BupasTheme.extendedColors.primaryGradientEnd
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(gradientStart, gradientEnd)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.20f)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Top
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoeBrandMark(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    emblemColor = onPrimary,
                    modifier = Modifier.size(34.dp)
                )
                Column {
                    Text(
                        text = "Mayoristas Coexito",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = onPrimary
                    )
                    Text(
                        text = "APP MÓVIL · COEXITO",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = onPrimary.copy(alpha = 0.78f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = onPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = onPrimary.copy(alpha = 0.86f)
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.64f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = if (centerContent) Arrangement.Center else Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}

/**
 * Botón corporativo Microsoft Entra ID con el emblema oficial de 4 cuadrantes.
 */
@Composable
fun MicrosoftEntraButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BupasTheme.spacing.minTouchTarget),
        shape = CircleShape,
        border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        MicrosoftLogoIcon(modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Continuar con Microsoft",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
fun MicrosoftLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val gap = size.minDimension * 0.1f
        val tile = (size.minDimension - gap) / 2f
        drawRect(Color(0xFFF25022), topLeft = Offset.Zero, size = Size(tile, tile))
        drawRect(Color(0xFF7FBA00), topLeft = Offset(tile + gap, 0f), size = Size(tile, tile))
        drawRect(Color(0xFF00A4EF), topLeft = Offset(0f, tile + gap), size = Size(tile, tile))
        drawRect(Color(0xFFFFB900), topLeft = Offset(tile + gap, tile + gap), size = Size(tile, tile))
    }
}

@Composable
fun OrAuthDivider(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = BupasTheme.extendedColors.borderDisabled
        )
        Text(
            text = "o",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = BupasTheme.extendedColors.borderDisabled
        )
    }
}

/**
 * Pantalla intermedia de redirección a Microsoft Entra ID (Lámina 04 · SPEC-002).
 */
@Composable
fun MicrosoftRedirectSection(
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancelClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver"
                )
            }
            Column {
                Text(
                    text = "Iniciar sesión",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Microsoft Entra ID",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(vertical = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MicrosoftLogoIcon(modifier = Modifier.size(34.dp))
                }
            }
            Text(
                text = "Abriendo Microsoft...",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Se abrirá una ventana segura para ingresar con tu cuenta corporativa y completar la verificación.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.secondary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "No cierres esta ventana",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "La app no ve ni guarda tu contraseña. Solo recibe la sesión aprobada por Microsoft.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        TextButton(onClick = onCancelClick) {
            Text(
                text = "Cancelar",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

enum class MicrosoftAuthErrorType(
    val title: String,
    val subtitle: String,
    val codeBadge: String,
    val primaryActionLabel: String
) {
    INVALID_SESSION(
        title = "Sesión no válida",
        subtitle = "Tu token expiró o la verificación con Microsoft no se completó. Inicia sesión con Microsoft de nuevo para continuar.",
        codeBadge = "401 · COM-AUTH_MFA_01",
        primaryActionLabel = "Iniciar sesión con Microsoft"
    ),
    UNAUTHORIZED_ROLE(
        title = "Acceso no autorizado",
        subtitle = "Tu cuenta se autenticó con Microsoft, pero no tiene un rol de BUPAS Coéxito asignado. Solicita acceso a tu administrador.",
        codeBadge = "403 · COM-AUTH_02",
        primaryActionLabel = "Cerrar sesión"
    ),
    IDP_TIMEOUT(
        title = "No se completó la autenticación",
        subtitle = "No se pudo abrir o completar la autenticación con Microsoft. Revisa tu conexión e inténtalo de nuevo.",
        codeBadge = "Código de error: IDP_TIMEOUT",
        primaryActionLabel = "Reintentar con Microsoft"
    )
}

/**
 * Pantalla de error corporativo Microsoft Entra ID (Láminas 05, 06 y 09 · SPEC-002).
 */
@Composable
fun MicrosoftAuthErrorSection(
    errorType: MicrosoftAuthErrorType,
    onPrimaryAction: () -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "!",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Text(
                text = errorType.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
            Text(
                text = errorType.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = CircleShape
            ) {
                Text(
                    text = errorType.codeBadge,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton(
                text = errorType.primaryActionLabel,
                onClick = onPrimaryAction
            )
            TextButton(onClick = onBackToLogin) {
                Text("Volver")
            }
        }
    }
}
