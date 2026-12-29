package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.TipoEventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.TipoFechamento

/** Rótulo do tipo de fechamento de período (C-88): o domínio não conhece `R`. */
@StringRes
fun TipoFechamento.rotuloRes(): Int = when (this) {
    TipoFechamento.SEMANAL -> R.string.dom_banco_horas_fechamento_semanal
    TipoFechamento.MENSAL -> R.string.dom_banco_horas_fechamento_mensal
    TipoFechamento.BANCO_HORAS -> R.string.dom_banco_horas_fechamento_banco_horas
    TipoFechamento.CICLO_BANCO_AUTOMATICO -> R.string.dom_banco_horas_fechamento_ciclo_automatico
}

/** Rótulo do tipo de evento da linha do tempo do banco de horas (C-88). */
@StringRes
fun TipoEventoBancoHoras.rotuloRes(): Int = when (this) {
    TipoEventoBancoHoras.ZERAMENTO_CICLO -> R.string.dom_banco_horas_evento_zeramento_ciclo
    TipoEventoBancoHoras.AJUSTE_MANUAL -> R.string.dom_banco_horas_evento_ajuste_manual
    TipoEventoBancoHoras.IMPORTACAO -> R.string.dom_banco_horas_evento_importacao
    TipoEventoBancoHoras.CORRECAO -> R.string.dom_banco_horas_evento_correcao
}
