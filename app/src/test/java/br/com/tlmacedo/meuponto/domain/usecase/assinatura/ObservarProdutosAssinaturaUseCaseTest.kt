package br.com.tlmacedo.meuponto.domain.usecase.assinatura

import app.cash.turbine.test
import br.com.tlmacedo.meuponto.domain.model.assinatura.PeriodoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ObservarProdutosAssinaturaUseCaseTest {

    @Test
    fun `deve repassar flow de produtos do repository`() = runTest {
        val repository = FakeAssinaturaRepository()
        val useCase = ObservarProdutosAssinaturaUseCase(repository)

        useCase().test {
            assertThat(awaitItem()).isEmpty()

            val produtos = listOf(
                ProdutoAssinatura(
                    productId = "meuponto_premium_yearly",
                    titulo = "MeuPonto Premium Anual",
                    descricao = "Plano anual",
                    precoFormatado = "R$ 89,90",
                    periodo = PeriodoAssinatura.ANUAL,
                    tokenOferta = "token_anual",
                    destaque = true
                )
            )

            repository.produtosFlow.value = produtos

            assertThat(awaitItem()).isEqualTo(produtos)
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(repository.ordemChamadas).contains("observarProdutos")
    }
}
