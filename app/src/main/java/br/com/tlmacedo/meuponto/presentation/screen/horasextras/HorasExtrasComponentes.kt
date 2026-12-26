package br.com.tlmacedo.meuponto.presentation.screen.horasextras

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.DiaComHoraExtra
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.screen.history.SetaDePeriodo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.formatarHora
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val LOCALE_PT_BR = Locale("pt", "BR")

/** Título do cartão de resumo: mês de RH pelo mês em que começa ("Dezembro de 2026"); ciclo e personalizado têm nome fixo. */
internal fun tituloDoPeriodo(context: Context, periodo: PeriodoHorasExtras, inicio: LocalDate?): String = when (periodo) {
    PeriodoHorasExtras.MES_RH ->
        inicio?.format(DateFormatters.MES_ANO)?.replaceFirstChar { it.uppercase() } ?: context.getString(R.string.horasextras_mes_de_rh)
    PeriodoHorasExtras.CICLO_BANCO -> context.getString(R.string.horasextras_ciclo_do_banco)
    PeriodoHorasExtras.PERSONALIZADO -> context.getString(R.string.horasextras_periodo_personalizado)
}

/** Intervalo sob o título: `dd/MM a dd/MM`; com ano de 2 dígitos quando cruza o ano ou é ciclo do banco. */
internal fun intervaloDoPeriodo(
    context: Context,
    periodo: PeriodoHorasExtras,
    inicio: LocalDate?,
    fim: LocalDate?
): String {
    if (inicio == null || fim == null) return context.getString(R.string.horasextras_selecione_as_datas)
    val comAno = periodo != PeriodoHorasExtras.MES_RH
    val formato = if (comAno) DateFormatters.DATA_CURTA_ANO_2D else DateFormatters.DATA_CURTA
    return context.getString(R.string.horasextras_intervalo, inicio.format(formato), fim.format(formato))
}

/** Dia da semana abreviado sem o ponto que alguns aparelhos acrescentam, em maiúsculas: "SEX". */
internal fun diaSemanaAbreviado(data: LocalDate): String =
    data.dayOfWeek.getDisplayName(TextStyle.SHORT, LOCALE_PT_BR).trimEnd('.').uppercase(LOCALE_PT_BR)

/** Horários dos pontos do dia na ordem batida, separados por " · "; vazio quando não há pontos. */
internal fun horariosDoDia(dia: DiaComHoraExtra): String = dia.horarios.joinToString(" · ") { it.formatarHora() }

/**
 * Cartão neutro de resumo do período: título, intervalo e setas Anterior/Próximo no alto, e embaixo
 * "Dias com hora extra" e "Total" (saldo positivo na cor de saldo do tema). Sem verde de botão.
 */
@Composable
internal fun HorasExtrasResumo(
    titulo: String,
    intervalo: String,
    dias: Int,
    totalMinutos: Int,
    podeVoltar: Boolean,
    podeAvancar: Boolean,
    onAnterior: () -> Unit,
    onProximo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cores = MaterialTheme.colorScheme
    val grande = LocalAdaptiveInfo.current.isLargeFont
    CartaoNeutro(modifier = modifier) {
        Column(modifier = Modifier.weight(1f).padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cores.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = intervalo,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = cores.onSurfaceVariant
                    )
                }
                SetaDePeriodo(IconesApp.Anterior, stringResource(R.string.horasextras_periodo_anterior), onAnterior, habilitado = podeVoltar)
                SetaDePeriodo(IconesApp.Avancar, stringResource(R.string.horasextras_proximo_periodo), onProximo, habilitado = podeAvancar)
            }
            Spacer(Modifier.height(10.dp))
            // Lado a lado em fonte normal; com fonte grande, um número por linha para nada ser cortado.
            val diasTexto = dias.toString()
            val totalTexto = totalMinutos.minutosParaSaldoFormatado()
            if (grande) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NumeroDoResumo(stringResource(R.string.horasextras_dias_com_hora_extra), diasTexto, cores.onSurface, Alignment.Start)
                    NumeroDoResumo(stringResource(R.string.horasextras_total), totalTexto, saldoColor(totalMinutos), Alignment.Start)
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.Top) {
                    NumeroDoResumo(stringResource(R.string.horasextras_dias_com_hora_extra), diasTexto, cores.onSurface, Alignment.Start, Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    NumeroDoResumo(stringResource(R.string.horasextras_total), totalTexto, saldoColor(totalMinutos), Alignment.End)
                }
            }
        }
    }
}

@Composable
private fun NumeroDoResumo(
    rotulo: String,
    valor: String,
    cor: Color,
    alinhamento: Alignment.Horizontal,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = alinhamento) {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium.tabular(),
            fontWeight = FontWeight.Bold,
            color = cor
        )
    }
}

/**
 * Cartão de um dia com hora extra: dia grande e dia da semana à esquerda, horários e justificativa ao
 * centro (quebram linha), hora extra em cor de saldo à direita. Com fonte grande, a hora extra vai
 * para a linha do dia e os horários ocupam a largura toda embaixo.
 */
@Composable
internal fun HorasExtrasLinhaDia(dia: DiaComHoraExtra, modifier: Modifier = Modifier) {
    val cores = MaterialTheme.colorScheme
    val grande = LocalAdaptiveInfo.current.isLargeFont
    val horarios = horariosDoDia(dia)
    CartaoNeutro(modifier = modifier) {
        val blocoDia: @Composable () -> Unit = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = dia.data.dayOfMonth.toString(),
                    style = MaterialTheme.typography.headlineSmall.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = cores.onSurface
                )
                Text(
                    text = diaSemanaAbreviado(dia.data),
                    style = MaterialTheme.typography.labelMedium,
                    color = cores.onSurfaceVariant
                )
            }
        }
        val blocoTextos: @Composable (Modifier) -> Unit = { mod ->
            Column(modifier = mod) {
                if (horarios.isNotEmpty()) {
                    Text(
                        text = horarios,
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = cores.onSurface
                    )
                }
                if (dia.justificativa.isNotBlank()) {
                    Text(
                        text = dia.justificativa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cores.onSurfaceVariant
                    )
                }
            }
        }
        val blocoHoraExtra: @Composable () -> Unit = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = dia.saldoMinutos.minutosParaSaldoFormatado(),
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = saldoColor(dia.saldoMinutos),
                    textAlign = TextAlign.End
                )
                Text(
                    text = stringResource(R.string.horasextras_hora_extra),
                    style = MaterialTheme.typography.labelMedium,
                    color = cores.onSurfaceVariant
                )
            }
        }
        if (grande) {
            Column(modifier = Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    blocoDia()
                    Spacer(Modifier.weight(1f))
                    blocoHoraExtra()
                }
                blocoTextos(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                blocoDia()
                blocoTextos(Modifier.weight(1f))
                blocoHoraExtra()
            }
        }
    }
}
