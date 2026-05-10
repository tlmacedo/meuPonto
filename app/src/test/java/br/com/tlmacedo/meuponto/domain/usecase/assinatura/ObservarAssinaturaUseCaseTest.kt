package br.com.tlmacedo.meuponto.domain.usecase.assinatura

import app.cash.turbine.test
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaUsuario
import br.com.tlmacedo.meuponto.domain.model.assinatura.OrigemAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ObservarAssinaturaUseCaseTest {

    @Test
    fun `deve repassar flow de assinatura do repository`() = runTest {
        val repository = FakeAssinaturaRepository()
        val useCase = ObservarAssinaturaUseCase(repository)

        useCase().test {
            assertThat(awaitItem().plano).isEqualTo(PlanoAssinatura.FREE)

            val premium = AssinaturaUsuario(
                usuarioId = "local_user",
                plano = PlanoAssinatura.PREMIUM,
                origem = OrigemAssinatura.GOOGLE_PLAY
            )
            repository.assinaturaFlow.value = premium

            assertThat(awaitItem()).isEqualTo(premium)
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(repository.ordemChamadas).contains("observarAssinatura")
    }
}
