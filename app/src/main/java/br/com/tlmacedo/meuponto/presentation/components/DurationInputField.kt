// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/DurationInputField.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Unidade de incremento/decremento para duração.
 */
enum class DurationUnit(val minutes: Int, val label: String) {
    MINUTE_1(1, "1min"),
    MINUTE_5(5, "5min"),
    MINUTE_15(15, "15min"),
    MINUTE_30(30, "30min"),
    HOUR_1(60, "1h")
}

/**
 * Campo de entrada de duração com suporte a:
 * - Digitação direta no formato HH:MM
 * - Incremento/decremento por botões + e - (com long-press para repetição)
 * - Unidade configurável (1min, 5min, 15min, 30min, 1h)
 *
 * @param totalMinutos Valor atual em minutos
 * @param onValueChange Callback quando o valor muda (retorna minutos totais)
 * @param modifier Modificador do componente
 * @param label Label do campo
 * @param minValue Valor mínimo em minutos (default: 0)
 * @param maxValue Valor máximo em minutos (default: 24h = 1440)
 * @param enabled Se o campo está habilitado
 * @param showUnitSelector Se deve mostrar o seletor de unidade
 *
 * @author Thiago
 * @since 6.0.0
 * @updated 7.0.0 - Modernização visual + long-press + correção de bug
 */
@Composable
fun DurationInputField(
    totalMinutos: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    minValue: Int = 0,
    maxValue: Int = 1440,
    enabled: Boolean = true,
    showUnitSelector: Boolean = true
) {
    var unit by remember { mutableStateOf(DurationUnit.MINUTE_15) }
    var textValue by remember(totalMinutos) {
        mutableStateOf(formatMinutesToHHMM(totalMinutos))
    }
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        label = "borderColor"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.dp else 1.dp,
        label = "borderWidth"
    )

    Column(modifier = modifier) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Botão diminuir com long-press
            RepeatableIconButton(
                onClick = {
                    val newValue = (totalMinutos - unit.minutes).coerceIn(minValue, maxValue)
                    onValueChange(newValue)
                },
                enabled = enabled && totalMinutos > minValue,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Diminuir ${unit.label}",
                    modifier = Modifier.size(22.dp)
                )
            }

            // Campo de texto central
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (enabled)
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                else
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .padding(horizontal = 10.dp)
                    .shadow(
                        elevation = if (isFocused) 4.dp else 0.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                    .border(borderWidth, borderColor, RoundedCornerShape(16.dp))
            ) {
                BasicTextField(
                    value = textValue,
                    onValueChange = { newText ->
                        val filtered = newText.filter { it.isDigit() }
                        textValue = when {
                            filtered.length <= 2 -> filtered
                            filtered.length <= 4 -> {
                                val hours = filtered.take(2)
                                val mins = filtered.drop(2)
                                "$hours:$mins"
                            }
                            else -> textValue
                        }
                        parseHHMMToMinutes(textValue)?.let { minutes ->
                            val clamped = minutes.coerceIn(minValue, maxValue)
                            if (clamped != totalMinutos) onValueChange(clamped)
                        }
                    },
                    enabled = enabled,
                    textStyle = LocalTextStyle.current.copy(
                        textAlign = TextAlign.Center,
                        color = if (enabled) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        fontSize = MaterialTheme.typography.headlineSmall.fontSize,
                        fontWeight = FontWeight.Bold
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .onFocusChanged { focusState ->
                            isFocused = focusState.isFocused
                            if (!focusState.isFocused) {
                                textValue = formatMinutesToHHMM(totalMinutos)
                            }
                        },
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (textValue.isEmpty()) {
                                Text(
                                    text = "00:00",
                                    style = LocalTextStyle.current.copy(
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        fontSize = MaterialTheme.typography.headlineSmall.fontSize
                                    )
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            // Botão aumentar com long-press
            RepeatableIconButton(
                onClick = {
                    val newValue = (totalMinutos + unit.minutes).coerceIn(minValue, maxValue)
                    onValueChange(newValue)
                },
                enabled = enabled && totalMinutos < maxValue,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Aumentar ${unit.label}",
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Chips de unidade
        if (showUnitSelector) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DurationUnit.entries.forEach { durationUnit ->
                    val isSelected = durationUnit == unit
                    val chipBg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        label = "chipBg"
                    )
                    val chipContent by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "chipContent"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .background(chipBg, RoundedCornerShape(8.dp))
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .then(
                                if (enabled) Modifier.pointerInput(durationUnit) {
                                    detectTapGestures { unit = durationUnit }
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = durationUnit.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = chipContent
                        )
                    }
                }
            }
        }

        // Texto legível do valor
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = formatMinutesToReadable(totalMinutos),
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Botão circular com suporte a long-press para repetição contínua.
 */
@Composable
private fun RepeatableIconButton(
    onClick: () -> Unit,
    enabled: Boolean,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            delay(400L) // Espera inicial antes de repetir
            while (isPressed) {
                currentOnClick()
                delay(100L) // Intervalo entre repetições
            }
        }
    }

    val elevation by animateDpAsState(
        targetValue = if (isPressed && enabled) 6.dp else 2.dp,
        animationSpec = spring(),
        label = "elevation"
    )

    Box(
        modifier = Modifier
            .size(52.dp)
            .shadow(elevation, CircleShape,
                ambientColor = containerColor.copy(alpha = 0.3f),
                spotColor = containerColor.copy(alpha = 0.4f))
            .background(
                brush = Brush.radialGradient(
                    listOf(
                        if (enabled) containerColor else containerColor.copy(alpha = 0.3f),
                        if (enabled) containerColor.copy(alpha = 0.85f)
                        else containerColor.copy(alpha = 0.2f)
                    )
                ),
                shape = CircleShape
            )
            .then(
                if (enabled) Modifier.pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            currentOnClick()
                            tryAwaitRelease()
                            isPressed = false
                        }
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val tint = if (enabled) contentColor else contentColor.copy(alpha = 0.38f)
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides tint
        ) {
            content()
        }
    }
}

private fun formatMinutesToHHMM(minutes: Int): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return "%02d:%02d".format(hours, mins)
}

private fun parseHHMMToMinutes(text: String): Int? {
    return try {
        when {
            text.contains(":") -> {
                val parts = text.split(":")
                val hours = parts.getOrNull(0)?.toIntOrNull() ?: 0
                val minutes = parts.getOrNull(1)?.toIntOrNull() ?: 0
                if (hours in 0..23 && minutes in 0..59) hours * 60 + minutes else null
            }
            text.length <= 2 -> {
                val value = text.toIntOrNull() ?: 0
                if (value <= 23) value * 60 else null
            }
            else -> null
        }
    } catch (e: Exception) {
        null
    }
}

private fun formatMinutesToReadable(minutes: Int): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return when {
        hours == 0 && mins == 0 -> "0 minutos"
        hours == 0 -> "$mins minuto${if (mins != 1) "s" else ""}"
        mins == 0 -> "$hours hora${if (hours != 1) "s" else ""}"
        else -> "$hours hora${if (hours != 1) "s" else ""} e $mins minuto${if (mins != 1) "s" else ""}"
    }
}

// ══════════════════════════════════════════════════════════════════════
// PREVIEW
// ══════════════════════════════════════════════════════════════════════

@Preview(showBackground = true)
@Composable
private fun DurationInputFieldPreview() {
    var value by remember { mutableStateOf(90) }
    MaterialTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            DurationInputField(
                totalMinutos = value,
                onValueChange = { value = it },
                label = "Tempo de declaração",
                showUnitSelector = true
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DurationInputFieldDisabledPreview() {
    MaterialTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            DurationInputField(
                totalMinutos = 120,
                onValueChange = {},
                label = "Tempo de abono (automático)",
                enabled = false
            )
        }
    }
}
