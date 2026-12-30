package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.emprego.TextoEmprego
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.data.service.GeofenceManager
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.AtualizarEmpregoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.CriarEmpregoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoComConfiguracaoUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** Padrão de salvar (C-92) em "Dados da empresa": contagem, valor anterior, descartar e salvar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
@OptIn(ExperimentalCoroutinesApi::class)
class EditarEmpregoViewModelSalvarTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val obterEmprego = mockk<ObterEmpregoComConfiguracaoUseCase>(relaxed = true)
    private val criarEmprego = mockk<CriarEmpregoUseCase>(relaxed = true)
    private val atualizarEmprego = mockk<AtualizarEmpregoUseCase>(relaxed = true)
    private val versaoRepository = mockk<VersaoJornadaRepository>(relaxed = true)
    private val geofence = mockk<GeofenceManager>(relaxed = true)

    private val emprego = Emprego(
        id = 3L, nome = "Empresa ABC", apelido = "ABC", endereco = "Rua A, 1",
        dataInicioTrabalho = LocalDate.of(2023, 1, 9),
    )

    private fun viewModelExistente(): EditarEmpregoViewModel {
        coEvery { obterEmprego(3L) } returns
            ObterEmpregoComConfiguracaoUseCase.Resultado.Sucesso(emprego, ConfiguracaoEmprego(empregoId = 3L))
        coEvery { atualizarEmprego(any()) } returns AtualizarEmpregoUseCase.Resultado.Sucesso
        return EditarEmpregoViewModel(
            RuntimeEnvironment.getApplication(), resolvedorDeTeste(RuntimeEnvironment.getApplication()),
            SavedStateHandle(mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 3L)),
            obterEmprego, criarEmprego, atualizarEmprego, versaoRepository, geofence
        )
    }

    private fun coletarEventos(vm: EditarEmpregoViewModel): Pair<MutableList<EditarEmpregoEvent>, Job> {
        val eventos = mutableListOf<EditarEmpregoEvent>()
        val job = CoroutineScope(UnconfinedTestDispatcher()).launch { vm.eventos.collect { eventos += it } }
        return eventos to job
    }

    @Test
    fun `recem carregado tem zero alteracoes`() {
        val s = viewModelExistente().uiState.value

        assertEquals(0, s.totalAlteracoes)
        assertNull(s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoEmprego.NOME))
    }

    @Test
    fun `conta um campo por alteracao e mostra o valor anterior`() {
        val vm = viewModelExistente()

        vm.onAction(EditarEmpregoAction.AlterarNome("Empresa XYZ"))
        vm.onAction(EditarEmpregoAction.AlterarEndereco("Rua B, 2"))
        vm.onAction(EditarEmpregoAction.AlterarDataTerminoTrabalho(LocalDate.of(2026, 5, 1)))

        val s = vm.uiState.value
        assertEquals(3, s.totalAlteracoes)
        assertEquals("Empresa ABC", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoEmprego.NOME))
        assertEquals("Rua A, 1", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoEmprego.ENDERECO))
        assertEquals("em andamento", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoEmprego.DATA_TERMINO))

        vm.onAction(EditarEmpregoAction.AlterarNome("Empresa ABC"))
        assertEquals(2, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `descartar volta ao salvo, limpa o erro do nome e zera a contagem`() {
        val vm = viewModelExistente()

        vm.onAction(EditarEmpregoAction.AlterarNome(""))
        vm.onAction(EditarEmpregoAction.AlterarApelido("Outro"))
        assertTrue(vm.uiState.value.nomeErro != null)

        vm.descartar()

        val s = vm.uiState.value
        assertEquals(0, s.totalAlteracoes)
        assertEquals("Empresa ABC", s.nome)
        assertNull(s.nomeErro)
        assertTrue(s.podeSalvar)
    }

    @Test
    fun `salvar grava, fica na tela e a contagem zera`() {
        val vm = viewModelExistente()
        val capturado = slot<AtualizarEmpregoUseCase.Parametros>()
        coEvery { atualizarEmprego(capture(capturado)) } returns AtualizarEmpregoUseCase.Resultado.Sucesso
        val (eventos, job) = coletarEventos(vm)

        vm.onAction(EditarEmpregoAction.AlterarNome("Empresa XYZ"))
        coEvery { obterEmprego(3L) } returns ObterEmpregoComConfiguracaoUseCase.Resultado.Sucesso(
            emprego.copy(nome = "Empresa XYZ"), ConfiguracaoEmprego(empregoId = 3L)
        )
        vm.onAction(EditarEmpregoAction.Salvar)

        assertEquals("Empresa XYZ", capturado.captured.nome)
        assertFalse(eventos.any { it is EditarEmpregoEvent.Voltar })
        assertEquals(0, vm.uiState.value.totalAlteracoes)
        assertFalse(vm.uiState.value.isLoading)
        job.cancel()
    }

    @Test
    fun `nome vazio bloqueia o salvar e salvar e sair so volta se gravou`() {
        val vm = viewModelExistente()
        val (eventos, job) = coletarEventos(vm)

        vm.onAction(EditarEmpregoAction.AlterarNome(""))
        assertFalse(vm.uiState.value.podeSalvar)
        vm.onAction(EditarEmpregoAction.SalvarESair)
        coVerify(exactly = 0) { atualizarEmprego(any()) }
        assertFalse(eventos.any { it is EditarEmpregoEvent.Voltar })

        vm.onAction(EditarEmpregoAction.AlterarNome("Nova"))
        vm.onAction(EditarEmpregoAction.SalvarESair)
        assertTrue(eventos.any { it is EditarEmpregoEvent.Voltar })

        eventos.clear()
        coEvery { atualizarEmprego(any()) } returns AtualizarEmpregoUseCase.Resultado.Erro(TextoEmprego.ATUALIZAR_FALHOU.texto("falhou"))
        vm.onAction(EditarEmpregoAction.AlterarNome("Outra"))
        vm.onAction(EditarEmpregoAction.SalvarESair)
        assertFalse(eventos.any { it is EditarEmpregoEvent.Voltar })
        assertEquals("Outra", vm.uiState.value.nome)
        job.cancel()
    }

    @Test
    fun `criacao nao tem alteracoes`() {
        val vm = EditarEmpregoViewModel(
            RuntimeEnvironment.getApplication(), resolvedorDeTeste(RuntimeEnvironment.getApplication()),
            SavedStateHandle(), obterEmprego, criarEmprego, atualizarEmprego, versaoRepository, geofence
        )
        vm.onAction(EditarEmpregoAction.AlterarNome("Nova Empresa"))

        assertEquals(0, vm.uiState.value.totalAlteracoes)
    }
}
