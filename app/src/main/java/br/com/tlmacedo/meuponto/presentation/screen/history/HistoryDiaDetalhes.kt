// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaDetalhes.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Info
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
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.PurpleFeriado
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado

@Composable
internal fun DeclaracoesSection(
    declaracoes: List<Ausencia>,
    minutosAlemJornada: Int = 0
) {
    val timeFormatter = remember { DateFormatters.HORA }
    val temAbono = declaracoes.any { it.tipo == TipoAusencia.Abono }
    val temDeclaracao = declaracoes.any { it.tipo == TipoAusencia.Declaracao }
    val titulo = when {
        temAbono && !temDeclaracao -> "Abonos (${declaracoes.size})"
        temDeclaracao && !temAbono -> "Declarações (${declaracoes.size})"
        else -> "Declarações/Abonos (${declaracoes.size})"
    }
    val icone = if (temAbono && !temDeclaracao) "🧾" else "📄"

    Surface(
        shape = RoundedCornerShape(8.dp),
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
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ) {
                        Text(
                            "+${minutosAlemJornada.minutosParaDuracaoCompacta()} Além da jornada",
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
                            "+${decl.duracaoAbonoMinutos?.minutosParaDuracaoCompacta() ?: "0min"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = saldoColor(1)
                        )
                        Text(
                            "abono",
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

@Composable
internal fun TurnosSection(intervalos: List<IntervaloPonto>) {
    val timeFormatter = remember { DateFormatters.HORA }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            intervalos.forEachIndexed { index, intervalo ->
                val horaEntrada = intervalo.horaEntradaConsiderada?.toLocalTime()
                    ?: intervalo.entrada.horaConsiderada
                val hourStr = "${horaEntrada.format(timeFormatter)} - ${
                    intervalo.saida?.horaConsiderada?.format(timeFormatter) ?: "..."
                }"
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Turno ${index + 1}: $hourStr", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "→ ${intervalo.formatarDuracaoCompacta()}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (intervalo.aberto) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                    )
                }
                if (index < intervalos.lastIndex) Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
internal fun IntervaloSection(
    resumoCompleto: ResumoDiaCompleto
) {
    val resumo = resumoCompleto.resumoDia

    Surface(
        shape = RoundedCornerShape(8.dp),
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
                Text("Intervalo real", style = MaterialTheme.typography.bodySmall)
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
                    Text("Intervalo considerado", style = MaterialTheme.typography.bodySmall)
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
                    Text("Tolerância aplicada", style = MaterialTheme.typography.bodySmall)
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
    saldoBancoAcumulado: Int? = null
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Saldo do dia", style = MaterialTheme.typography.bodySmall)
                Text(
                    resumoCompleto.saldoDiaFormatado,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = saldoColor(resumoCompleto.saldoDiaMinutos)
                )
            }
            if (saldoBancoAcumulado != null) {
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Banco de horas", style = MaterialTheme.typography.bodySmall)
                    Text(
                        saldoBancoAcumulado.toLong().minutosParaSaldoFormatado(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = saldoColor(saldoBancoAcumulado)
                    )
                }
            }
        }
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
    sempreSaldos: Boolean = false
) {
    val resumoCompleto = infoDia.resumoCompleto
    val resumo = resumoCompleto.resumoDia
    Column {
        val pendencia = pendenciaHistorico(infoDia)
        val inconsistenciasLegado = inconsistenciasLegadoHistorico(infoDia)
        if (pendencia != null) {
            InconsistenciasSection(pendencia)
            Spacer(Modifier.height(8.dp))
        } else if (inconsistenciasLegado.isNotEmpty()) {
            InconsistenciasSectionLegacy(inconsistenciasLegado)
            Spacer(Modifier.height(8.dp))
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
            SaldosSection(resumoCompleto, saldoBancoAcumulado)
        }
    }
}

@Composable
internal fun getStatusColor(status: StatusDiaResumo): Color {
    return when (status) {
        StatusDiaResumo.SEM_REGISTRO -> MaterialTheme.colorScheme.onSurfaceVariant

        StatusDiaResumo.FOLGA,
        StatusDiaResumo.DESCANSO -> PurpleFeriado

        StatusDiaResumo.ABONADO -> Info

        StatusDiaResumo.FALTA -> MaterialTheme.colorScheme.error

        StatusDiaResumo.POSITIVO -> saldoColor(1)

        StatusDiaResumo.NEGATIVO -> warningColor()

        StatusDiaResumo.NEUTRO -> MaterialTheme.colorScheme.onSurfaceVariant

        StatusDiaResumo.COMPLETO,
        StatusDiaResumo.INCOMPLETO,
        StatusDiaResumo.EM_ANDAMENTO,
        StatusDiaResumo.FUTURO,
        StatusDiaResumo.COM_INFORMACOES,
        StatusDiaResumo.PENDENTE_JUSTIFICATIVA,
        StatusDiaResumo.BLOQUEADO,
        StatusDiaResumo.DESCANSO_TRABALHADO -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}
