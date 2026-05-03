package br.com.tlmacedo.meuponto.presentation.screen.assinatura

import android.app.Activity
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura

sealed interface AssinaturaAction {
    data object Carregar : AssinaturaAction
    data class Comprar(val activity: Activity, val produto: ProdutoAssinatura) : AssinaturaAction
    data object Restaurar : AssinaturaAction
}

