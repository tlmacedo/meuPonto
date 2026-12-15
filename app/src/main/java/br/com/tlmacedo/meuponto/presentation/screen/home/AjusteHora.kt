// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/AjusteHora.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Ajuste de hora feito direto no cartão do registro de ponto. */
sealed interface AjusteHora {
    data class Minutos(val delta: Long) : AjusteHora
    data object Agora : AjusteHora
}

/**
 * A batida vale por minuto e o ajuste nunca troca o dia: − e + param em 00:00 e 23:59, e "Agora" só vale
 * quando hoje é o dia da batida (nulo caso contrário). Outro dia é escolha explícita em "Do dia seguinte".
 */
internal fun aplicarAjuste(atual: LocalDateTime, ajuste: AjusteHora, agora: LocalDateTime): LocalTime? =
    when (ajuste) {
        is AjusteHora.Minutos -> {
            val minutos = atual.toLocalTime().toSecondOfDay() / 60 + ajuste.delta
            LocalTime.ofSecondOfDay(minutos.coerceIn(0L, ULTIMO_MINUTO) * 60)
        }
        AjusteHora.Agora ->
            agora.toLocalTime().truncatedTo(ChronoUnit.MINUTES)
                .takeIf { agora.toLocalDate() == atual.toLocalDate() }
    }

private const val ULTIMO_MINUTO = 23L * 60 + 59
