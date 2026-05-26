package br.com.tlmacedo.meuponto.domain.usecase.ads

import app.cash.turbine.test
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaUsuario
import br.com.tlmacedo.meuponto.domain.model.assinatura.OrigemAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import br.com.tlmacedo.meuponto.domain.usecase.assinatura.FakeAssinaturaRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDateTime

class PodeExibirAnunciosUseCaseTest {

    @Test
    fun `deve permitir anuncios para usuario free`() = runTest {
        val repository = FakeAssinaturaRepository()
        val useCase = PodeExibirAnunciosUseCase(repository)

        useCase().test {
            assertThat(awaitItem()).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deve bloquear anuncios para usuario premium ativo`() = runTest {
        val repository = FakeAssinaturaRepository().apply {
            assinaturaFlow.value = AssinaturaUsuario(
                usuarioId = "local_user",
                plano = PlanoAssinatura.PREMIUM,
                origem = OrigemAssinatura.GOOGLE_PLAY
            )
        }
        val useCase = PodeExibirAnunciosUseCase(repository)

        useCase().test {
            assertThat(awaitItem()).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deve bloquear anuncios para usuario pro ativo`() = runTest {
        val repository = FakeAssinaturaRepository().apply {
            assinaturaFlow.value = AssinaturaUsuario(
                usuarioId = "local_user",
                plano = PlanoAssinatura.PRO,
                origem = OrigemAssinatura.ADMIN
            )
        }
        val useCase = PodeExibirAnunciosUseCase(repository)

        useCase().test {
            assertThat(awaitItem()).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deve permitir anuncios quando assinatura premium estiver expirada`() = runTest {
        val repository = FakeAssinaturaRepository().apply {
            assinaturaFlow.value = AssinaturaUsuario(
                usuarioId = "local_user",
                plano = PlanoAssinatura.PREMIUM,
                origem = OrigemAssinatura.GOOGLE_PLAY,
                expiraEm = LocalDateTime.now().minusDays(1)
            )
        }
        val useCase = PodeExibirAnunciosUseCase(repository)

        useCase().test {
            assertThat(awaitItem()).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deve emitir apenas quando permissao de anuncio mudar`() = runTest {
        val repository = FakeAssinaturaRepository()
        val useCase = PodeExibirAnunciosUseCase(repository)

        useCase().test {
            assertThat(awaitItem()).isTrue()

            repository.assinaturaFlow.value = AssinaturaUsuario(
                usuarioId = "local_user",
                plano = PlanoAssinatura.FREE,
                origem = OrigemAssinatura.LOCAL
            )
            expectNoEvents()

            repository.assinaturaFlow.value = AssinaturaUsuario(
                usuarioId = "local_user",
                plano = PlanoAssinatura.PREMIUM,
                origem = OrigemAssinatura.GOOGLE_PLAY
            )
            assertThat(awaitItem()).isFalse()

            cancelAndIgnoreRemainingEvents()
        }
    }
}
