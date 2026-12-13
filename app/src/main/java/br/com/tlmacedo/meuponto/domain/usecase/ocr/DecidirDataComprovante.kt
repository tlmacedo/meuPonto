package br.com.tlmacedo.meuponto.domain.usecase.ocr

import java.time.LocalDate

/** Destino de um comprovante conforme a data lida nele. */
enum class DecisaoDataComprovante { SEGUE, DIVERGENTE, DIA_SEGUINTE, FUTURA }

/**
 * C-60: compara a data do comprovante com o dia aberto na tela.
 *
 * O dia seguinte é tratado à parte porque pode ser a saída de uma jornada que
 * virou a meia-noite. Data depois de [hoje] indica leitura errada.
 */
fun decidirDataComprovante(
    dataLida: LocalDate?,
    dataCompetencia: LocalDate,
    hoje: LocalDate
): DecisaoDataComprovante = when {
    dataLida == null || dataLida == dataCompetencia -> DecisaoDataComprovante.SEGUE
    dataLida.isAfter(hoje) -> DecisaoDataComprovante.FUTURA
    dataLida == dataCompetencia.plusDays(1) -> DecisaoDataComprovante.DIA_SEGUINTE
    else -> DecisaoDataComprovante.DIVERGENTE
}
