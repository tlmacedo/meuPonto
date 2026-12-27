package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.lifecycle.ViewModelStore
import br.com.tlmacedo.meuponto.data.remote.firebase.FirebaseAuthBridge
import br.com.tlmacedo.meuponto.data.repository.AuthRepositoryImpl
import br.com.tlmacedo.meuponto.data.service.LimpezaDadosUsuario
import br.com.tlmacedo.meuponto.data.service.MarcadorExclusaoConta
import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoVisibilidade
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacidadeViewModelTest {

    @get:Rule
    val pasta = TemporaryFolder()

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
    fun `chave ocultar le e grava a preferencia nova de recentes`() {
        val visibilidade = MutableStateFlow(ConfiguracaoVisibilidade(ocultarRecentes = true))
        val preferencias = mockk<PreferenciasRepository>(relaxed = true) {
            every { observarConfiguracaoVisibilidade() } returns visibilidade
        }
        val viewModel = PrivacidadeViewModel(
            mockk(relaxed = true), preferencias, mockk(relaxed = true), mockk(relaxed = true),
            mockk(relaxed = true)
        )
        assertThat(viewModel.uiState.value.ocultarPreview).isTrue()

        viewModel.toggleOcultarPreview(false)

        coVerify(exactly = 1) { preferencias.definirOcultarRecentes(false) }
    }

    @Test
    fun `dialogo de exclusao nao fecha enquanto exclui`() {
        val resultado = CompletableDeferred<Result<ResultadoExclusaoConta>>()
        val auth = mockk<AuthRepository> { coEvery { excluirConta() } coAnswers { resultado.await() } }
        val viewModel = viewModelCom(auth)
        viewModel.excluirConta()

        viewModel.fecharDialogExclusao()

        assertThat(viewModel.uiState.value.mostrarDialogExclusao).isTrue()
        resultado.complete(Result.success(ResultadoExclusaoConta()))
        assertThat(viewModel.uiState.value.mostrarDialogExclusao).isFalse()
    }

    @Test
    fun `aviso pendente sobrevive ao descarte da tela`() {
        val marcador = MarcadorExclusaoConta(mockk { every { noBackupFilesDir } returns pasta.root })
        val limpeza = mockk<LimpezaDadosUsuario>(relaxed = true) {
            coEvery { cancelarAgendamentos() } returns emptyList()
            coEvery { apagarDados() } returns listOf("cache")
        }
        val firebase = mockk<FirebaseAuthBridge>(relaxed = true) {
            coEvery { excluirUsuarioAtual() } returns Result.success(Unit)
        }
        val repository = AuthRepositoryImpl(
            mockk(relaxed = true), firebase, mockk(relaxed = true), limpeza,
            mockk(relaxed = true), marcador, UnconfinedTestDispatcher()
        )
        val tela = ViewModelStore()
        val viewModel = viewModelCom(repository)
        tela.put("privacidade", viewModel)

        viewModel.excluirConta()
        tela.clear()

        assertThat(repository.avisoExclusao.value)
            .isEqualTo(ResultadoExclusaoConta(limpezaIncompleta = true))
        assertThat(repository.exclusaoSegurandoNavegacao.value).isTrue()
        assertThat(marcador.existe()).isTrue()
    }

    @Test
    fun `erro antes de apagar o banco mantem a pessoa na tela`() {
        val viewModel = viewModelCom(authQueDevolve(Result.failure(IllegalStateException("x"))))

        viewModel.excluirConta()

        assertThat(viewModel.uiState.value.mostrarDialogExclusao).isTrue()
        assertThat(viewModel.uiState.value.erroExclusao).isNotNull()
        assertThat(viewModel.uiState.value.isExcluindo).isFalse()
    }
}
