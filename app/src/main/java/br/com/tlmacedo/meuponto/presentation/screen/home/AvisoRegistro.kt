package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.PontoOcrResult
import java.time.LocalDate
import java.time.LocalTime
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ConflitoIntervalo
import java.time.LocalDateTime

/** Aviso em diálogo que interrompe o registro de um ponto. */
sealed interface AvisoRegistro {
    /** C-61: o horário pretendido está a menos de 5 minutos de um ponto já gravado. */
    data class IntervaloMinimo(val conflito: ConflitoIntervalo, val tentativa: LocalDateTime) : AvisoRegistro

    /** C-60: a data do comprovante não é o dia aberto na tela. */
    data class DataDivergente(
        val dataComprovante: LocalDate,
        val dataTela: LocalDate,
        val hora: LocalTime?
    ) : AvisoRegistro

    /** C-60: comprovante do dia seguinte, que pode ser a saída da jornada da tela. */
    data class DiaSeguinte(
        val dataComprovante: LocalDate,
        val dataTela: LocalDate,
        val hora: LocalTime?
    ) : AvisoRegistro

    /** C-60: vários comprovantes, com pelo menos uma data que não é a da tela. */
    data class DatasNoLote(
        val resultados: List<PontoOcrResult>,
        val datas: List<LocalDate>,
        val dataTela: LocalDate
    ) : AvisoRegistro

    /** C-60: a data ainda não chegou; a leitura está errada. */
    data class DataFutura(val dataComprovante: LocalDate) : AvisoRegistro
}
