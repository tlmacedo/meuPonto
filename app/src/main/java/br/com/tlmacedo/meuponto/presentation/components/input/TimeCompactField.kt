// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/input/TimeCompactField.kt
package br.com.tlmacedo.meuponto.presentation.components.input

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

internal data class TimeSegmentInputResult(
    val segmentText: String,
    val overflowText: String = "",
    val shouldComplete: Boolean = false,
)

/**
 * Campo compacto no formato HH:mm.
 *
 * Pode representar:
 * - horário do dia, com hora de 00 a 23;
 * - duração, com hora de 0 a maxHora.
 */
@Composable
fun TimeCompactField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    maxHora: Int = 23,
    maxDigitosHora: Int = 2,
    maxMinuto: Int = 59,
    onHoraFocused: () -> Unit = {},
    onMinutoFocused: () -> Unit = {},
    onFocusCleared: () -> Unit = {},
    // Permite ao chamador (ex.: botão "Confirmar" de um diálogo) obter, de forma
    // síncrona, a interpretação já arredondada (dígito único -> "0X"/"X0") do que
    // está digitado no momento, sem depender do usuário tirar o foco do campo.
    //
    // Isso existe porque o arredondamento de dígito único só ocorre normalmente
    // quando o campo perde o foco de verdade (ver onFocusChanged em
    // TimeSegmentField), e esse evento está atrelado à animação de fechamento do
    // teclado do sistema — em teste real chegou a levar quase 700ms. Um botão de
    // ação (Confirmar) que dependesse de esperar esse evento introduziria uma
    // demora perceptível e variável por aparelho/IME.
    aoValorEfetivoDisponivel: ((() -> String) -> Unit)? = null
) {
    val horaRequester = remember { FocusRequester() }
    val minutoRequester = remember { FocusRequester() }

    val (horaInicial, minutoInicial) = remember(value) { splitTime(value) }

    var hora by rememberSaveable { mutableStateOf(horaInicial) }
    var minuto by rememberSaveable { mutableStateOf(minutoInicial) }
    var selecionarMinutoAoFocar by rememberSaveable { mutableStateOf(true) }
    var horaEstaFocada by rememberSaveable { mutableStateOf(false) }
    var minutoEstaFocado by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(value) {
        val (novaHora, novoMinuto) = splitTime(value)

        if (novaHora != hora) {
            hora = novaHora
        }

        if (novoMinuto != minuto) {
            minuto = novoMinuto
        }
    }

    LaunchedEffect(hora, minuto, maxHora, maxMinuto, maxDigitosHora, horaEstaFocada) {
        when {
            hora.isEmpty() && minuto.isEmpty() -> {
                onValueChange("")
            }

            devePublicarTempoCompacto(
                hora = hora,
                minuto = minuto,
                maxHora = maxHora,
                maxMinuto = maxMinuto,
                maxDigitosHora = maxDigitosHora,
                horaEstaFocada = horaEstaFocada
            ) -> {
                onValueChange(formatarTempoCompacto(hora, minuto, maxHora, maxMinuto))
            }
        }
    }

    // Atualiza a referência a cada recomposição para sempre refletir o hora/minuto
    // mais recentes (mesmo enquanto o campo ainda está focado com um dígito único
    // pendente). Ver comentário do parâmetro para o motivo de não usar o
    // mecanismo normal de perda de foco aqui.
    if (aoValorEfetivoDisponivel != null) {
        SideEffect {
            aoValorEfetivoDisponivel {
                formatarTempoCompacto(hora, minuto, maxHora, maxMinuto)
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
            placeholder = maxHora.toString().padStart(2, '0'),
            enabled = enabled,
            isError = isError,
            maxValue = maxHora,
            maxDigits = maxDigitosHora,
            focusRequester = horaRequester,
            onFocused = {
                horaEstaFocada = true
                minutoEstaFocado = false
                onHoraFocused()
            },
            onFocusLost = {
                horaEstaFocada = false
                onFocusCleared()
            },
            onValueChange = { novoValor ->
                hora = novoValor
            },
            onOverflowChange = { overflow ->
                minuto = overflow
                selecionarMinutoAoFocar = overflow.isEmpty()
            },
            supportsFourDigitShortcut = maxDigitosHora == 2,
            overflowMaxValue = maxMinuto,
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
            placeholder = maxMinuto.toString().padStart(2, '0'),
            enabled = enabled,
            isError = isError,
            maxValue = maxMinuto,
            maxDigits = 2,
            focusRequester = minutoRequester,
            onFocused = {
                minutoEstaFocado = true
                horaEstaFocada = false
                onMinutoFocused()
            },
            onFocusLost = {
                minutoEstaFocado = false
                onFocusCleared()
            },
            onValueChange = { novoValor ->
                minuto = novoValor
            },
            selectAllOnProgrammaticFocus = selecionarMinutoAoFocar,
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
    isError: Boolean = false,
    onHoraFocused: () -> Unit = {},
    onMinutoFocused: () -> Unit = {},
    onFocusCleared: () -> Unit = {}
) {
    TimeCompactField(
        value = value?.let { "%02d:%02d".format(it.hour, it.minute) }.orEmpty(),
        onValueChange = { texto ->
            onValueChange(texto.takeIf { it.isNotBlank() }?.let(LocalTime::parse))
        },
        modifier = modifier,
        enabled = enabled,
        isError = isError,
        maxHora = 23,
        maxDigitosHora = 2,
        maxMinuto = 59,
        onHoraFocused = onHoraFocused,
        onMinutoFocused = onMinutoFocused,
        onFocusCleared = onFocusCleared
    )
}

@Composable
private fun TimeSegmentField(
    value: String,
    placeholder: String,
    enabled: Boolean,
    isError: Boolean,
    maxValue: Int,
    maxDigits: Int,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onFocusLost: () -> Unit,
    onValueChange: (String) -> Unit,
    onOverflowChange: (String) -> Unit = {},
    supportsFourDigitShortcut: Boolean = false,
    overflowMaxValue: Int = 59,
    selectAllOnProgrammaticFocus: Boolean = true,
    onCompleted: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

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

    fun solicitarFocoDoCampo() {
        if (!enabled) return

        onFocused()
        focusRequester.requestFocus()
        keyboardController?.show()

        internalValue = internalValue.copy(
            selection = TextRange(0, internalValue.text.length)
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

    val larguraCampo = if (maxDigits > 2) 92.dp else 78.dp

    Box(
        modifier = Modifier
            .width(larguraCampo)
            .widthIn(min = if (maxDigits > 2) 86.dp else 72.dp)
            .height(68.dp)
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
                role = Role.Button,
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                solicitarFocoDoCampo()
            },
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = internalValue,
            onValueChange = { incoming ->
                val resultado = normalizarSegmentoDigitado(
                    texto = incoming.text,
                    maxValue = maxValue,
                    maxDigits = maxDigits,
                    supportsFourDigitShortcut = supportsFourDigitShortcut,
                    overflowMaxValue = overflowMaxValue,
                )

                internalValue = TextFieldValue(
                    text = resultado.segmentText,
                    selection = TextRange(resultado.segmentText.length)
                )

                onValueChange(resultado.segmentText)
                if (resultado.overflowText.isNotEmpty()) {
                    onOverflowChange(resultado.overflowText)
                }

                if (resultado.shouldComplete) {
                    scope.launch {
                        delay(10)
                        onCompleted()
                    }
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
                .fillMaxWidth()
                .height(68.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused

                    if (focusState.isFocused) {
                        onFocused()
                        internalValue = internalValue.copy(
                            selection = if (selectAllOnProgrammaticFocus) {
                                TextRange(0, internalValue.text.length)
                            } else {
                                TextRange(internalValue.text.length)
                            }
                        )
                    } else {
                        onFocusLost()
                    }

                    if (!focusState.isFocused && internalValue.text.length == 1) {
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clickable(
                            role = Role.Button,
                            enabled = enabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            solicitarFocoDoCampo()
                        },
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

internal fun normalizarSegmentoDigitado(
    texto: String,
    maxValue: Int,
    maxDigits: Int,
    supportsFourDigitShortcut: Boolean = false,
    overflowMaxValue: Int = 59,
): TimeSegmentInputResult {
    val digitosBrutos = texto.filter(Char::isDigit)

    if (digitosBrutos.isBlank()) return TimeSegmentInputResult(segmentText = "")

    // Atalho: digitou tudo de uma vez (ex: 0830) ou digitou 3 dígitos (ex: 123)
    if (supportsFourDigitShortcut && digitosBrutos.length >= 3) {
        val totalDigits = digitosBrutos.length
        val hourDigits = if (totalDigits >= 4) 2 else 1
        
        val segmento = normalizarSegmentoCompleto(
            digitos = digitosBrutos.take(hourDigits),
            maxValue = maxValue,
            maxDigits = maxDigits,
        )
        val overflow = normalizarOverflowMinuto(
            digitos = digitosBrutos.drop(hourDigits).take(2),
            maxValue = overflowMaxValue,
        )
        return TimeSegmentInputResult(
            segmentText = segmento,
            overflowText = overflow,
            shouldComplete = true,
        )
    }

    val digitos = digitosBrutos.take(maxDigits)

    if (digitos.isBlank()) return TimeSegmentInputResult(segmentText = "")

    // Se já atingiu o máximo de dígitos, completa
    if (digitos.length == maxDigits) {
        return TimeSegmentInputResult(
            segmentText = normalizarSegmentoCompleto(
                digitos = digitos,
                maxValue = maxValue,
                maxDigits = maxDigits,
            ),
            shouldComplete = true,
        )
    }

    // Lógica para avanço "inteligente":
    // Se o primeiro dígito for tal que nenhuma combinação de 2 dígitos seria válida
    // Ex: horas (max 23) -> se digitar 3, 4, 5... já sabemos que é 03, 04, 05...
    if (maxDigits == 2 && digitos.length == 1) {
        val primeiroDigito = digitos[0].digitToInt()
        val limiteSuperiorPrimeiroDigito = maxValue / 10

        if (primeiroDigito > limiteSuperiorPrimeiroDigito) {
            return TimeSegmentInputResult(
                segmentText = digitos.padStart(2, '0'),
                shouldComplete = true
            )
        }
    }

    return TimeSegmentInputResult(segmentText = digitos)
}

private fun normalizarSegmentoCompleto(
    digitos: String,
    maxValue: Int,
    maxDigits: Int,
): String {
    val valor = digitos.toIntOrNull() ?: return ""

    return valor
        .coerceIn(0, maxValue)
        .toString()
        .padStart(maxDigits.coerceAtMost(2), '0')
}

private fun normalizarOverflowMinuto(
    digitos: String,
    maxValue: Int,
): String {
    if (digitos.isBlank()) return ""
    if (digitos.length < 2) return digitos

    val valor = digitos.toIntOrNull() ?: return ""
    return valor
        .coerceIn(0, maxValue)
        .toString()
        .padStart(2, '0')
}

private fun formatarTempoCompacto(
    hora: String,
    minuto: String,
    maxHora: Int,
    maxMinuto: Int
): String {
    val horaFormatada = hora.toIntOrNull()
        ?.coerceIn(0, maxHora)
        ?.toString()
        ?.padStart(2, '0')
        ?: hora

    val minutoFormatado = minuto.toIntOrNull()
        ?.coerceIn(0, maxMinuto)
        ?.toString()
        ?.padStart(2, '0')
        ?: minuto

    return "$horaFormatada:$minutoFormatado"
}

private fun splitTime(value: String): Pair<String, String> {
    val partes = value.trim().split(":")
    if (partes.size != 2) return "" to ""

    val hora = partes[0].filter(Char::isDigit)
    val minuto = partes[1].filter(Char::isDigit).take(2)

    return hora to minuto
}

internal fun devePublicarTempoCompacto(
    hora: String,
    minuto: String,
    maxHora: Int,
    maxMinuto: Int,
    maxDigitosHora: Int,
    horaEstaFocada: Boolean
): Boolean {
    if (hora.isBlank() || minuto.length != 2) return false

    if (!isValidTime(
            hour = hora,
            minute = minuto,
            maxHour = maxHora,
            maxMinute = maxMinuto
        )
    ) {
        return false
    }

    /*
     * Enquanto o campo de hora está focado, não publicamos uma hora parcial.
     *
     * Sem essa proteção, ao tentar digitar 10, 11, 12 etc., o primeiro dígito
     * "1" era imediatamente normalizado para "01" porque o minuto já estava
     * preenchido. Isso reconstruía o estado externo e impedia a digitação
     * confortável de horários com dois dígitos.
     *
     * Horário: hora 0..23, minuto 0..59.
     * Duração: hora 0..999, minuto 0..59.
     */
    return !horaEstaFocada || hora.length >= maxDigitosHora
}

private fun isValidTime(
    hour: String,
    minute: String,
    maxHour: Int,
    maxMinute: Int
): Boolean {
    val h = hour.toIntOrNull()
    val m = minute.toIntOrNull()

    return h != null && m != null && h in 0..maxHour && m in 0..maxMinute
}
