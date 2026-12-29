package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.data.service.LocationService
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.android.gms.maps.model.LatLng
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Padrão de salvar (C-92) no Local de trabalho: contagem, descartar e salvar sem trocar o mapa por spinner. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
@OptIn(ExperimentalCoroutinesApi::class)
class LocalizacaoTrabalhoViewModelSalvarTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val configuracaoRepository = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
    private val empregoRepository = mockk<EmpregoRepository>(relaxed = true)
    private val locationService = mockk<LocationService>(relaxed = true)

    private val salvo = LatLng(-3.1, -60.0)

    private fun viewModel(comLocal: Boolean = true): LocalizacaoTrabalhoViewModel {
        every { locationService.hasLocationPermission() } returns false
        coEvery { configuracaoRepository.buscarPorEmpregoId(5L) } returns ConfiguracaoEmprego(
            id = 9L, empregoId = 5L,
            latitude = if (comLocal) salvo.latitude else null,
            longitude = if (comLocal) salvo.longitude else null,
            raioGeofencing = 200,
        )
        return LocalizacaoTrabalhoViewModel(
            RuntimeEnvironment.getApplication(), resolvedorDeTeste(RuntimeEnvironment.getApplication()),
            SavedStateHandle(mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 5L)),
            configuracaoRepository, empregoRepository, locationService,
        )
    }

    private fun coletar(vm: LocalizacaoTrabalhoViewModel): Pair<MutableList<LocalizacaoTrabalhoEvent>, Job> {
        val eventos = mutableListOf<LocalizacaoTrabalhoEvent>()
        val job = CoroutineScope(UnconfinedTestDispatcher()).launch { vm.eventos.collect { eventos += it } }
        return eventos to job
    }

    @Test
    fun `recem carregado tem zero alteracoes`() {
        val s = viewModel().uiState.value

        assertEquals(0, s.totalAlteracoes)
        assertFalse(s.houveMudanca)
    }

    @Test
    fun `ponto e raio contam uma alteracao cada e descartar volta ao salvo`() {
        val vm = viewModel()

        vm.onAction(LocalizacaoTrabalhoAction.SelecionarLocalizacao(LatLng(-3.2, -60.1)))
        vm.onAction(LocalizacaoTrabalhoAction.AlterarRaio(500))
        assertEquals(2, vm.uiState.value.totalAlteracoes)

        vm.descartar()

        val s = vm.uiState.value
        assertEquals(0, s.totalAlteracoes)
        assertEquals(salvo, s.localizacaoSelecionada)
        assertEquals(200, s.raioMetros)
    }

    @Test
    fun `sem ponto escolhido o raio nao conta e nao ha o que salvar`() {
        val vm = viewModel(comLocal = false)

        vm.onAction(LocalizacaoTrabalhoAction.AlterarRaio(500))
        assertEquals(0, vm.uiState.value.totalAlteracoes)
        assertFalse(vm.uiState.value.podeSalvar)

        vm.onAction(LocalizacaoTrabalhoAction.Salvar)
        coVerify(exactly = 0) { configuracaoRepository.atualizar(any()) }
        coVerify(exactly = 0) { configuracaoRepository.inserir(any()) }
    }

    @Test
    fun `salvar grava, liga a localizacao, fica na tela e rebaseia sem spinner`() {
        val vm = viewModel()
        val gravado = slot<ConfiguracaoEmprego>()
        coEvery { configuracaoRepository.atualizar(capture(gravado)) } returns Unit
        val (eventos, job) = coletar(vm)

        vm.onAction(LocalizacaoTrabalhoAction.SelecionarLocalizacao(LatLng(-3.2, -60.1)))
        vm.onAction(LocalizacaoTrabalhoAction.AlterarRaio(500))
        vm.onAction(LocalizacaoTrabalhoAction.Salvar)

        assertEquals(-3.2, gravado.captured.latitude!!, 0.0)
        assertEquals(500, gravado.captured.raioGeofencing)
        assertTrue(gravado.captured.habilitarLocalizacao)
        val s = vm.uiState.value
        assertEquals(0, s.totalAlteracoes)
        assertFalse(s.isLoading) // o mapa não é trocado por spinner
        assertFalse(s.isSaving)
        assertTrue(eventos.any { it is LocalizacaoTrabalhoEvent.Salvo })
        assertFalse(eventos.any { it is LocalizacaoTrabalhoEvent.Confirmado })
        job.cancel()
    }

    @Test
    fun `salvar e sair so confirma se gravou`() {
        val vm = viewModel()
        val (eventos, job) = coletar(vm)

        coEvery { configuracaoRepository.atualizar(any()) } throws IllegalStateException("falhou")
        vm.onAction(LocalizacaoTrabalhoAction.AlterarRaio(500))
        vm.onAction(LocalizacaoTrabalhoAction.SalvarESair)
        assertFalse(eventos.any { it is LocalizacaoTrabalhoEvent.Confirmado })
        assertTrue(eventos.any { it is LocalizacaoTrabalhoEvent.MostrarErro })
        assertEquals(1, vm.uiState.value.totalAlteracoes)

        coEvery { configuracaoRepository.atualizar(any()) } returns Unit
        vm.onAction(LocalizacaoTrabalhoAction.SalvarESair)
        assertTrue(eventos.any { it is LocalizacaoTrabalhoEvent.Confirmado })
        job.cancel()
    }
}
