// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/RegistroDataHora.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.components.diaMes
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Data e hora reais da batida: "do dia seguinte" soma um dia ao dia da jornada. */
internal fun montarDataHoraRegistro(
    dataCompetencia: LocalDate,
    hora: LocalTime,
    isDiaSeguinte: Boolean
): LocalDateTime {
    val dataReal = if (isDiaSeguinte) dataCompetencia.plusDays(1) else dataCompetencia
    return LocalDateTime.of(dataReal, hora)
}

/** " em 09/12" quando o ponto entra em um dia que não é hoje (com o ano, se for outro). */
internal fun emQualDia(data: LocalDate, hoje: LocalDate): String =
    if (data == hoje) "" else " em ${diaMes(data, hoje)}"

/** Troca a hora à mão: mantém o dia da batida (inclusive "do dia seguinte") e apaga a marca de OCR. */
internal fun RegistrarPontoModalState.comHora(hora: LocalTime): RegistrarPontoModalState = copy(
    dataHora = montarDataHoraRegistro(dataCompetencia, hora, isDiaSeguinte),
    showTimePicker = false,
    horaAutoFilled = false
)

/**
 * C-62: a edição muda só a hora. O dia é o REAL da batida, que difere do dia da jornada quando
 * o ponto foi batido depois da meia-noite.
 */
internal fun dataHoraEditada(ponto: Ponto, hora: LocalTime): LocalDateTime =
    LocalDateTime.of(ponto.dataReal, hora)

/** Dia da jornada quando a data real passa a ser [novaDataReal], mantendo a virada de meia-noite. */
internal fun jornadaAposEdicao(ponto: Ponto, novaDataReal: LocalDate): LocalDate =
    novaDataReal.minusDays(ponto.diasAposCompetencia.toLong())
