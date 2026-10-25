package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.presentation.screen.history.FiltroHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.PeriodoHistorico
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarView(
    yearMonth: YearMonth,
    diasHistorico: List<InfoDiaHistorico>,
    modifier: Modifier = Modifier,
    periodosAtivos: List<PeriodoHistorico> = emptyList(),
    filtrosAtivos: Set<FiltroHistorico> = emptySet(),
    showLegend: Boolean = false,
    highlightOnlySpecials: Boolean = false,
    /**
     * Quando true, mostra o emoji e o rótulo específicos do tipo do feriado
     * (nacional, estadual, municipal, ponto facultativo, ponte) em vez do
     * emoji genérico de feriado. Usado pela tela Calendário; o Histórico
     * mantém o padrão (false) e seu visual não muda.
     */
    mostrarTipoFeriado: Boolean = false,
    /** Dias indexados por data; quem desenha vários meses passa o mesmo mapa para não refazê-lo por mês. */
    diasPorData: Map<LocalDate, InfoDiaHistorico>? = null,
    /** Largura/altura de cada célula: 0.8 no telefone; mais larga em telas grandes. */
    proporcaoCelula: Float = 0.8f,
    onDateClick: (LocalDate) -> Unit = {}
) {
    val firstDayOfMonth = yearMonth.atDay(1)
    val firstDayOfWeek = firstDayOfMonth.dayOfWeek.value % 7

    val locale = Locale.forLanguageTag("pt-BR")
    val daysOfWeek = remember {
        listOf(
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            daysOfWeek.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, locale).uppercase(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                )
            }
        }

        val porData = diasPorData ?: remember(diasHistorico) { diasHistorico.associateBy { it.data } }
        val calendarDays = remember(yearMonth, porData) {
            val list = mutableListOf<CalendarDayData>()

            val prevMonth = yearMonth.minusMonths(1)
            val daysInPrevMonth = prevMonth.lengthOfMonth()

            for (i in firstDayOfWeek - 1 downTo 0) {
                val date = prevMonth.atDay(daysInPrevMonth - i)
                val info = porData[date]
                list.add(CalendarDayData.OtherMonth(date, info))
            }

            val daysInMonth = yearMonth.lengthOfMonth()

            for (day in 1..daysInMonth) {
                val date = yearMonth.atDay(day)
                val info = porData[date]
                list.add(CalendarDayData.CurrentMonth(date, info))
            }

            val remaining = (7 - (list.size % 7)) % 7
            val nextMonth = yearMonth.plusMonths(1)

            for (day in 1..remaining) {
                val date = nextMonth.atDay(day)
                val info = porData[date]
                list.add(CalendarDayData.OtherMonth(date, info))
            }

            list
        }

        // Sem espaço entre os slots: o slot inteiro é o alvo de toque e o respiro é o recuo da célula.
        Column {
            calendarDays.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { dayData ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(proporcaoCelula)
                        ) {
                            val info = dayData.info

                            val matchesFilter = if (filtrosAtivos.isEmpty()) {
                                true
                            } else {
                                info?.let { dia ->
                                    filtrosAtivos.any { filtro ->
                                        when (filtro) {
                                            FiltroHistorico.TODOS,
                                            FiltroHistorico.CALENDARIO,
                                            FiltroHistorico.LISTA -> true

                                            FiltroHistorico.UTEIS -> dia.isDiaUtil
                                            FiltroHistorico.COMPLETOS -> dia.isCompleto
                                            FiltroHistorico.INCOMPLETOS -> dia.isIncompleto
                                            FiltroHistorico.COM_PROBLEMAS -> dia.temProblemas
                                            FiltroHistorico.FUTUROS -> dia.resumoDia.isFuturo
                                            FiltroHistorico.DESCANSO -> dia.isDescanso
                                            FiltroHistorico.FERIADOS -> dia.temFeriado
                                            FiltroHistorico.FERIAS ->
                                                dia.ausencias.any { it.tipo == TipoAusencia.Ferias }

                                            FiltroHistorico.FOLGAS ->
                                                dia.ausencias.any {
                                                    it.tipo == TipoAusencia.DayOff &&
                                                            it.tipoFolga != TipoFolga.DAY_OFF
                                                }

                                            FiltroHistorico.DAY_OFF ->
                                                dia.ausencias.any {
                                                    it.tipo == TipoAusencia.DayOff &&
                                                            it.tipoFolga == TipoFolga.DAY_OFF
                                                }

                                            FiltroHistorico.ATESTADOS ->
                                                dia.ausencias.any { it.tipo == TipoAusencia.Atestado }

                                            FiltroHistorico.DECLARACOES ->
                                                dia.declaracoes.isNotEmpty()

                                            FiltroHistorico.FALTAS ->
                                                dia.ausencias.any {
                                                    it.tipo == TipoAusencia.Falta.Justificada ||
                                                            it.tipo == TipoAusencia.Falta.Injustificada
                                                }

                                            FiltroHistorico.QUALQUER_AUSENCIA -> dia.temAusencia
                                        }
                                    }
                                } ?: false
                            }

                            val isInSelectedPeriod = if (periodosAtivos.isEmpty()) {
                                true
                            } else {
                                periodosAtivos.any {
                                    it.dataInicio <= dayData.date && it.dataFim >= dayData.date
                                }
                            }

                            val shouldHighlight =
                                info?.let { it.temFeriado || it.temAusencia } ?: false

                            CalendarDay(
                                date = dayData.date,
                                infoDia = info,
                                isMuted = !matchesFilter || !isInSelectedPeriod,
                                isCurrentMonth = dayData is CalendarDayData.CurrentMonth,
                                highlightOnlySpecials = highlightOnlySpecials,
                                isSpecial = shouldHighlight,
                                mostrarTipoFeriado = mostrarTipoFeriado,
                                onClick = { onDateClick(dayData.date) }
                            )
                        }
                    }
                }
            }
        }

        if (showLegend) {
            Spacer(modifier = Modifier.height(16.dp))
            CalendarLegend(mostrarTipoFeriado = mostrarTipoFeriado)
            // Respiro para o botão flutuante não cobrir a legenda ao rolar até o fim.
            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}

sealed class CalendarDayData {
    abstract val date: LocalDate
    abstract val info: InfoDiaHistorico?

    data class CurrentMonth(
        override val date: LocalDate,
        override val info: InfoDiaHistorico?
    ) : CalendarDayData()

    data class OtherMonth(
        override val date: LocalDate,
        override val info: InfoDiaHistorico?
    ) : CalendarDayData()
}


/**
 * Legenda das marcas da célula: hoje (borda azul), pendência (ponto de aviso), feriado/ausência
 * (superfície destacada) e saldo do dia (verde/vermelho). Sem emojis: só as marcas reais da grade.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarLegend(mostrarTipoFeriado: Boolean = false) {
    val cores = MaterialTheme.colorScheme
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ItemLegenda("Hoje") {
            Box(
                Modifier
                    .size(14.dp)
                    .border(2.dp, cores.primary, MaterialTheme.shapes.extraSmall)
            )
        }
        ItemLegenda("Pendência") {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(corDePendencia())
            )
        }
        ItemLegenda(if (mostrarTipoFeriado) "Feriado (com o tipo) ou ausência" else "Feriado ou ausência") {
            Box(
                Modifier
                    .size(14.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(cores.surfaceContainerHighest)
                    .border(1.dp, cores.outlineVariant, MaterialTheme.shapes.extraSmall)
            )
        }
        ItemLegenda("Saldo do dia") {
            Text("+", style = MaterialTheme.typography.labelMedium, color = saldoColor(1))
            Text("/", style = MaterialTheme.typography.labelMedium, color = cores.onSurfaceVariant)
            Text("−", style = MaterialTheme.typography.labelMedium, color = saldoColor(-1))
        }
    }
}

@Composable
private fun ItemLegenda(rotulo: String, marca: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 8.dp)
    ) {
        marca()
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

data class LegendItem(
    val label: String,
    val emoji: String,
    val color: Color
)

//@Preview(showBackground = true)
@Composable
private fun CalendarViewPreview() {
    MeuPontoTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            CalendarView(
                yearMonth = YearMonth.now(),
                diasHistorico = emptyList()
            )
        }
    }
}