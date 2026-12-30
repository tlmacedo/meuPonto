package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial

/** Rótulo do tipo de lançamento salarial do cargo (C-88): o domínio não conhece `R`. */
@StringRes
fun TipoAjusteSalarial.rotuloRes(): Int = when (this) {
    TipoAjusteSalarial.AUMENTO -> R.string.dom_emprego_ajuste_salarial_aumento
    TipoAjusteSalarial.AJUSTE -> R.string.dom_emprego_ajuste_salarial_ajuste
    TipoAjusteSalarial.PREMIACAO -> R.string.dom_emprego_ajuste_salarial_premiacao
    TipoAjusteSalarial.DISSIDIO -> R.string.dom_emprego_ajuste_salarial_dissidio
}
