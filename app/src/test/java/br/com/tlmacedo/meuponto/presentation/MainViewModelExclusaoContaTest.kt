package br.com.tlmacedo.meuponto.presentation

import android.content.Context
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * A troca de `isPrimeiraExecucao` reinicia a navegação. Durante a exclusão de conta (e com o aviso
 * aberto) ela não pode mudar, senão a tela de Privacidade some antes de o aviso aparecer.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelExclusaoContaTest {

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun encerrar() = Dispatchers.resetMain()

    @Test
    fun `primeira execucao so muda depois que a exclusao libera a navegacao`() = runTest {
        val flagPrimeira = MutableStateFlow(false)
        val segurando = MutableStateFlow(false)
        val preferencias = mockk<PreferenciasRepository>(relaxed = true) {
            every { observarPrimeiraExecucao() } returns flagPrimeira
        }
        val empregos = mockk<EmpregoRepository>(relaxed = true) {
            every { observarTodos() } returns flowOf(emptyList())
        }
        val auth = mockk<AuthRepository>(relaxed = true) {
            every { exclusaoSegurandoNavegacao } returns segurando
        }
        val globais = mockk<PreferenciasGlobaisDataStore>(relaxed = true) {
            every { preferenciasGlobais } returns flowOf(mockk(relaxed = true))
        }
        val contexto = mockk<Context>(relaxed = true)
        val viewModel = MainViewModel(
            preferencias, empregos, mockk(relaxed = true), mockk(relaxed = true), globais,
            mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), auth,
            mockk(relaxed = true), mockk(relaxed = true), contexto, resolvedorDeTeste(contexto)
        )
        val coleta = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.isPrimeiraExecucao.collect {} }

        segurando.value = true
        flagPrimeira.value = true
        assertThat(viewModel.isPrimeiraExecucao.value).isFalse()

        segurando.value = false
        assertThat(viewModel.isPrimeiraExecucao.value).isTrue()
        coVerify(exactly = 1) { auth.retomarExclusaoPendente() }
        viewModel.confirmarAvisoExclusao()
        viewModel.onIdaAoInicioConsumida()
        verify { auth.confirmarAvisoExclusao() }
        verify { auth.consumirIdaAoInicio() }
        coleta.cancel()
    }
}
