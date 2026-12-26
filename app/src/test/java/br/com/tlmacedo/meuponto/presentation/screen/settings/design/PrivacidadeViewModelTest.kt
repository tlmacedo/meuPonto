package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.verify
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

    private fun viewModelCom(auth: AuthRepository) = PrivacidadeViewModel(
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), auth
    ).apply {
        abrirDialogExclusao()
        atualizarTextoConfirmacao("EXCLUIR")
    }

    private fun authQueDevolve(resultado: Result<ResultadoExclusaoConta>) =
        mockk<AuthRepository>(relaxUnitFun = true) { coEvery { excluirConta() } returns resultado }

    @Test
    fun `dialogo de exclusao nao fecha enquanto exclui`() {
        val resultado = CompletableDeferred<Result<ResultadoExclusaoConta>>()
        val auth = mockk<AuthRepository> { coEvery { excluirConta() } coAnswers { resultado.await() } }
        val viewModel = viewModelCom(auth)
        viewModel.excluirConta {}

        viewModel.fecharDialogExclusao()

        assertThat(viewModel.uiState.value.mostrarDialogExclusao).isTrue()
        resultado.complete(Result.success(ResultadoExclusaoConta()))
        assertThat(viewModel.uiState.value.mostrarDialogExclusao).isFalse()
    }

    @Test
    fun `sem pendencias vai direto ao inicio`() {
        val viewModel = viewModelCom(authQueDevolve(Result.success(ResultadoExclusaoConta())))
        var saidas = 0

        viewModel.excluirConta { saidas++ }

        assertThat(saidas).isEqualTo(1)
        assertThat(viewModel.uiState.value.avisoExclusao).isNull()
    }

    private fun verificarAvisoAntesDeSair(esperado: ResultadoExclusaoConta) {
        val auth = authQueDevolve(Result.success(esperado))
        val viewModel = viewModelCom(auth)
        var saidas = 0

        viewModel.excluirConta { saidas++ }

        assertThat(saidas).isEqualTo(0)
        assertThat(viewModel.uiState.value.avisoExclusao).isEqualTo(esperado)
        assertThat(viewModel.uiState.value.mostrarDialogExclusao).isFalse()
        verify(exactly = 0) { auth.liberarNavegacaoAposExclusao() }

        viewModel.confirmarAvisoExclusao { saidas++ }
        viewModel.confirmarAvisoExclusao { saidas++ }

        assertThat(saidas).isEqualTo(1)
        assertThat(viewModel.uiState.value.avisoExclusao).isNull()
        verify(exactly = 1) { auth.liberarNavegacaoAposExclusao() }
    }

    @Test
    fun `conta online pendente avisa antes de sair`() =
        verificarAvisoAntesDeSair(ResultadoExclusaoConta(contaOnlinePendente = true))

    @Test
    fun `limpeza incompleta avisa antes de sair`() =
        verificarAvisoAntesDeSair(ResultadoExclusaoConta(limpezaIncompleta = true))

    @Test
    fun `as duas pendencias aparecem no mesmo aviso`() = verificarAvisoAntesDeSair(
        ResultadoExclusaoConta(contaOnlinePendente = true, limpezaIncompleta = true)
    )

    @Test
    fun `erro antes de apagar o banco mantem a pessoa na tela`() {
        val viewModel = viewModelCom(authQueDevolve(Result.failure(IllegalStateException("x"))))
        var saidas = 0

        viewModel.excluirConta { saidas++ }

        assertThat(saidas).isEqualTo(0)
        assertThat(viewModel.uiState.value.mostrarDialogExclusao).isTrue()
        assertThat(viewModel.uiState.value.erroExclusao).isNotNull()
        assertThat(viewModel.uiState.value.isExcluindo).isFalse()
    }
}
