package co.com.coexito.bupas.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Paleta Principal Corporativa Coéxito BUPAS v2 (Calibrada con Mockups v2: #014898 · #EB6909)
val BupasPrimary = Color(0xFF014898)
val BupasPrimaryDark = Color(0xFF002E66)
val BupasPrimaryLight = Color(0xFF256EC2)
val BupasPrimaryLighter = Color(0xFFB3D1F2)
val BupasOnPrimary = Color(0xFFFFFFFF)
val BupasPrimaryContainer = Color(0xFFEFF6FF)
val BupasOnPrimaryContainer = Color(0xFF0F1B2D)

val BupasSecondary = Color(0xFFEB6909)
val BupasOnSecondary = Color(0xFFFFFFFF)
val BupasSecondaryContainer = Color(0xFFFFF7ED)
val BupasOnSecondaryContainer = Color(0xFFD95308)

val BupasTertiary = Color(0xFF182841)
val BupasOnTertiary = Color(0xFFFFFFFF)
val BupasTertiaryContainer = Color(0xFFF1F5F9)
val BupasOnTertiaryContainer = Color(0xFF0F1B2D)

// Fondos, Superficies y Bordes v2 (alto contraste limpio para operación en campo)
val BupasBackgroundLight = Color(0xFFF6F7F9)
val BupasOnBackgroundLight = Color(0xFF0F172A)
val BupasSurfaceLight = Color(0xFFFFFFFF)
val BupasOnSurfaceLight = Color(0xFF0F172A)
val BupasSurfaceVariantLight = Color(0xFFF1F5F9)
val BupasOnSurfaceVariantLight = Color(0xFF475569)
val BupasOutlineLight = Color(0xFF94A3B8)
val BupasOutlineDisabledLight = Color(0xFFE2E8F0)

val BupasBackgroundDark = Color(0xFF0F1B2D)
val BupasOnBackgroundDark = Color(0xFFF8FAFC)
val BupasSurfaceDark = Color(0xFF182841)
val BupasOnSurfaceDark = Color(0xFFF2F4F5)
val BupasSurfaceVariantDark = Color(0xFF282D37)
val BupasOnSurfaceVariantDark = Color(0xFFD3D3D3)
val BupasOutlineDark = Color(0xFF64748B)

// Validación y Errores en Rojo (HU-001 / HU-006 / Mockups v2)
val BupasError = Color(0xFFDC2626)
val BupasOnError = Color(0xFFFFFFFF)
val BupasErrorContainer = Color(0xFFFEE2E2)
val BupasOnErrorContainer = Color(0xFF991B1B)
val BupasErrorLighter = Color(0xFFFCA5A5)

// Advertencia Offline / Pendiente y Mensajes Informativos
val BupasWarningContainer = Color(0xFFFEF3C7)
val BupasWarningContent = Color(0xFFB45309)
val BupasInfoContainer = Color(0xFFEFF6FF)
val BupasInfoContent = Color(0xFF1D4ED8)

// Colores Semánticos por Estado de Orden BUPAS v2
val StatusAssignedContainer = Color(0xFFEFF6FF)
val StatusAssignedContent = Color(0xFF014898)

val StatusInAttentionContainer = Color(0xFFFFF7ED)
val StatusInAttentionContent = Color(0xFFEB6909)

val StatusPartialContainer = Color(0xFFEDE9FE)
val StatusPartialContent = Color(0xFF6D28D9)

val StatusNotCollectedContainer = Color(0xFFFEE2E2)
val StatusNotCollectedContent = Color(0xFFDC2626)

val StatusCompletedContainer = Color(0xFFDCFCE7)
val StatusCompletedContent = Color(0xFF15803D)

@Immutable
data class StatusColorPair(
    val containerColor: Color,
    val contentColor: Color
)

@Immutable
data class BupasExtendedColors(
    val ordenAsignada: StatusColorPair = StatusColorPair(
        containerColor = StatusAssignedContainer,
        contentColor = StatusAssignedContent
    ),
    val enAtencion: StatusColorPair = StatusColorPair(
        containerColor = StatusInAttentionContainer,
        contentColor = StatusInAttentionContent
    ),
    val recoleccionParcial: StatusColorPair = StatusColorPair(
        containerColor = StatusPartialContainer,
        contentColor = StatusPartialContent
    ),
    val noRecolectada: StatusColorPair = StatusColorPair(
        containerColor = StatusNotCollectedContainer,
        contentColor = StatusNotCollectedContent
    ),
    val recoleccionRealizada: StatusColorPair = StatusColorPair(
        containerColor = StatusCompletedContainer,
        contentColor = StatusCompletedContent
    ),
    val readOnlySurface: Color = Color(0xFFF1F5F9),
    val successAccent: Color = Color(0xFF15803D),
    val primaryGradientStart: Color = BupasPrimary,
    val primaryGradientEnd: Color = BupasPrimaryDark,
    val primaryDisabledContainer: Color = Color(0xFFE2E8F0),
    val borderDisabled: Color = BupasOutlineDisabledLight,
    val errorBorderLighter: Color = BupasErrorLighter,
    val warningContainer: Color = BupasWarningContainer,
    val warningContent: Color = BupasWarningContent,
    val infoContainer: Color = BupasInfoContainer,
    val infoContent: Color = BupasInfoContent
)

val LocalBupasExtendedColors = staticCompositionLocalOf { BupasExtendedColors() }
