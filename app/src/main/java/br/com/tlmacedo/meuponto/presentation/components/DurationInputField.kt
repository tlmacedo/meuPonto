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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
 * Campo de entrada de duração com comportamento de "push de dígitos":
 *
 * - Digitar `1` → `00:01`
 * - Digitar `1` → `00:11`
 * - Digitar `5` → `01:15`
 *
 * Limitado a 4 dígitos (HH:MM). Minutos validados (0–59).
 * Não é horário — é um valor de tempo (horas e minutos).
 * Suporta incremento/decremento por botões + e - com long-press.
 *
 * @param totalMinutos Valor atual em minutos
 * @param onValueChange Callback quando o valor muda (retorna minutos totais)
 * @param modifier Modificador do componente
 * @param label Label do campo
 * @param minValue Valor mínimo em minutos (default: 0)
 * @param maxValue Valor máximo em minutos (default: 5940 = 99h)
 * @param enabled Se o campo está habilitado
 * @param showUnitSelector Se deve mostrar o seletor de unidade
 *
 * @author Thiago
 * @since 7.1.0
 */
@Composable
fun DurationInputField(
    totalMinutos: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    minValue: Int = 0,
    maxValue: Int = 5940, // 99h59min
    enabled: Boolean = true,
    showUnitSelector: Boolean = true
) {
    var unit by remember { mutableStateOf(DurationUnit.MINUTE_15) }

    // Buffer de 4 dígitos: [h1, h2, m1, m2] → exibe "h1h2:m1m2"
    var digits by remember(totalMinutos) {
        mutableStateOf(minutesToDigits(totalMinutos.coerceIn(0, maxValue)))
    }

    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // Texto exibido sempre no formato "HH:MM"
    val displayText = digitsToDisplay(digits)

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
                    val newTotal = (digitsToMinutes(digits) - unit.minutes)
                        .coerceIn(minValue, maxValue)
                    digits = minutesToDigits(newTotal)
                    onValueChange(newTotal)
                },
                enabled = enabled && digitsToMinutes(digits) > minValue,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Diminuir ${unit.label}",
                    modifier = Modifier.size(22.dp)
                )
            }

            // Campo de texto com digit-push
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
                    value = displayText,
                    onValueChange = { newText ->
                        if (!enabled) return@BasicTextField

                        val newDigitStr = newText.filter { it.isDigit() }
                        val oldDigitStr = displayText.filter { it.isDigit() }

                        when {
                            // Dígito digitado
                            newDigitStr.length > oldDigitStr.length -> {
                                val newDigit = newDigitStr.last().digitToInt()
                                val pushed = pushDigit(digits, newDigit, maxValue)
                                if (pushed != digits) {
                                    digits = pushed
                                    onValueChange(digitsToMinutes(pushed).coerceIn(minValue, maxValue))
                                }
                            }
                            // Backspace
                            newDigitStr.length < oldDigitStr.length -> {
                                val popped = popDigit(digits)
                                digits = popped
                                onValueChange(digitsToMinutes(popped).coerceIn(minValue, maxValue))
                            }
                        }
                    },
                    enabled = enabled,
                    textStyle = LocalTextStyle.current.copy(
                        textAlign = TextAlign.Center,
                        color = if (enabled) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        fontSize = MaterialTheme.typography.headlineSmall.fontSize,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum" // dígitos de largura fixa
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    singleLine = true,
                    cursorBrush = SolidColor(androidx.compose.ui.graphics.Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused },
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            innerTextField()
                        }
                    }
                )
            }

            // Botão aumentar com long-press
            RepeatableIconButton(
                onClick = {
                    val newTotal = (digitsToMinutes(digits) + unit.minutes)
                        .coerceIn(minValue, maxValue)
                    digits = minutesToDigits(newTotal)
                    onValueChange(newTotal)
                },
                enabled = enabled && digitsToMinutes(digits) < maxValue,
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

        // Texto legível
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = minutesToReadable(digitsToMinutes(digits)),
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

// ── Lógica de digit-push ──────────────────────────────────────────────────────

/**
 * Converte minutos totais em buffer de 4 dígitos [h1, h2, m1, m2].
 */
private fun minutesToDigits(minutes: Int): List<Int> {
    val h = (minutes / 60).coerceIn(0, 99)
    val m = minutes % 60
    return listOf(h / 10, h % 10, m / 10, m % 10)
}

/** Exibe o buffer como "HH:MM". */
private fun digitsToDisplay(d: List<Int>): String = "${d[0]}${d[1]}:${d[2]}${d[3]}"

/** Converte o buffer em minutos totais. */
private fun digitsToMinutes(d: List<Int>): Int = (d[0] * 10 + d[1]) * 60 + d[2] * 10 + d[3]

/**
 * Empurra um novo dígito pelo lado direito do buffer.
 *
 * Validações:
 * - Os dois últimos dígitos formam os minutos → devem resultar em 00–59.
 *   Equivale a verificar se o dígito atual em [3] seria o novo [2] (dezena dos minutos).
 *   A dezena dos minutos só pode ser 0–5, portanto d[3] ≥ 6 invalida o push.
 * - O total resultante não pode exceder maxValue.
 *
 * Retorna o buffer inalterado se o dígito for inválido.
 */
private fun pushDigit(d: List<Int>, n: Int, maxValue: Int): List<Int> {
    // d[3] virará a dezena dos minutos → deve ser 0–5
    if (d[3] >= 6) return d
    val novo = listOf(d[1], d[2], d[3], n)
    if (digitsToMinutes(novo) > maxValue) return d
    return novo
}

/**
 * Remove o último dígito (backspace), deslocando à direita com 0 no início.
 */
private fun popDigit(d: List<Int>): List<Int> = listOf(0, d[0], d[1], d[2])

// ── Formatação de texto legível ───────────────────────────────────────────────

private fun minutesToReadable(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 && m == 0 -> "0 minutos"
        h == 0 -> "$m minuto${if (m != 1) "s" else ""}"
        m == 0 -> "$h hora${if (h != 1) "s" else ""}"
        else -> "$h hora${if (h != 1) "s" else ""} e $m minuto${if (m != 1) "s" else ""}"
    }
}

// ── Botão circular com long-press ─────────────────────────────────────────────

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
            delay(400L)
            while (isPressed) {
                currentOnClick()
                delay(100L)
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
            .shadow(
                elevation, CircleShape,
                ambientColor = containerColor.copy(alpha = 0.3f),
                spotColor = containerColor.copy(alpha = 0.4f)
            )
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

// ── Previews ──────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
private fun DurationInputFieldPreview() {
    var value by remember { mutableStateOf(75) } // 01:15
    MaterialTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            DurationInputField(
                totalMinutos = value,
                onValueChange = { value = it },
                label = "Tempo de declaração"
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
