package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado

/** Rótulo do tipo de feriado (C-88): o domínio não conhece `R`. */
@StringRes
fun TipoFeriado.rotuloRes(): Int = when (this) {
    TipoFeriado.NACIONAL -> R.string.dom_feriado_tipo_nacional
    TipoFeriado.ESTADUAL -> R.string.dom_feriado_tipo_estadual
    TipoFeriado.MUNICIPAL -> R.string.dom_feriado_tipo_municipal
    TipoFeriado.FACULTATIVO -> R.string.dom_feriado_tipo_facultativo
    TipoFeriado.PONTE -> R.string.dom_feriado_tipo_ponte
}

/**
 * Descrição longa da recorrência. Só entra no texto pesquisável da busca de dias; o formulário do feriado usa
 * `rotuloRecorrencia`, que tem outra frase.
 */
@StringRes
fun RecorrenciaFeriado.descricaoRes(): Int = when (this) {
    RecorrenciaFeriado.ANUAL -> R.string.dom_feriado_recorrencia_anual
    RecorrenciaFeriado.UNICO -> R.string.dom_feriado_recorrencia_unico
}
