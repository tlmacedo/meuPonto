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
import androidx.compose.ui.graphics.compositeOver
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.presentation.screen.history.CategoriaDia
import br.com.tlmacedo.meuponto.presentation.screen.history.FiltroHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.MarcaPeriodo
import br.com.tlmacedo.meuponto.presentation.screen.history.marcaDoDiaNoPeriodo
import br.com.tlmacedo.meuponto.presentation.screen.history.PeriodoHistorico
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Grade de um mês (semanas de domingo a sábado) usada pelo Histórico e pela tela de Ausências.
 * Cada dia é um [CalendarDay]; com [highlightOnlySpecials] só feriados e ausências ganham conteúdo
 * (realçados pela cor do tipo), sem horas nem saldo. A legenda é desenhada à parte por quem chama
 * ([CalendarLegend] com o [ModoLegenda] da grade), salvo com [showLegend].
 */
@Composable
fun CalendarView(
    yearMonth: YearMonth,
    diasHistorico: List<InfoDiaHistorico>,
    modifier: Modifier = Modifier,
    periodosAtivos: List<PeriodoHistorico> = emptyList(),
    /** Período do resumo a destacar com a faixa colorida (só dias do mês corrente); não esmaece nada. */
    periodoDestacado: PeriodoHistorico? = null,
    /** Período do modo em uso que contém um dia (mês de RH ou ciclo): marca o início e o fim de cada um (C-22). */
    periodoDoDia: ((LocalDate) -> PeriodoHistorico?)? = null,
    filtrosAtivos: Set<FiltroHistorico> = emptySet(),
    showLegend: Boolean = false,
    highlightOnlySpecials: Boolean = false,
    /** O que o toque no dia faz, lido pelo leitor de tela ("Abrir dia" no Histórico, "Nova ausência" em Ausências). */
    rotuloAcao: String = stringResource(R.string.comp_abrir_dia),
    /** Dias indexados por data; quem desenha vários meses passa o mesmo mapa para não refazê-lo por mês. */
    diasPorData: Map<LocalDate, InfoDiaHistorico>? = null,
    /** Largura/altura de cada célula: 0.8 por padrão (Ausências); o Histórico no telefone usa 0.68 (3 linhas) e telas grandes, mais larga. */
    proporcaoCelula: Float = 0.8f,
    /** Banco de horas habilitado no emprego: liga a 3ª linha (banco acumulado) das células do Histórico. */
    bancoHabilitado: Boolean = false,
    /** Saldo acumulado do banco ao fim de cada dia, em minutos; `null` = indisponível. */
    bancoAcumuladoDe: (LocalDate) -> Int? = { null },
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
                    // Uma letra só (D S T Q Q S S): cabe em qualquer largura e com fonte grande.
                    text = day.getDisplayName(TextStyle.SHORT, locale).take(1).uppercase(),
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
                                marcaPeriodo = marcaDaFronteira(dayData is CalendarDayData.CurrentMonth, dayData.date, periodoDestacado, periodoDoDia),
                                periodoDestacadoNoDia = marcaDoDiaVisivel(dayData is CalendarDayData.CurrentMonth, dayData.date, periodoDestacado) != MarcaPeriodo.NENHUMA,
                                periodoEhCiclo = periodoDestacado?.ehCiclo == true,
                                rotuloAcao = rotuloAcao,
                                bancoHabilitado = bancoHabilitado,
                                bancoAcumuladoMinutos = if (bancoHabilitado) bancoAcumuladoDe(dayData.date) else null,
                                onClick = { onDateClick(dayData.date) }
                            )
                        }
                    }
                }
            }
        }

        if (showLegend) {
            Spacer(modifier = Modifier.height(16.dp))
            CalendarLegend(if (highlightOnlySpecials) ModoLegenda.SoEspeciais else ModoLegenda.Historico)
            // Respiro para o botão flutuante não cobrir a legenda ao rolar até o fim.
            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}

/**
 * Marca do dia no SEU período (mês de RH ou ciclo que o contém), para o colchete de início e fim de cada período
 * (C-22). Sem [periodoDoDia] (ex.: grade de Ausências) vale só o período destacado, como antes.
 */
internal fun marcaDaFronteira(
    doMesCorrente: Boolean,
    data: LocalDate,
    periodoDestacado: PeriodoHistorico?,
    periodoDoDia: ((LocalDate) -> PeriodoHistorico?)?
): MarcaPeriodo =
    if (doMesCorrente && periodoDoDia != null && periodoDestacado != null) {
        marcaDoDiaNoPeriodo(data, periodoDoDia(data))
    } else {
        marcaDoDiaVisivel(doMesCorrente, data, periodoDestacado)
    }

/** Marca do período só para dias do mês corrente; os de outro mês (OtherMonth) nunca recebem faixa. */
internal fun marcaDoDiaVisivel(doMesCorrente: Boolean, data: LocalDate, periodo: PeriodoHistorico?): MarcaPeriodo =
    if (doMesCorrente) marcaDoDiaNoPeriodo(data, periodo) else MarcaPeriodo.NENHUMA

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


/** Qual grade a legenda descreve. */
enum class ModoLegenda {
    /** Histórico: hoje, pendência e saldo do dia (feriado/ausência já têm rótulo na célula). */
    Historico,

    /** Ausências (`highlightOnlySpecials`): só os tipos realçados por cor. */
    SoEspeciais
}

/** Legenda das marcas reais da grade, sem emojis; cada [modo] lista só o que aquela grade mostra. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarLegend(modo: ModoLegenda = ModoLegenda.Historico, modifier: Modifier = Modifier) {
    val cores = MaterialTheme.colorScheme
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (modo) {
            ModoLegenda.Historico -> {
                ItemLegenda(stringResource(R.string.comp_hoje)) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .border(2.dp, cores.primary, MaterialTheme.shapes.extraSmall)
                    )
                }
                // A marca acende também para divergência de integridade; o número do cabeçalho não.
                ItemLegenda(stringResource(R.string.comp_pendencia)) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(corDePendencia())
                    )
                }
                ItemLegenda(stringResource(R.string.comp_ausencia)) { AmostraCategoria(CategoriaDia.FERIAS) }
                ItemLegenda(stringResource(R.string.comp_falta_feriado)) { AmostraCategoria(CategoriaDia.FALTA) }
            }

            ModoLegenda.SoEspeciais -> {
                AmostraTipo(stringResource(R.string.comp_feriado), MaterialTheme.appColors.purple)
                AmostraTipo(stringResource(R.string.comp_ferias), corDoTipoDeAusencia(TipoAusencia.Ferias))
                AmostraTipo(stringResource(R.string.comp_atestado_falta_just_day_off), corDoTipoDeAusencia(TipoAusencia.Atestado))
                AmostraTipo(stringResource(R.string.comp_falta), corDoTipoDeAusencia(TipoAusencia.Falta.Injustificada))
                AmostraTipo(stringResource(R.string.comp_outras), corDoTipoDeAusencia(TipoAusencia.Folga))
            }
        }
    }
}

/** Amostra com o tom suave da categoria do Histórico (o mesmo fundo da célula). */
@Composable
private fun AmostraCategoria(categoria: CategoriaDia) {
    Box(
        Modifier
            .size(14.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(fundoTingidoDaCategoria(categoria))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraSmall)
    )
}

/** Amostra com o mesmo realce da célula (cor do tipo sobre a superfície do dia) e contorno. */
@Composable
private fun AmostraTipo(rotulo: String, cor: Color) {
    val cores = MaterialTheme.colorScheme
    ItemLegenda(rotulo) {
        Box(
            Modifier
                .size(14.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(cor.copy(alpha = ALFA_REALCE_ESPECIAL).compositeOver(cores.surfaceContainerHigh))
                .border(1.dp, cor, MaterialTheme.shapes.extraSmall)
        )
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