package br.com.tlmacedo.meuponto.domain.usecase.assinatura

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CarregarProdutosAssinaturaUseCaseTest {

    @Test
    fun `deve conectar antes de carregar produtos`() = runTest {
        val repository = FakeAssinaturaRepository()
        val useCase = CarregarProdutosAssinaturaUseCase(repository)

        useCase()

        assertThat(repository.conectarChamadas).isEqualTo(1)
        assertThat(repository.carregarProdutosChamadas).isEqualTo(1)
        assertThat(repository.ordemChamadas).containsExactly(
            "conectar",
            "carregarProdutos"
        ).inOrder()
    }
}
