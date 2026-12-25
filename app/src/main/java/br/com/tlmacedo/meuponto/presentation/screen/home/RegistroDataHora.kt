// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/RegistroDataHora.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.components.diaMes
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import br.com.tlmacedo.meuponto.R
import android.content.res.Resources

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
internal fun emQualDia(res: Resources, data: LocalDate, hoje: LocalDate): String =
    if (data == hoje) "" else res.getString(R.string.home_em, diaMes(data, hoje))

/** Troca a hora à mão: mantém o dia da batida (inclusive "do dia seguinte") e apaga a marca de OCR. */
internal fun RegistrarPontoModalState.comHora(hora: LocalTime): RegistrarPontoModalState = copy(
    dataHora = montarDataHoraRegistro(dataCompetencia, hora, isDiaSeguinte),
    showTimePicker = false,
    horaAutoFilled = false
)

/**
 * C-62: a edição muda só a hora. O dia é o REAL da batida, que difere do dia da jornada quando
 * o ponto foi batido depois da meia-noite. Num ponto desses, uma hora que fica mais perto da
 * original na véspera (00:05 corrigido para 23:55) volta para antes da meia-noite.
 */
internal fun dataHoraEditada(ponto: Ponto, hora: LocalTime): LocalDateTime {
    val noDiaReal = LocalDateTime.of(ponto.dataReal, hora)
    val cruzouDeVolta = ponto.diasAposCompetencia > 0 &&
        Duration.between(ponto.dataHora, noDiaReal) > Duration.ofHours(12)
    return if (cruzouDeVolta) noDiaReal.minusDays(1) else noDiaReal
}

/** Dia da jornada quando a data real passa a ser [novaDataReal], mantendo a virada de meia-noite. */
internal fun jornadaAposEdicao(ponto: Ponto, novaDataReal: LocalDate): LocalDate =
    if (novaDataReal == ponto.dataReal) ponto.data else novaDataReal.minusDays(ponto.diasAposCompetencia.toLong())
