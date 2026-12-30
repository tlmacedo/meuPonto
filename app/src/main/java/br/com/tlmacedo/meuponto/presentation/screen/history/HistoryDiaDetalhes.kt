// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaDetalhes.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.components.corDePendencia
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado

/**
 * Aviso das inconsistências do dia: cartão suave na cor de aviso (erro quando bloqueia) com o título e uma frase só,
 * "A · B", em vez de um cartão por item.
 */
@Composable
internal fun AvisoDeInconsistencias(descricoes: List<String>, bloqueante: Boolean) {
    val cor = if (bloqueante) MaterialTheme.colorScheme.error else corDePendencia()
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = cor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                stringResource(R.string.historico_inconsistencias),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = cor
            )
            Text(
                descricoes.joinToString(" · ") { it.trim().trimEnd('.') },
                style = MaterialTheme.typography.bodyMedium,
                color = cor
            )
        }
    }
}

@Composable
internal fun DeclaracoesSection(
    declaracoes: List<Ausencia>,
    minutosAlemJornada: Int = 0
) {
    val timeFormatter = remember { DateFormatters.HORA }
    val temAbono = declaracoes.any { it.tipo == TipoAusencia.Abono }
    val temDeclaracao = declaracoes.any { it.tipo == TipoAusencia.Declaracao }
    val titulo = when {
        temAbono && !temDeclaracao -> stringResource(R.string.historico_abonos_n, declaracoes.size)
        temDeclaracao && !temAbono -> stringResource(R.string.historico_declaracoes_n, declaracoes.size)
        else -> stringResource(R.string.historico_declaracoes_abonos_n, declaracoes.size)
    }
    val icone = if (temAbono && !temDeclaracao) "🧾" else "📄"

    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(icone, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        titulo,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (minutosAlemJornada > 0) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ) {
                        Text(
                            stringResource(R.string.historico_alem_da_jornada, minutosAlemJornada.minutosParaDuracaoCompacta()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = saldoColor(1),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            declaracoes.forEachIndexed { index, decl ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        decl.observacao?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        decl.horaInicio?.let { inicio ->
                            Text(
                                "⏰ ${inicio.format(timeFormatter)} - ${
                                    decl.horaFimDeclaracao?.format(
                                        timeFormatter
                                    ) ?: ""
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            stringResource(
                                R.string.historico_abono_adicionado,
                                decl.duracaoAbonoMinutos?.minutosParaDuracaoCompacta() ?: stringResource(R.string.historico_zero_minutos)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = saldoColor(1)
                        )
                        Text(
                            stringResource(R.string.historico_abono),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (index < declaracoes.lastIndex) HorizontalDivider(
                    modifier = Modifier.padding(
                        vertical = 4.dp
                    ), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

/** Turnos do dia em linhas finas com divisor (sem fundo): rótulo e horário à esquerda, duração à direita. */
@Composable
internal fun TurnosSection(intervalos: List<IntervaloPonto>) {
    val timeFormatter = remember { DateFormatters.HORA }
    Column(modifier = Modifier.fillMaxWidth()) {
        intervalos.forEachIndexed { index, intervalo ->
            val horaEntrada = intervalo.horaEntradaConsiderada?.toLocalTime()
                ?: intervalo.entrada.horaConsiderada
            val hourStr = "${horaEntrada.format(timeFormatter)} - ${
                intervalo.saida?.horaConsiderada?.format(timeFormatter) ?: "..."
            }"
            // Rótulo e horário à esquerda (podem quebrar entre si), duração à direita sem quebrar:
            // com fonte 2x a duração não se parte mais em "03h / 55mi / n".
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.historico_turno_n, index + 1),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        hourStr,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    intervalo.formatarDuracaoCompacta(),
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = if (intervalo.aberto) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    softWrap = false
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
internal fun IntervaloSection(
    resumoCompleto: ResumoDiaCompleto
) {
    val resumo = resumoCompleto.resumoDia

    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.historico_intervalo_real), style = MaterialTheme.typography.bodySmall)
                Text(
                    resumo.minutosIntervaloReal.minutosParaDuracaoCompacta(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (resumo.minutosIntervaloReal != resumo.minutosIntervaloConsiderado) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.historico_intervalo_considerado), style = MaterialTheme.typography.bodySmall)
                    Text(
                        resumo.minutosIntervaloConsiderado.minutosParaDuracaoCompacta(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (resumo.temToleranciaIntervaloAplicada) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.historico_tolerancia_aplicada), style = MaterialTheme.typography.bodySmall)
                    Text(
                        (resumo.minutosIntervaloReal - resumo.minutosIntervaloConsiderado)
                            .coerceAtLeast(0)
                            .minutosParaDuracaoCompacta(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = warningColor()
                    )
                }
            }
        }
    }
}

@Composable
internal fun SaldosSection(
    resumoCompleto: ResumoDiaCompleto,
    saldoBancoAcumulado: Int? = null,
    /** Falso no painel do dia, que já mostra o saldo do dia em destaque no topo. */
    mostrarSaldoDoDia: Boolean = true
) {
    // Linhas finas com divisor, no mesmo padrão dos turnos (sem fundo de cartão).
    Column(modifier = Modifier.fillMaxWidth()) {
        if (mostrarSaldoDoDia) {
            LinhaDeSaldo(stringResource(R.string.historico_saldo_do_dia), resumoCompleto.saldoDiaFormatado, saldoColor(resumoCompleto.saldoDiaMinutos))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        if (saldoBancoAcumulado != null) {
            LinhaDeSaldo(
                stringResource(R.string.historico_item_banco_horas),
                saldoBancoAcumulado.toLong().minutosParaSaldoFormatado(),
                saldoColor(saldoBancoAcumulado)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** Rótulo (pode quebrar) e valor (nunca quebra), separados: os dois não se encostam com fonte 2x. */
@Composable
private fun LinhaDeSaldo(rotulo: String, valor: String, cor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(rotulo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(
            valor,
            style = MaterialTheme.typography.bodyMedium.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = cor,
            softWrap = false
        )
    }
}

/**
 * Corpo detalhado do dia (pendências, feriado, ausências, declarações, turnos, intervalo e saldos),
 * mostrado no painel inferior. Com [sempreSaldos] os saldos aparecem mesmo em dia sem jornada.
 */
@Composable
internal fun DiaDetalhesCorpo(
    infoDia: InfoDiaHistorico,
    saldoBancoAcumulado: Int?,
    sempreSaldos: Boolean = false,
    mostrarSaldoDoDia: Boolean = true
) {
    val resumoCompleto = infoDia.resumoCompleto
    val resumo = resumoCompleto.resumoDia
    Column {
        val pendencia = pendenciaHistorico(infoDia)
        val inconsistenciasLegado = inconsistenciasLegadoHistorico(infoDia)
        if (pendencia != null) {
            val ordenadas = pendencia.inconsistencias.sortedBy { it.inconsistencia.severidade.ordinal }
            AvisoDeInconsistencias(
                descricoes = ordenadas.map { stringResource(it.inconsistencia.rotuloRes()) },
                bloqueante = ordenadas.any { it.isBloqueante }
            )
            Spacer(Modifier.height(12.dp))
        } else if (inconsistenciasLegado.isNotEmpty()) {
            AvisoDeInconsistencias(descricoes = inconsistenciasLegado.map { stringResource(it.rotuloRes()) }, bloqueante = false)
            Spacer(Modifier.height(12.dp))
        }
        infoDia.feriado?.let { FeriadoInfoSection(it); Spacer(Modifier.height(8.dp)) }
        infoDia.ausenciaPrincipal?.let { AusenciaInfoSection(it); Spacer(Modifier.height(8.dp)) }
        if (infoDia.declaracoes.isNotEmpty()) {
            DeclaracoesSection(
                declaracoes = infoDia.declaracoes,
                minutosAlemJornada = resumoCompleto.minutosAbonadoAlemJornada
            )
            Spacer(Modifier.height(8.dp))
        }
        if (infoDia.intervalos.isNotEmpty()) TurnosSection(infoDia.intervalos)
        if (infoDia.temIntervalo) {
            Spacer(Modifier.height(8.dp))
            IntervaloSection(resumoCompleto)
        }
        if (sempreSaldos || infoDia.jornadaCompleta || resumo.isJornadaZerada || infoDia.isSemJornada) {
            Spacer(Modifier.height(8.dp))
            SaldosSection(resumoCompleto, saldoBancoAcumulado, mostrarSaldoDoDia)
        }
    }
}
