// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/AjusteHora.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Ajuste de hora feito direto no cartão do registro de ponto. */
sealed interface AjusteHora {
    data class Minutos(val delta: Long) : AjusteHora
    data object Agora : AjusteHora
}

/** A batida vale por minuto. Passar da meia-noite dá a volta no relógio e não muda o dia do registro. */
internal fun aplicarAjuste(hora: LocalTime, ajuste: AjusteHora, agora: LocalTime): LocalTime =
    when (ajuste) {
        is AjusteHora.Minutos -> hora.plusMinutes(ajuste.delta)
        AjusteHora.Agora -> agora
    }.truncatedTo(ChronoUnit.MINUTES)
