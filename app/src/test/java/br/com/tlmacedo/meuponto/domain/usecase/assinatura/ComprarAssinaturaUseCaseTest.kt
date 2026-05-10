package br.com.tlmacedo.meuponto.domain.usecase.assinatura

import android.app.Activity
import br.com.tlmacedo.meuponto.domain.model.assinatura.PeriodoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ResultadoCompraAssinatura
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ComprarAssinaturaUseCaseTest {

    @Test
    fun `deve retornar Iniciada quando repository iniciar compra`() = runTest {
        val repository = FakeAssinaturaRepository().apply {
            resultadoCompra = ResultadoCompraAssinatura.Iniciada
        }
        val useCase = ComprarAssinaturaUseCase(repository)
        val activity = mockk<Activity>(relaxed = true)
        val produto = produtoAssinatura()

        val resultado = useCase(activity, produto)

        assertThat(resultado).isEqualTo(ResultadoCompraAssinatura.Iniciada)
        assertThat(repository.comprarChamadas).isEqualTo(1)
        assertThat(repository.ultimaActivityCompra).isSameInstanceAs(activity)
        assertThat(repository.ultimoProdutoCompra).isEqualTo(produto)
    }

    @Test
    fun `deve retornar erro quando repository nao iniciar compra`() = runTest {
        val repository = FakeAssinaturaRepository().apply {
            resultadoCompra = ResultadoCompraAssinatura.BillingIndisponivel
        }
        val useCase = ComprarAssinaturaUseCase(repository)

        val resultado = useCase(
            activity = mockk(relaxed = true),
            produto = produtoAssinatura()
        )

        assertThat(resultado).isEqualTo(ResultadoCompraAssinatura.BillingIndisponivel)
        assertThat(repository.comprarChamadas).isEqualTo(1)
    }

    private fun produtoAssinatura(): ProdutoAssinatura {
        return ProdutoAssinatura(
            productId = "meuponto_premium_monthly",
            titulo = "MeuPonto Premium Mensal",
            descricao = "Plano mensal",
            precoFormatado = "R$ 9,90",
            periodo = PeriodoAssinatura.MENSAL,
            tokenOferta = "token_mensal"
        )
    }
}
