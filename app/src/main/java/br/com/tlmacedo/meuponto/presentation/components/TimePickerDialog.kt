// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/TimePickerDialog.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.time.LocalTime

/**
 * Dialog para seleção de horário.
 *
 * Permite ao usuário selecionar um horário específico
 * para registro de ponto manual.
 *
 * @param titulo Título do dialog
 * @param horaInicial Hora inicial selecionada
 * @param onConfirm Callback com o horário selecionado
 * @param onDismiss Callback para fechar o dialog
 *
 * @author Thiago
 * @since 1.0.0
 */
@Composable
fun TimePickerDialog(
    titulo: String,
    horaInicial: LocalTime = LocalTime.now(),
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    var horaSelecionada by remember(horaInicial) {
        mutableStateOf(
            horaInicial.withSecond(0).withNano(0)
        )
    }
    var horaTexto by remember(horaInicial) { mutableStateOf(formatarHoraDigitada(horaSelecionada)) }
    var erro by remember { mutableStateOf<String?>(null) }

    fun atualizarHora(hora: LocalTime) {
        horaSelecionada = hora
        horaTexto = formatarHoraDigitada(hora)
        erro = null
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            atualizarHora(
                                ajustarHoraPorMinuto(
                                    parseHoraDigitada(horaTexto) ?: horaSelecionada,
                                    -1
                                )
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Diminuir 1 minuto"
                        )
                    }

                    OutlinedTextField(
                        value = horaTexto,
                        onValueChange = { novoValor ->
                            horaTexto = filtrarEntradaHora(novoValor)
                            erro = null
                            parseHoraDigitada(horaTexto)?.let { horaSelecionada = it }
                        },
                        label = { Text("HH:mm") },
                        isError = erro != null,
                        supportingText = erro?.let { mensagem -> { Text(mensagem) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.displaySmall.copy(
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            atualizarHora(
                                ajustarHoraPorMinuto(
                                    parseHoraDigitada(horaTexto) ?: horaSelecionada,
                                    1
                                )
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Aumentar 1 minuto"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            val hora = parseHoraDigitada(horaTexto)
                            if (hora == null) {
                                erro = "Informe um horário válido"
                            } else {
                                onConfirm(hora)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Confirmar")
                    }
                }
            }
        }
    }
}

internal fun formatarHoraDigitada(hora: LocalTime): String =
    "%02d:%02d".format(hora.hour, hora.minute)

internal fun ajustarHoraPorMinuto(hora: LocalTime, deltaMinutos: Long): LocalTime =
    hora.withSecond(0).withNano(0).plusMinutes(deltaMinutos)

internal fun parseHoraDigitada(valor: String): LocalTime? {
    val texto = valor.trim()
    if (texto.isBlank()) return null

    val partes = if (texto.contains(":")) {
        val split = texto.split(":")
        if (split.size != 2) return null
        val hora = split[0]
        val minuto = split[1]
        if (hora.length !in 1..2 || minuto.length != 2) return null
        listOf(hora, minuto)
    } else {
        val digitos = texto.filter(Char::isDigit)
        when (digitos.length) {
            3 -> listOf(digitos.take(1), digitos.takeLast(2))
            4 -> listOf(digitos.take(2), digitos.takeLast(2))
            else -> return null
        }
    }

    val hora = partes[0].toIntOrNull() ?: return null
    val minuto = partes[1].toIntOrNull() ?: return null
    if (hora !in 0..23 || minuto !in 0..59) return null

    return LocalTime.of(hora, minuto)
}

internal fun filtrarEntradaHora(valor: String): String {
    val filtrado = valor.filter { it.isDigit() || it == ':' }
    return if (filtrado.contains(":")) {
        filtrado.take(5)
    } else {
        filtrado.take(4)
    }
}
