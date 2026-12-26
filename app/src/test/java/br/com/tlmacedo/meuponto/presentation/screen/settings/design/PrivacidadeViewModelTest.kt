package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacidadeViewModelTest {

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun encerrar() = Dispatchers.resetMain()

    @Test
    fun `dialogo de exclusao nao fecha enquanto exclui`() {
        val resultado = CompletableDeferred<Result<Unit>>()
        val auth = mockk<AuthRepository> { coEvery { excluirConta() } coAnswers { resultado.await() } }
        val viewModel = PrivacidadeViewModel(
            mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), auth
        )
        viewModel.abrirDialogExclusao()
        viewModel.atualizarTextoConfirmacao("EXCLUIR")
        viewModel.excluirConta {}

        viewModel.fecharDialogExclusao()

        assertThat(viewModel.uiState.value.mostrarDialogExclusao).isTrue()
        resultado.complete(Result.success(Unit))
        assertThat(viewModel.uiState.value.mostrarDialogExclusao).isFalse()
    }
}
