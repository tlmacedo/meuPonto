package br.com.tlmacedo.meuponto.domain.usecase.assinatura

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RestaurarComprasUseCaseTest {

    @Test
    fun `deve solicitar restauracao de compras ao repository`() = runTest {
        val repository = FakeAssinaturaRepository()
        val useCase = RestaurarComprasUseCase(repository)

        useCase()

        assertThat(repository.restaurarComprasChamadas).isEqualTo(1)
        assertThat(repository.ordemChamadas).containsExactly("restaurarCompras")
    }
}
