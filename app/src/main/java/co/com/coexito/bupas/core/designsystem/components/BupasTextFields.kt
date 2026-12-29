package co.com.coexito.bupas.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.R
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import java.util.Locale

private val CoeInputMinHeight = 56.dp

/**
 * Campo de texto Outlined estilo `coe-ui-kit` (`.coe-input`):
 * radio de 8.dp (`shapes.small`), altura mínima móvil de 56.dp, fondo blanco,
 * borde primario en foco, rojo en error, verde opcional en `isValid` y texto de error alineado a la izquierda.
 */
@Composable
fun BupasTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isRequired: Boolean = false,
    isError: Boolean = false,
    isValid: Boolean = false,
    errorMessage: String? = null,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val showError = isError || !errorMessage.isNullOrBlank()
    val displayLabel = if (isRequired) "$label *" else label
    var internalText by remember { mutableStateOf(value) }
    var lastEmittedText by remember { mutableStateOf(value) }
    if (!value.equals(lastEmittedText, ignoreCase = true) && !value.equals(internalText, ignoreCase = true)) {
        internalText = value
        lastEmittedText = value
    } else if (value.isEmpty() && internalText.isNotEmpty()) {
        internalText = ""
        lastEmittedText = ""
    }
    val visualTransform = remember(value, internalText) {
        if (value.isNotEmpty() && value == internalText.uppercase() && value != internalText) {
            VisualTransformation { annotated ->
                TransformedText(AnnotatedString(annotated.text.uppercase()), OffsetMapping.Identity)
            }
        } else {
            VisualTransformation.None
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = internalText,
            onValueChange = { nextText ->
                internalText = nextText
                lastEmittedText = nextText
                onValueChange(nextText)
            },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CoeInputMinHeight),
            label = {
                Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            placeholder = placeholder?.let {
                { Text(text = it, style = MaterialTheme.typography.bodyLarge) }
            },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            isError = showError,
            readOnly = readOnly,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = MaterialTheme.shapes.small,
            visualTransformation = visualTransform,
            keyboardOptions = keyboardOptions,
            colors = coeOutlinedTextFieldColors(
                isValid = isValid && !showError,
                readOnly = readOnly
            )
        )
        AnimatedVisibility(
            visible = showError && !errorMessage.isNullOrBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            CoeInputErrorText(message = errorMessage.orEmpty())
        }
    }
}

/**
 * Campo de contraseña Outlined estilo `coe-ui-kit` (`.coe-input` / `coe-input-password`).
 */
@Composable
fun BupasPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isRequired: Boolean = true,
    isError: Boolean = false,
    isValid: Boolean = false,
    errorMessage: String? = null,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val showError = isError || !errorMessage.isNullOrBlank()
    val displayLabel = if (isRequired) "$label *" else label
    var internalText by remember { mutableStateOf(value) }
    var lastEmittedText by remember { mutableStateOf(value) }
    if (value != lastEmittedText && value != internalText) {
        internalText = value
        lastEmittedText = value
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = internalText,
            onValueChange = { nextText ->
                internalText = nextText
                lastEmittedText = nextText
                onValueChange(nextText)
            },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CoeInputMinHeight),
            label = {
                Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = leadingIcon,
            isError = showError,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = MaterialTheme.shapes.small,
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Default.VisibilityOff
                        } else {
                            Icons.Default.Visibility
                        },
                        contentDescription = if (passwordVisible) {
                            stringResource(R.string.cd_hide_password)
                        } else {
                            stringResource(R.string.cd_show_password)
                        }
                    )
                }
            },
            colors = coeOutlinedTextFieldColors(isValid = isValid && !showError)
        )
        AnimatedVisibility(
            visible = showError && !errorMessage.isNullOrBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            CoeInputErrorText(message = errorMessage.orEmpty())
        }
    }
}

/**
 * Campo reutilizable para Código de Verificación 2FA de 6 dígitos en 6 casillas individuales (HU-001).
 */
@Composable
fun BupasOtpField(
    code: String,
    onCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    remainingSeconds: Int = 180,
    isError: Boolean = false,
    errorMessage: String? = null,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val showError = isError || !errorMessage.isNullOrBlank()
    val focusRequesters = remember { List(OTP_LENGTH) { FocusRequester() } }
    val digits = remember(code) { code.filter { it.isDigit() }.take(OTP_LENGTH) }
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timerText = String.format(Locale.US, "%02d:%02d", minutes, seconds)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm)
    ) {
        Text(
            text = stringResource(R.string.label_otp_code),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(OTP_LENGTH) { index ->
                val charAtIndex = digits.getOrNull(index)?.toString().orEmpty()
                OtpDigitBox(
                    digit = charAtIndex,
                    enabled = enabled,
                    isError = showError,
                    focusRequester = focusRequesters[index],
                    imeAction = if (index == OTP_LENGTH - 1) ImeAction.Done else ImeAction.Next,
                    modifier = Modifier.weight(1f),
                    onValueChange = { incoming ->
                        handleOtpCellChange(
                            index = index,
                            incoming = incoming,
                            currentDigits = digits,
                            focusRequesters = focusRequesters,
                            onCodeChange = onCodeChange
                        )
                    },
                    onBackspaceWhenEmpty = {
                        if (index > 0) {
                            val updated = updateDigitAt(digits, index - 1, "")
                            onCodeChange(updated)
                            focusRequesters[index - 1].requestFocus()
                        }
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showError && !errorMessage.isNullOrBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = stringResource(R.string.otp_validity, timerText),
            style = MaterialTheme.typography.bodySmall,
            color = if (remainingSeconds <= 0) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun OtpDigitBox(
    digit: String,
    enabled: Boolean,
    isError: Boolean,
    focusRequester: FocusRequester,
    imeAction: ImeAction,
    onValueChange: (String) -> Unit,
    onBackspaceWhenEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> MaterialTheme.colorScheme.error
        isFocused -> MaterialTheme.colorScheme.primary
        else -> BupasTheme.extendedColors.borderDisabled
    }
    val borderWidth = if (isFocused || isError) 1.5.dp else 1.dp

    BasicTextField(
        value = digit,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
            textAlign = TextAlign.Center
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = imeAction
        ),
        modifier = modifier
            .height(54.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown &&
                    keyEvent.key == Key.Backspace &&
                    digit.isEmpty()
                ) {
                    onBackspaceWhenEmpty()
                    true
                } else {
                    false
                }
            },
        decorationBox = { innerTextField ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .border(
                        width = borderWidth,
                        color = borderColor,
                        shape = RoundedCornerShape(10.dp)
                    )
            ) {
                innerTextField()
            }
        }
    )
}

private fun handleOtpCellChange(
    index: Int,
    incoming: String,
    currentDigits: String,
    focusRequesters: List<FocusRequester>,
    onCodeChange: (String) -> Unit
) {
    val cleanIncoming = incoming.filter { it.isDigit() }
    if (cleanIncoming.isEmpty()) {
        onCodeChange(updateDigitAt(currentDigits, index, ""))
        return
    }
    if (cleanIncoming.length > 1) {
        val pasted = cleanIncoming.take(OTP_LENGTH)
        onCodeChange(pasted)
        val targetIndex = (pasted.length - 1).coerceIn(0, OTP_LENGTH - 1)
        focusRequesters[targetIndex].requestFocus()
        return
    }
    val updated = updateDigitAt(currentDigits, index, cleanIncoming)
    onCodeChange(updated)
    if (index < OTP_LENGTH - 1) {
        focusRequesters[index + 1].requestFocus()
    }
}

private fun updateDigitAt(currentDigits: String, index: Int, replacement: String): String {
    val chars = MutableList(OTP_LENGTH) { idx -> currentDigits.getOrNull(idx) ?: ' ' }
    chars[index] = replacement.firstOrNull() ?: ' '
    return chars.joinToString("").trimEnd().filter { it.isDigit() }.take(OTP_LENGTH)
}

private const val OTP_LENGTH = 6

/**
 * Control numérico especializado para capturar "Cantidad Acta" por artículo BUPAS en campo (HU-006).
 * Rechaza valores negativos o decimales sin recortar signos (`-`, `.`, `,`), propagando la entrada
 * cruda cuando se provee [onRawQuantityChange] y mostrando estado visual de error en rojo (R2.3).
 */
@Composable
fun BupasQuantityActaField(
    quantityActa: Int?,
    onQuantityChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    onRawQuantityChange: ((String) -> Unit)? = null,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorMessage: String? = null
) {
    val showError = isError || !errorMessage.isNullOrBlank()
    var rawText by rememberSaveable(quantityActa) { mutableStateOf(quantityActa?.toString().orEmpty()) }
    val applyStep: (Int) -> Unit = { nextQty ->
        rawText = nextQty.toString()
        onRawQuantityChange?.invoke(rawText) ?: onQuantityChange(nextQty)
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)
        ) {
            if (!readOnly) {
                QuantityStepButton(
                    icon = Icons.Default.Remove,
                    contentDescription = stringResource(R.string.cd_decrease_quantity),
                    onClick = { applyStep(((quantityActa ?: 0) - 1).coerceAtLeast(0)) }
                )
            }
            OutlinedTextField(
                value = if (readOnly) quantityActa?.toString().orEmpty() else rawText,
                onValueChange = { raw ->
                    rawText = raw
                    handleQuantityTextInput(raw, onRawQuantityChange, onQuantityChange)
                },
                modifier = Modifier.width(88.dp),
                readOnly = readOnly,
                singleLine = true,
                isError = showError,
                placeholder = {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                },
                textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                shape = MaterialTheme.shapes.small,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = coeOutlinedTextFieldColors(isValid = false, readOnly = readOnly)
            )
            if (!readOnly) {
                QuantityStepButton(
                    icon = Icons.Default.Add,
                    contentDescription = stringResource(R.string.cd_increase_quantity),
                    onClick = { applyStep((quantityActa ?: 0) + 1) }
                )
            }
        }
        AnimatedVisibility(
            visible = showError && !errorMessage.isNullOrBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            CoeInputErrorText(message = errorMessage.orEmpty())
        }
    }
}

@Composable
private fun QuantityStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.defaultMinSize(
            minWidth = BupasTheme.spacing.minTouchTarget,
            minHeight = BupasTheme.spacing.minTouchTarget
        )
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

private fun handleQuantityTextInput(
    raw: String,
    onRawQuantityChange: ((String) -> Unit)?,
    onQuantityChange: (Int?) -> Unit
) {
    if (onRawQuantityChange != null) {
        onRawQuantityChange(raw)
        return
    }
    if (raw.isEmpty()) {
        onQuantityChange(null)
    } else if (raw.all { it.isDigit() }) {
        raw.toIntOrNull()?.let(onQuantityChange)
    }
}

@Composable
private fun CoeInputErrorText(message: String) {
    Text(
        text = message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = BupasTheme.spacing.xs)
    )
}

@Composable
private fun coeOutlinedTextFieldColors(
    isValid: Boolean,
    readOnly: Boolean = false
): TextFieldColors {
    val validBorderColor = BupasTheme.extendedColors.successAccent
    val containerColor = if (readOnly) {
        BupasTheme.extendedColors.readOnlySurface
    } else {
        MaterialTheme.colorScheme.surface
    }
    val unfocusedBorder = when {
        readOnly -> BupasTheme.extendedColors.borderDisabled
        isValid -> validBorderColor
        else -> MaterialTheme.colorScheme.outline
    }
    val focusedBorder = when {
        readOnly -> BupasTheme.extendedColors.borderDisabled
        isValid -> validBorderColor
        else -> MaterialTheme.colorScheme.primary
    }

    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = containerColor,
        unfocusedContainerColor = containerColor,
        disabledContainerColor = BupasTheme.extendedColors.readOnlySurface,
        errorContainerColor = containerColor,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        disabledTextColor = MaterialTheme.colorScheme.outline,
        focusedBorderColor = focusedBorder,
        unfocusedBorderColor = unfocusedBorder,
        disabledBorderColor = BupasTheme.extendedColors.borderDisabled,
        errorBorderColor = MaterialTheme.colorScheme.error,
        focusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledLabelColor = MaterialTheme.colorScheme.outline,
        errorLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedPlaceholderColor = MaterialTheme.colorScheme.outline,
        unfocusedPlaceholderColor = MaterialTheme.colorScheme.outline,
        cursorColor = MaterialTheme.colorScheme.primary,
        errorCursorColor = MaterialTheme.colorScheme.error,
        focusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedTrailingIconColor = MaterialTheme.colorScheme.outline,
        errorTrailingIconColor = MaterialTheme.colorScheme.error
    )
}

@Preview(showBackground = true)
@Composable
private fun BupasTextFieldsPreview() {
    BupasTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BupasTextField(
                value = "",
                onValueChange = {},
                label = "Usuario",
                isRequired = true,
                isError = true,
                errorMessage = "Campo requerido"
            )
            BupasTextField(
                value = "conductor.bupas",
                onValueChange = {},
                label = "Usuario válido",
                isValid = true
            )
            BupasPasswordField(
                value = "secret123",
                onValueChange = {},
                label = "Contraseña"
            )
            BupasOtpField(
                code = "123",
                onCodeChange = {},
                remainingSeconds = 0,
                isError = true,
                errorMessage = "El Código de verificación ha expirado"
            )
            BupasQuantityActaField(
                quantityActa = 12,
                onQuantityChange = {}
            )
        }
    }
}
