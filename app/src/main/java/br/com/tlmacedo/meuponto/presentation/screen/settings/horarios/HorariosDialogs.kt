// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/horarios/HorariosDialogs.kt

package br.com.tlmacedo.meuponto.presentation.screen.settings.horarios

import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.util.ajustarUltimaSaida
import br.com.tlmacedo.meuponto.domain.util.calcularCargaMinutos
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.UnitStepperSlider
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.safeDialogBounds
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val FORMATTER_HORA = DateTimeFormatter.ofPattern("HH:mm")

private fun formatarMinutos(minutos: Int): String {
    if (minutos == 0) return "0 min"
    val h = minutos / 60
    val m = minutos % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}min"
        h > 0 -> "${h}h"
        else -> "${m}min"
    }
}

@Composable
fun EditarHorarioDialog(
    horario: HorarioDiaSemana,
    isSaving: Boolean,
    versaoJornada: VersaoJornada?,
    onSalvar: (HorarioDiaSemana) -> Unit,
    onDismiss: () -> Unit
) {
    val pontosIniciais = remember(horario) { horario.pontosHorariosEfetivos }
    val pontos = remember(horario) { mutableStateListOf<LocalTime?>().also { it.addAll(pontosIniciais) } }
    var carga by remember(horario) { mutableIntStateOf(calcularCargaMinutos(pontosIniciais).takeIf { it > 0 } ?: horario.cargaHorariaMinutos) }
    var pontoEmEdicao by remember { mutableStateOf<Int?>(null) }

    val maxJornada = versaoJornada?.jornadaMaximaDiariaMinutos ?: 720

    pontoEmEdicao?.let { index ->
        TimePickerDialog(
            titulo = if (index % 2 == 0) "Entrada — Turno ${index / 2 + 1}" else "Saída — Turno ${index / 2 + 1}",
            horaInicial = pontos.getOrNull(index) ?: LocalTime.of(8, 0),
            onConfirm = { hora ->
                if (index < pontos.size) {
                    pontos[index] = hora
                    carga = calcularCargaMinutos(pontos.toList())
                }
                pontoEmEdicao = null
            },
            onDismiss = { pontoEmEdicao = null }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .safeDialogBounds(horizontal = 16.dp, vertical = 16.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Text(
                    text = horario.diaSemana.descricao,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(20.dp))

                // Jornada do dia — slider bidirecional
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Jornada do dia",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        formatarMinutos(carga),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                UnitStepperSlider(
                    value = carga.toFloat(),
                    onValueChange = { novoValor ->
                        carga = novoValor.toInt()
                        val ajustados = ajustarUltimaSaida(pontos.toList(), carga)
                        pontos.clear()
                        pontos.addAll(ajustados)
                    },
                    valueRange = 0f..maxJornada.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(16.dp))

                // Turnos dinâmicos
                val numTurnos = pontos.size / 2
                repeat(numTurnos) { turnoIndex ->
                    val entradaIndex = turnoIndex * 2
                    val saidaIndex = entradaIndex + 1

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Turno ${turnoIndex + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (numTurnos > 1) {
                            TextButton(
                                onClick = {
                                    pontos.removeAt(saidaIndex)
                                    pontos.removeAt(entradaIndex)
                                    carga = calcularCargaMinutos(pontos.toList())
                                }
                            ) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Remover")
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    OutlinedCard(
                        onClick = { pontoEmEdicao = entradaIndex },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text("Entrada", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                pontos.getOrNull(entradaIndex)?.format(FORMATTER_HORA) ?: "--:--",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    OutlinedCard(
                        onClick = { pontoEmEdicao = saidaIndex },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Text("Saída", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                pontos.getOrNull(saidaIndex)?.format(FORMATTER_HORA) ?: "--:--",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (turnoIndex < numTurnos - 1) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(12.dp))
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Adicionar turno
                OutlinedButton(
                    onClick = {
                        val ultimaSaida = pontos.lastOrNull { it != null }
                        val novaEntrada = ultimaSaida?.plusMinutes(30) ?: LocalTime.of(8, 0)
                        val novaSaida = novaEntrada.plusHours(1)
                        pontos.add(novaEntrada)
                        pontos.add(novaSaida)
                        carga = calcularCargaMinutos(pontos.toList())
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Adicionar turno")
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSalvar(
                                horario.copy(
                                    cargaHorariaMinutos = carga,
                                    entradaIdeal = pontos.getOrNull(0),
                                    saidaIntervaloIdeal = pontos.getOrNull(1),
                                    voltaIntervaloIdeal = pontos.getOrNull(2),
                                    saidaIdeal = pontos.getOrNull(3),
                                    pontosHorarios = pontos.toList()
                                )
                            )
                        },
                        enabled = !isSaving
                    ) {
                        if (isSaving) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("Salvar")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CopiarHorarioDialog(
    diaOrigem: DiaSemana,
    diasDisponiveis: List<DiaSemana>,
    isSaving: Boolean,
    onConfirmar: (List<DiaSemana>) -> Unit,
    onDismiss: () -> Unit
) {
    val diasSelecionados = remember { mutableStateListOf<DiaSemana>() }

    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Copiar ${diaOrigem.descricao}") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Selecione os dias para copiar as configurações:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(16.dp))
                diasDisponiveis
                    .filter { it != diaOrigem }
                    .forEach { dia ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    if (dia in diasSelecionados) diasSelecionados.remove(dia)
                                    else diasSelecionados.add(dia)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = dia in diasSelecionados,
                                onCheckedChange = { checked ->
                                    if (checked) diasSelecionados.add(dia) else diasSelecionados.remove(dia)
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(dia.descricao)
                        }
                    }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = {
                        diasSelecionados.clear()
                        diasSelecionados.addAll(diasDisponiveis.filter { it != diaOrigem && it.isDiaUtil })
                    }) { Text("Dias úteis", maxLines = 1) }
                    TextButton(onClick = {
                        diasSelecionados.clear()
                        diasSelecionados.addAll(diasDisponiveis.filter { it != diaOrigem })
                    }) { Text("Todos", maxLines = 1) }
                    TextButton(onClick = { diasSelecionados.clear() }) {
                        Text(
                            "Limpar",
                            maxLines = 1
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(diasSelecionados.toList()) },
                enabled = diasSelecionados.isNotEmpty() && !isSaving
            ) {
                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text("Copiar (${diasSelecionados.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
