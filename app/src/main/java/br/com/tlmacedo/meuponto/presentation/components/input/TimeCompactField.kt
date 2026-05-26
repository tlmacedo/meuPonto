// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/input/TimeCompactField.kt
package br.com.tlmacedo.meuponto.presentation.components.input

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime

private val TextFieldValueSaver = listSaver<TextFieldValue, Any>(
    save = {
        listOf(
            it.text,
            it.selection.start,
            it.selection.end
        )
    },
    restore = {
        TextFieldValue(
            text = it[0] as String,
            selection = TextRange(
                start = it[1] as Int,
                end = it[2] as Int
            )
        )
    }
)

/**
 * Componente compacto de horário no formato HH:mm.
 *
 * Regras de UX:
 * - exibe dois campos independentes, HH e MM;
 * - cada campo aceita no máximo dois dígitos;
 * - hora valida de 00 a 23;
 * - minuto valida de 00 a 59;
 * - ao tocar/focar, seleciona todo o texto do campo;
 * - ao digitar dois dígitos na hora, move o foco para minutos.
 */
@Composable
fun TimeCompactField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false
) {
    val horaRequester = remember { FocusRequester() }
    val minutoRequester = remember { FocusRequester() }

    val (horaInicial, minutoInicial) = remember(value) { splitTime(value) }

    var hora by rememberSaveable { mutableStateOf(horaInicial) }
    var minuto by rememberSaveable { mutableStateOf(minutoInicial) }

    LaunchedEffect(value) {
        val (novaHora, novoMinuto) = splitTime(value)

        if (novaHora != hora) {
            hora = novaHora
        }

        if (novoMinuto != minuto) {
            minuto = novoMinuto
        }
    }

    LaunchedEffect(hora, minuto) {
        when {
            hora.isEmpty() && minuto.isEmpty() -> {
                onValueChange("")
            }

            hora.length == 2 && minuto.length == 2 && isValidTime(hora, minuto) -> {
                onValueChange("${hora.padStart(2, '0')}:${minuto.padStart(2, '0')}")
            }
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TimeSegmentField(
            value = hora,
            placeholder = "23",
            enabled = enabled,
            isError = isError,
            focusRequester = horaRequester,
            onValueChange = { novoValor ->
                if (novoValor.isEmpty() || isPotentialHour(novoValor)) {
                    hora = novoValor
                }
            },
            onCompleted = {
                minutoRequester.requestFocus()
            }
        )

        Text(
            text = ":",
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp
            ),
            color = if (isError) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )

        TimeSegmentField(
            value = minuto,
            placeholder = "59",
            enabled = enabled,
            isError = isError,
            focusRequester = minutoRequester,
            onValueChange = { novoValor ->
                if (novoValor.isEmpty() || isPotentialMinute(novoValor)) {
                    minuto = novoValor
                }
            },
            onCompleted = {}
        )
    }
}

/**
 * Sobrecarga tipada para telas que trabalham diretamente com LocalTime.
 */
@Composable
fun TimeCompactField(
    value: LocalTime?,
    onValueChange: (LocalTime?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false
) {
    TimeCompactField(
        value = value?.let { "%02d:%02d".format(it.hour, it.minute) }.orEmpty(),
        onValueChange = { texto ->
            onValueChange(texto.takeIf { it.isNotBlank() }?.let(LocalTime::parse))
        },
        modifier = modifier,
        enabled = enabled,
        isError = isError
    )
}

@Composable
private fun TimeSegmentField(
    value: String,
    placeholder: String,
    enabled: Boolean,
    isError: Boolean,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit,
    onCompleted: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    var internalValue by rememberSaveable(
        value,
        stateSaver = TextFieldValueSaver
    ) {
        mutableStateOf(
            TextFieldValue(
                text = value,
                selection = TextRange(value.length)
            )
        )
    }

    LaunchedEffect(value) {
        if (internalValue.text != value) {
            internalValue = TextFieldValue(
                text = value,
                selection = TextRange(value.length)
            )
        }
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.error
            isFocused -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
        },
        label = "timeSegmentBorderColor"
    )

    val backgroundColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
            isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.14f)
        },
        label = "timeSegmentBackgroundColor"
    )

    Box(
        modifier = Modifier
            .width(78.dp)
            .widthIn(min = 72.dp)
            .defaultMinSize(minHeight = 68.dp)
            .border(
                width = 1.4.dp,
                color = borderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                focusRequester.requestFocus()
                internalValue = internalValue.copy(
                    selection = TextRange(0, internalValue.text.length)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = internalValue,
            onValueChange = { incoming ->
                val filtrado = incoming.text.filter(Char::isDigit).take(2)

                internalValue = TextFieldValue(
                    text = filtrado,
                    selection = TextRange(filtrado.length)
                )

                onValueChange(filtrado)

                if (filtrado.length == 2) {
                    onCompleted()
                }
            },
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .focusRequester(focusRequester)
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused

                    if (focusState.isFocused) {
                        internalValue = internalValue.copy(
                            selection = TextRange(0, internalValue.text.length)
                        )
                    } else if (internalValue.text.length == 1) {
                        val padded = internalValue.text.padStart(2, '0')
                        internalValue = TextFieldValue(
                            text = padded,
                            selection = TextRange(padded.length)
                        )
                        onValueChange(padded)
                    }
                },
            decorationBox = { innerTextField ->
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    if (internalValue.text.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                            textAlign = TextAlign.Center
                        )
                    }

                    innerTextField()
                }
            }
        )
    }
}

private fun splitTime(value: String): Pair<String, String> {
    val partes = value.trim().split(":")
    if (partes.size != 2) return "" to ""

    val hora = partes[0].filter(Char::isDigit).take(2)
    val minuto = partes[1].filter(Char::isDigit).take(2)

    return hora to minuto
}

private fun isValidTime(hour: String, minute: String): Boolean {
    val h = hour.toIntOrNull()
    val m = minute.toIntOrNull()

    return h != null && m != null && h in 0..23 && m in 0..59
}

private fun isPotentialHour(text: String): Boolean {
    if (text.isBlank()) return true

    val value = text.toIntOrNull() ?: return false

    return when (text.length) {
        1 -> value in 0..9
        2 -> value in 0..23
        else -> false
    }
}

private fun isPotentialMinute(text: String): Boolean {
    if (text.isBlank()) return true

    val value = text.toIntOrNull() ?: return false

    return when (text.length) {
        1 -> value in 0..9
        2 -> value in 0..59
        else -> false
    }
}
