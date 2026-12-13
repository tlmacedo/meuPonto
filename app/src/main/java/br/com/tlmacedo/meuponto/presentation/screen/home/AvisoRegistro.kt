package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.usecase.ponto.ConflitoIntervalo
import java.time.LocalDateTime

/** Aviso em diálogo que interrompe o registro de um ponto. */
sealed interface AvisoRegistro {
    /** C-61: o horário pretendido está a menos de 5 minutos de um ponto já gravado. */
    data class IntervaloMinimo(val conflito: ConflitoIntervalo, val tentativa: LocalDateTime) : AvisoRegistro
}
