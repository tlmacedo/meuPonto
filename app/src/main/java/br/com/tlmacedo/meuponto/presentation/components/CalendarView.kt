package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.graphics.compositeOver
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.presentation.screen.history.FiltroHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.PeriodoHistorico
import br.com.tlmacedo.meuponto.presentation.theme.Error
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.PurpleFeriado
import br.com.tlmacedo.meuponto.presentation.theme.SidiaMediumGray
import br.com.tlmacedo.meuponto.presentation.theme.Success
import br.com.tlmacedo.meuponto.presentation.theme.Warning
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

        val calendarDays = remember(yearMonth, diasHistorico) {
            val list = mutableListOf<CalendarDayData>()

            val prevMonth = yearMonth.minusMonths(1)
            val daysInPrevMonth = prevMonth.lengthOfMonth()

            for (i in firstDayOfWeek - 1 downTo 0) {
                val date = prevMonth.atDay(daysInPrevMonth - i)
                val info = diasHistorico.find { it.data == date }
                list.add(CalendarDayData.OtherMonth(date, info))
            }

            val daysInMonth = yearMonth.lengthOfMonth()

            for (day in 1..daysInMonth) {
                val date = yearMonth.atDay(day)
                val info = diasHistorico.find { it.data == date }
                list.add(CalendarDayData.CurrentMonth(date, info))
            }

            val remaining = (7 - (list.size % 7)) % 7
            val nextMonth = yearMonth.plusMonths(1)

            for (day in 1..remaining) {
                val date = nextMonth.atDay(day)
                val info = diasHistorico.find { it.data == date }
                list.add(CalendarDayData.OtherMonth(date, info))
            }

            list
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            calendarDays.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    week.forEach { dayData ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.8f)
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

@Composable
private fun CalendarDay(
    date: LocalDate,
    infoDia: InfoDiaHistorico?,
    isMuted: Boolean,
    isCurrentMonth: Boolean,
    highlightOnlySpecials: Boolean,
    isSpecial: Boolean,
    mostrarTipoFeriado: Boolean = false,
    onClick: () -> Unit
) {
    val isToday = date == LocalDate.now()
    val finalMuted = if (!isCurrentMonth) true else if (highlightOnlySpecials) false else isMuted
    val contentAlpha = if (!isCurrentMonth) 0.15f else if (finalMuted) 0.3f else 1f

    // Degraus tonais (sem sombra): o dia é uma superfície mais clara que o fundo da grade;
    // fim de semana e dias esmaecidos ficam rebaixados. Destaques são compostos sobre a base opaca.
    val cores = MaterialTheme.colorScheme
    val base = cores.surfaceContainerHigh
    val rebaixado = cores.surfaceContainerLow
    val fimDeSemana = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
    val backgroundColor = when {
        !isCurrentMonth -> Color.Transparent
        finalMuted -> rebaixado
        isToday && !highlightOnlySpecials -> cores.primary.copy(alpha = 0.24f).compositeOver(base)
        infoDia?.temFeriado == true -> PurpleFeriado.copy(alpha = 0.32f).compositeOver(base)
        infoDia?.ausenciaPrincipal != null ->
            getAbsenceColor(infoDia.ausenciaPrincipal!!).copy(alpha = 0.30f).compositeOver(base)
        fimDeSemana && !highlightOnlySpecials -> cores.error.copy(alpha = 0.07f).compositeOver(rebaixado)
        else -> base
    }

    val forma = RoundedCornerShape(10.dp)
    val hoje = isToday && isCurrentMonth && !finalMuted && !highlightOnlySpecials
    val corBorda = when {
        hoje -> MaterialTheme.colorScheme.primary
        isCurrentMonth -> MaterialTheme.colorScheme.outline.copy(alpha = if (finalMuted) 0.22f else 0.42f)
        else -> Color.Transparent
    }

    // Grade densa: limita a escala de fonte para o conteúdo nunca vazar da célula.
    val densidade = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
            densidade.density,
            densidade.fontScale.coerceAtMost(1.15f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(forma)
                .background(backgroundColor)
                .border(if (hoje) 2.dp else 1.dp, corBorda, forma)
                .clickable(enabled = isCurrentMonth, onClick = onClick, role = Role.Button)
                .padding(horizontal = 4.dp, vertical = 3.dp)
                .alpha(contentAlpha),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            // Faixa do topo: número do dia à esquerda, marcador de status à direita, sem se sobrepor ao conteúdo.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (isToday && isCurrentMonth) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isCurrentMonth) 0.9f else 0.3f),
                    modifier = Modifier.weight(1f)
                )
                if (isCurrentMonth && infoDia != null && (!highlightOnlySpecials || isSpecial)) {
                    val emojiExibido = if (mostrarTipoFeriado && infoDia.feriado != null) {
                        infoDia.feriado!!.tipo.emoji
                    } else {
                        infoDia.emoji
                    }
                    Text(text = emojiExibido, fontSize = 11.sp, lineHeight = 14.sp)
                }
            }

            if (isCurrentMonth && infoDia != null && (!highlightOnlySpecials || isSpecial)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when {
                        infoDia.pontos.isNotEmpty() && !highlightOnlySpecials -> {
                            Text(
                                text = infoDia.horasTrabalhadasFormatadas,
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = getStatusColor(infoDia.statusDia),
                                maxLines = 1
                            )
                            if (infoDia.saldoDiaMinutos != 0) {
                                Text(
                                    text = infoDia.saldoDiaFormatado,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    color = if (infoDia.saldoDiaMinutos > 0) Success else Error,
                                    maxLines = 1
                                )
                            }
                        }

                        infoDia.ausenciaPrincipal != null -> {
                            val principal = infoDia.ausenciaPrincipal!!
                            Text(
                                text = principal.tipo.descricao,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = getAbsenceColor(principal),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        infoDia.temFeriado -> {
                            Text(
                                text = infoDia.feriado?.nome ?: "Feriado",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PurpleFeriado,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (mostrarTipoFeriado) {
                                infoDia.feriado?.tipo?.let { tipo ->
                                    Text(
                                        text = tipo.descricao,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 7.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 8.sp,
                                        color = PurpleFeriado.copy(alpha = 0.75f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        infoDia.isDescanso && !highlightOnlySpecials -> {
                            Text(
                                text = "Descanso",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = PurpleFeriado.copy(alpha = 0.9f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarLegend(mostrarTipoFeriado: Boolean = false) {
    val itemFeriado = if (mostrarTipoFeriado) {
        listOf(
            LegendItem("Nacional", TipoFeriado.NACIONAL.emoji, PurpleFeriado),
            LegendItem("Estadual", TipoFeriado.ESTADUAL.emoji, PurpleFeriado),
            LegendItem("Municipal", TipoFeriado.MUNICIPAL.emoji, PurpleFeriado),
            LegendItem("Facultativo", TipoFeriado.FACULTATIVO.emoji, PurpleFeriado),
            LegendItem("Ponte", TipoFeriado.PONTE.emoji, PurpleFeriado)
        )
    } else {
        listOf(LegendItem("Feriado", "🎉", PurpleFeriado))
    }

    val items = listOf(
        LegendItem("Completo", "✅", Success),
        LegendItem("Férias", "🏖️", Info)
    ) + itemFeriado + listOf(
        LegendItem("Descanso", "🛋️", PurpleFeriado),
        LegendItem("Falta", "❌", Error),
        LegendItem("F. Justificada", "📝", Warning)
    )

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(text = item.emoji, fontSize = 12.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

data class LegendItem(
    val label: String,
    val emoji: String,
    val color: Color
)

private fun getStatusColor(status: StatusDiaResumo): Color {
    return when (status) {
        StatusDiaResumo.DESCANSO,
        StatusDiaResumo.FOLGA -> PurpleFeriado

        StatusDiaResumo.POSITIVO -> Success
        StatusDiaResumo.NEUTRO -> Success
        StatusDiaResumo.ABONADO -> Info
        StatusDiaResumo.SEM_REGISTRO -> SidiaMediumGray
        StatusDiaResumo.NEGATIVO -> Warning
        StatusDiaResumo.FALTA -> Error

        StatusDiaResumo.BLOQUEADO -> Error
        StatusDiaResumo.PENDENTE_JUSTIFICATIVA -> Warning

        StatusDiaResumo.COMPLETO,
        StatusDiaResumo.INCOMPLETO,
        StatusDiaResumo.EM_ANDAMENTO,
        StatusDiaResumo.FUTURO,
        StatusDiaResumo.COM_INFORMACOES,
        StatusDiaResumo.DESCANSO_TRABALHADO -> SidiaMediumGray
    }
}

private fun getAbsenceColor(ausencia: Ausencia): Color {
    return when (ausencia.tipo) {
        TipoAusencia.Ferias -> Info

        TipoAusencia.Feriado.Oficial,
        TipoAusencia.Feriado.DiaPonte,
        TipoAusencia.Feriado.Facultativo -> PurpleFeriado

        TipoAusencia.Atestado,
        TipoAusencia.Falta.Justificada,
        TipoAusencia.DayOff -> Warning

        TipoAusencia.Falta.Injustificada -> Error

        TipoAusencia.Declaracao,
        TipoAusencia.Abono,
        TipoAusencia.CompensacaoBanco,
        TipoAusencia.Treinamento,
        TipoAusencia.Folga -> Color.Gray
    }
}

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