// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/horarios/HorariosDialogs.kt

package br.com.tlmacedo.meuponto.presentation.screen.settings.horarios

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import androidx.compose.ui.platform.LocalContext
import android.content.res.Resources
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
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
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoHora
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.components.UnitStepperSlider
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.safeDialogBounds
import java.time.LocalTime
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

private fun formatarMinutos(resources: Resources, minutos: Int): String {
    if (minutos == 0) return resources.getString(R.string.config_0_min)
    val h = minutos / 60
    val m = minutos % 60
    return when {
        h > 0 && m > 0 -> resources.getString(R.string.config_h_min, h, m)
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

    val maxJornada = versaoJornada?.jornadaMaximaDiariaMinutos ?: 720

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
                    text = stringResource(horario.diaSemana.rotuloRes()),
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
                        stringResource(R.string.config_jornada_do_dia),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        formatarMinutos(LocalContext.current.resources, carga),
                        style = MaterialTheme.typography.titleMedium,
                        color = acentoSecundario(),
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
                            stringResource(R.string.config_turno, turnoIndex + 1),
                            style = MaterialTheme.typography.labelLarge,
                            color = acentoSecundario(),
                            fontWeight = FontWeight.SemiBold
                        )
                        if (numTurnos > 1) {
                            // remover é destrutivo: botão de perigo do padrão
                            BotaoPerigo(
                                texto = stringResource(R.string.config_remover_2),
                                icone = IconesApp.Lixeira,
                                onClick = {
                                    pontos.removeAt(saidaIndex)
                                    pontos.removeAt(entradaIndex)
                                    carga = calcularCargaMinutos(pontos.toList())
                                },
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Entrada e Saída são CampoHora (C-87): o seletor de hora abre de dentro do campo, por isso o
                    // diálogo não guarda mais "ponto em edição". Ao confirmar, a carga do dia é recalculada.
                    CamposEntradaSaida(
                        turno = entradaIndex / 2 + 1,
                        entrada = pontos.getOrNull(entradaIndex),
                        saida = pontos.getOrNull(saidaIndex),
                        onEntradaChange = { hora ->
                            if (entradaIndex < pontos.size) {
                                pontos[entradaIndex] = hora
                                carga = calcularCargaMinutos(pontos.toList())
                            }
                        },
                        onSaidaChange = { hora ->
                            if (saidaIndex < pontos.size) {
                                pontos[saidaIndex] = hora
                                carga = calcularCargaMinutos(pontos.toList())
                            }
                        },
                    )

                    if (turnoIndex < numTurnos - 1) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(12.dp))
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Adicionar turno
                BotaoSecundario(
                    texto = stringResource(R.string.config_adicionar_turno),
                    icone = IconesApp.Adicionar,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val ultimaSaida = pontos.lastOrNull { it != null }
                        val novaEntrada = ultimaSaida?.plusMinutes(30) ?: LocalTime.of(8, 0)
                        val novaSaida = novaEntrada.plusHours(1)
                        pontos.add(novaEntrada)
                        pontos.add(novaSaida)
                        carga = calcularCargaMinutos(pontos.toList())
                    },
                )

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    BotaoTexto(texto = stringResource(R.string.config_cancelar), onClick = onDismiss, enabled = !isSaving)
                    Spacer(Modifier.width(8.dp))
                    BotaoPrincipal(
                        texto = if (isSaving) stringResource(R.string.config_salvando_2) else stringResource(R.string.config_salvar),
                        enabled = !isSaving,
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
                    )
                }
            }
        }
    }
}

/**
 * Entrada e Saída de um turno. Lado a lado; com fonte grande ficam uma embaixo da outra para o valor não cortar.
 * Hora ainda vazia aparece como "--:--" e o relógio abre em 08:00, como antes da troca; o título do relógio diz o
 * turno ("Entrada — Turno 1").
 */
@Composable
internal fun CamposEntradaSaida(
    entrada: LocalTime?,
    saida: LocalTime?,
    onEntradaChange: (LocalTime) -> Unit,
    onSaidaChange: (LocalTime) -> Unit,
    turno: Int,
    modifier: Modifier = Modifier,
) {
    val sugerida = LocalTime.of(8, 0)
    if (LocalAdaptiveInfo.current.isLargeFont) {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoHora(
                hora = entrada, onHoraChange = onEntradaChange, rotulo = stringResource(R.string.config_entrada), modifier = Modifier.fillMaxWidth(),
                horaSugerida = sugerida, tituloDoSeletor = stringResource(R.string.config_entrada_turno, turno),
            )
            CampoHora(
                hora = saida, onHoraChange = onSaidaChange, rotulo = stringResource(R.string.config_saida), modifier = Modifier.fillMaxWidth(),
                horaSugerida = sugerida, tituloDoSeletor = stringResource(R.string.config_saida_turno, turno),
            )
        }
    } else {
        Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoHora(
                hora = entrada, onHoraChange = onEntradaChange, rotulo = stringResource(R.string.config_entrada), modifier = Modifier.weight(1f),
                horaSugerida = sugerida, tituloDoSeletor = stringResource(R.string.config_entrada_turno, turno),
            )
            CampoHora(
                hora = saida, onHoraChange = onSaidaChange, rotulo = stringResource(R.string.config_saida), modifier = Modifier.weight(1f),
                horaSugerida = sugerida, tituloDoSeletor = stringResource(R.string.config_saida_turno, turno),
            )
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
        corpoRola = false, // o corpo rola sozinho, com teto de 420dp
        title = { Text(stringResource(R.string.config_copiar, stringResource(diaOrigem.rotuloRes()))) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.config_selecione_os_dias_para_copiar_as_configuracoes),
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
                            Text(stringResource(dia.rotuloRes()))
                        }
                    }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BotaoTexto(texto = stringResource(R.string.config_dias_uteis), onClick = {
                        diasSelecionados.clear()
                        diasSelecionados.addAll(diasDisponiveis.filter { it != diaOrigem && it.isDiaUtil })
                    })
                    BotaoTexto(texto = stringResource(R.string.config_todos), onClick = {
                        diasSelecionados.clear()
                        diasSelecionados.addAll(diasDisponiveis.filter { it != diaOrigem })
                    })
                    BotaoTexto(texto = stringResource(R.string.config_limpar), onClick = { diasSelecionados.clear() })
                }
            }
        },
        confirmButton = {
            BotaoPrincipal(
                texto = if (isSaving) stringResource(R.string.config_copiando) else stringResource(R.string.config_copiar_2, diasSelecionados.size),
                onClick = { onConfirmar(diasSelecionados.toList()) },
                enabled = diasSelecionados.isNotEmpty() && !isSaving
            )
        },
        dismissButton = {
            BotaoTexto(texto = stringResource(R.string.config_cancelar), onClick = onDismiss, enabled = !isSaving)
        }
    )
}
