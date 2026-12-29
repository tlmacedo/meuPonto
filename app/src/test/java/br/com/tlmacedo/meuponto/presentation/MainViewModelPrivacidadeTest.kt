package br.com.tlmacedo.meuponto.presentation

import android.content.Context
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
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

/** Chaves antigas e avisos do bloqueio na raiz do app (C-100). */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelPrivacidadeTest {

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun encerrar() = Dispatchers.resetMain()

    /** Sem valor nas preferências globais, a avaliação da splash falharia fora do que se testa aqui. */
    private val globais = mockk<PreferenciasGlobaisDataStore>(relaxed = true) {
        every { preferenciasGlobais } returns flowOf(mockk(relaxed = true))
    }

    private val contexto = mockk<Context>(relaxed = true)

    private fun viewModel(preferencias: PreferenciasRepository) = MainViewModel(
        preferencias, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
        globais, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), contexto, resolvedorDeTeste(contexto)
    )

    @Test
    fun abrirOAppMigraAsChavesAntigas() {
        val preferencias = mockk<PreferenciasRepository>(relaxed = true)

        viewModel(preferencias)

        coVerify(exactly = 1) { preferencias.migrarChavesAntigasDePrivacidade() }
    }

    @Test
    fun falhaNaMigracaoNaoDerrubaOApp() = runTest {
        // Dentro do runTest: exceção solta no viewModelScope reprova este teste, e não um seguinte.
        val preferencias = mockk<PreferenciasRepository>(relaxed = true) {
            coEvery { migrarChavesAntigasDePrivacidade() } throws IOException("disco")
        }

        viewModel(preferencias)
        Unit
    }

    @Test
    fun avisosSaoLidosEMarcadosComoVistos() = runTest {
        val preferencias = mockk<PreferenciasRepository>(relaxed = true) {
            every { observarAvisoChavesAntigasPendente() } returns MutableStateFlow(true)
            every { observarAvisoBloqueioDesligadoPendente() } returns MutableStateFlow(true)
        }
        val viewModel = viewModel(preferencias)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.avisoChavesAntigasPendente.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.avisoBloqueioDesligadoPendente.collect {}
        }
        assertThat(viewModel.avisoChavesAntigasPendente.value).isTrue()
        assertThat(viewModel.avisoBloqueioDesligadoPendente.value).isTrue()

        viewModel.marcarAvisoChavesAntigasVisto()
        viewModel.confirmarAvisoBloqueioDesligado()

        coVerify { preferencias.marcarAvisoChavesAntigasVisto() }
        coVerify { preferencias.definirAvisoBloqueioDesligadoPendente(false) }
    }
}
