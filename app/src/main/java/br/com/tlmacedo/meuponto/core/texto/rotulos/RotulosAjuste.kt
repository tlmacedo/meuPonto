package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo

/** Rótulo do tipo de ajuste de saldo (C-88): o domínio não conhece `R`. */
@StringRes
fun TipoAjusteSaldo.rotuloRes(): Int = when (this) {
    TipoAjusteSaldo.MANUAL -> R.string.dom_ajuste_tipo_manual
    TipoAjusteSaldo.CORRECAO -> R.string.dom_ajuste_tipo_correcao
    TipoAjusteSaldo.MIGRACAO -> R.string.dom_ajuste_tipo_migracao
    TipoAjusteSaldo.SALDO_INICIAL -> R.string.dom_ajuste_tipo_saldo_inicial
    TipoAjusteSaldo.ZERAR_BANCO -> R.string.dom_ajuste_tipo_zerar_banco
    TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO -> R.string.dom_ajuste_tipo_zerar_banco_automatico
    TipoAjusteSaldo.ZERAR_BANCO_MANUAL -> R.string.dom_ajuste_tipo_zerar_banco_manual
    TipoAjusteSaldo.COMPENSACAO -> R.string.dom_ajuste_tipo_compensacao
    TipoAjusteSaldo.ABONO -> R.string.dom_ajuste_tipo_abono
    TipoAjusteSaldo.DESCONTO -> R.string.dom_ajuste_tipo_desconto
    TipoAjusteSaldo.INFORMATIVO -> R.string.dom_ajuste_tipo_informativo
    TipoAjusteSaldo.CONCILIACAO_EXCEDENTE -> R.string.dom_ajuste_tipo_conciliacao_excedente
    TipoAjusteSaldo.OUTRO -> R.string.dom_ajuste_tipo_outro
}
