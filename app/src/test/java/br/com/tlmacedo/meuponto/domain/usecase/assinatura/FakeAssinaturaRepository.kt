package br.com.tlmacedo.meuponto.domain.usecase.assinatura

import android.app.Activity
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaUsuario
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ResultadoCompraAssinatura
import br.com.tlmacedo.meuponto.domain.repository.AssinaturaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Fake simples para testar os use cases de assinatura sem depender do Google Play Billing.
 *
 * Mantém contadores e ordem das chamadas para validar que os use cases apenas orquestram
 * o contrato do repository, sem acoplar teste à implementação real.
 */
internal class FakeAssinaturaRepository : AssinaturaRepository {

    val assinaturaFlow = MutableStateFlow(AssinaturaUsuario(usuarioId = "local_user"))
    val produtosFlow = MutableStateFlow<List<ProdutoAssinatura>>(emptyList())

    var conectarChamadas = 0
        private set

    var carregarProdutosChamadas = 0
        private set

    var comprarChamadas = 0
        private set

    var restaurarComprasChamadas = 0
        private set

    var resultadoCompra: ResultadoCompraAssinatura = ResultadoCompraAssinatura.Iniciada
    var ultimaActivityCompra: Activity? = null
        private set

    var ultimoProdutoCompra: ProdutoAssinatura? = null
        private set

    val ordemChamadas = mutableListOf<String>()

    override fun observarAssinatura(): Flow<AssinaturaUsuario> {
        ordemChamadas += "observarAssinatura"
        return assinaturaFlow
    }

    override fun observarProdutos(): Flow<List<ProdutoAssinatura>> {
        ordemChamadas += "observarProdutos"
        return produtosFlow
    }

    override suspend fun conectar() {
        conectarChamadas++
        ordemChamadas += "conectar"
    }

    override suspend fun carregarProdutos() {
        carregarProdutosChamadas++
        ordemChamadas += "carregarProdutos"
    }

    override suspend fun comprar(activity: Activity, produto: ProdutoAssinatura): ResultadoCompraAssinatura {
        comprarChamadas++
        ultimaActivityCompra = activity
        ultimoProdutoCompra = produto
        ordemChamadas += "comprar"
        return resultadoCompra
    }

    override suspend fun restaurarCompras() {
        restaurarComprasChamadas++
        ordemChamadas += "restaurarCompras"
    }
}
