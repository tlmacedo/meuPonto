package br.com.tlmacedo.meuponto.domain.repository

import android.app.Activity
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaUsuario
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura
import kotlinx.coroutines.flow.Flow

/**
 * Contrato central da feature de assinatura.
 *
 * A UI não conhece Google Play Billing diretamente.
 * Isso facilita testes, fallback local e futura validação por backend.
 */
interface AssinaturaRepository {

    fun observarAssinatura(): Flow<AssinaturaUsuario>

    fun observarProdutos(): Flow<List<ProdutoAssinatura>>

    suspend fun conectar()

    suspend fun carregarProdutos()

    suspend fun comprar(activity: Activity, produto: ProdutoAssinatura): Boolean

    suspend fun restaurarCompras()
}

