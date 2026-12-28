package co.com.coexito.bupas.core.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.com.coexito.bupas.R
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme

private val AuthCardMaxWidth = 420.dp
private const val HeroBlueHeightFraction = 0.43f

/**
 * Logotipo corporativo Coéxito ("coéxito" + isotipo naranja) alineado con Portal de Aplicaciones.
 */
@Composable
fun CoeBrandLogo(
    modifier: Modifier = Modifier
) {
    val primaryBlue = MaterialTheme.colorScheme.primary
    val accentOrange = MaterialTheme.colorScheme.secondary
    val markContentColor = MaterialTheme.colorScheme.onSecondary

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.brand_name),
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp
            ),
            color = primaryBlue
        )
        Spacer(modifier = Modifier.width(BupasTheme.spacing.xs))
        CoeBrandMark(
            containerColor = accentOrange,
            emblemColor = markContentColor,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun CoeBrandMark(
    containerColor: Color = MaterialTheme.colorScheme.secondary,
    emblemColor: Color = MaterialTheme.colorScheme.onSecondary,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.ic_coexito_logo),
        contentDescription = stringResource(R.string.brand_name),
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(percent = 18))
    )
}

/**
 * Contenedor visual corporativo con fondo dividido (banda azul Coéxito superior + base blanca)
 * y tarjeta flotante centrada con el logotipo institucional, inspirado en Portal de Aplicaciones Coéxito.
 */
@Composable
fun CoeAuthSplitLayout(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    footerContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val heroHeight = maxHeight * HeroBlueHeightFraction

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            BupasTheme.extendedColors.primaryGradientEnd,
                            MaterialTheme.colorScheme.primary
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = BupasTheme.spacing.lg, vertical = BupasTheme.spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = AuthCardMaxWidth),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = BupasTheme.spacing.lg,
                            vertical = BupasTheme.spacing.xl
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)
                ) {
                    CoeBrandLogo()

                    Spacer(modifier = Modifier.height(BupasTheme.spacing.xs))

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(BupasTheme.spacing.sm))

                    content()
                }
            }

            if (footerContent != null) {
                Spacer(modifier = Modifier.height(BupasTheme.spacing.lg))
                Box(modifier = Modifier.widthIn(max = AuthCardMaxWidth)) {
                    footerContent()
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CoeAuthSplitLayoutPreview() {
    BupasTheme {
        CoeAuthSplitLayout(
            title = "BUPAS Móvil",
            subtitle = "Coéxito Logística Reversiva • Conductor"
        ) {
            BupasTextField(
                value = "",
                onValueChange = {},
                label = "Usuario",
                isRequired = true
            )
            BupasPrimaryButton(
                text = "Iniciar Sesión",
                onClick = {}
            )
        }
    }
}
