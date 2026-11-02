package br.com.tlmacedo.meuponto.domain.model.pendencias

import br.com.tlmacedo.meuponto.domain.model.JustificativaDia
import java.time.LocalDate

/**
 * Dados de fora do dia necessários para decidir se um dia útil sem registro vira pendência.
 *
 * @property primeiraBatida data do primeiro ponto do emprego; dias até ela (inclusive) nunca
 * viram pendência, e sem nenhuma batida (`null`) não há pendência alguma.
 * @property justificativa justificativa já salva para o dia, se houver.
 */
data class ContextoDiaSemRegistro(
    val primeiraBatida: LocalDate?,
    val justificativa: JustificativaDia?
)
