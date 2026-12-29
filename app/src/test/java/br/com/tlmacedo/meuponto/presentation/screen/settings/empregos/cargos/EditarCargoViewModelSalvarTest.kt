package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.AjusteSalarial
import br.com.tlmacedo.meuponto.domain.model.HistoricoCargo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HistoricoCargoRepository
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** Padrão de salvar (C-92) em Editar cargo: contagem, valor anterior, ajustes, descartar e salvar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
@OptIn(ExperimentalCoroutinesApi::class)
class EditarCargoViewModelSalvarTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val empregoRepository = mockk<EmpregoRepository>()
    private val historicoRepository = mockk<HistoricoCargoRepository>(relaxed = true)

    private val inicio = LocalDate.of(2023, 1, 1)
    private val cargo = HistoricoCargo(id = 7L, empregoId = 1L, funcao = "Analista", salarioInicial = 5000.0, dataInicio = inicio)
    private val reajuste = AjusteSalarial(
        id = 3L, historicoCargoId = 7L, dataAjuste = LocalDate.of(2023, 7, 1), novoSalario = 5500.0,
        tipo = TipoAjusteSalarial.AUMENTO, percentual = 10.0,
    )

    private fun viewModel(cargoId: Long = 7L): EditarCargoViewModel {
        coEvery { empregoRepository.buscarPorId(1L) } returns null
        coEvery { historicoRepository.buscarPorId(7L) } returns cargo
        coEvery { historicoRepository.listarAjustes(7L) } returns flowOf(listOf(reajuste))
        coEvery { historicoRepository.salvar(any()) } returns 7L
        return EditarCargoViewModel(
            RuntimeEnvironment.getApplication(), resolvedorDeTeste(RuntimeEnvironment.getApplication()),
            SavedStateHandle(mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 1L, MeuPontoDestinations.ARG_CARGO_ID to cargoId)),
            empregoRepository,
            historicoRepository,
        )
    }

    private fun coletar(vm: EditarCargoViewModel): Pair<MutableList<EditarCargoEvent>, Job> {
        val eventos = mutableListOf<EditarCargoEvent>()
        val job = CoroutineScope(UnconfinedTestDispatcher()).launch { vm.eventos.collect { eventos += it } }
        return eventos to job
    }

    @Test
    fun `recem carregado tem zero alteracoes`() {
        val s = viewModel().uiState.value

        assertFalse(s.isLoading)
        assertEquals(0, s.totalAlteracoes)
        assertNull(s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoCargo.FUNCAO))
    }

    @Test
    fun `criacao nao tem o que comparar`() {
        val vm = viewModel(cargoId = -1L)

        vm.onAction(EditarCargoAction.AlterarFuncao("Gerente"))

        assertTrue(vm.uiState.value.isNovoCargo)
        assertEquals(0, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `conta um por campo e mostra o valor anterior`() {
        val vm = viewModel()

        vm.onAction(EditarCargoAction.AlterarFuncao("Gerente"))
        vm.onAction(EditarCargoAction.AlterarSalarioInicial(600000L))
        vm.onAction(EditarCargoAction.AlterarDataInicio(LocalDate.of(2023, 2, 1)))

        val s = vm.uiState.value
        assertEquals(3, s.totalAlteracoes)
        assertEquals("Analista", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoCargo.FUNCAO))
        assertTrue(s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoCargo.SALARIO)!!.contains("5.000,00"))
        assertEquals("01/01/2023", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoCargo.DATA_INICIO))

        vm.onAction(EditarCargoAction.AlterarFuncao("Analista"))
        assertEquals(2, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `cargo atual e termino contam uma alteracao so`() {
        val vm = viewModel()

        vm.onAction(EditarCargoAction.ToggleCargoAtual(false))
        vm.onAction(EditarCargoAction.AlterarDataFim(LocalDate.of(2024, 5, 30)))

        assertEquals(1, vm.uiState.value.totalAlteracoes)
        assertEquals("ligado", vm.uiState.value.anteriorCargoAtual(RuntimeEnvironment.getApplication().resources))

        vm.onAction(EditarCargoAction.ToggleCargoAtual(true))
        assertEquals(0, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `ajuste novo, alterado e removido contam cada um`() {
        val vm = viewModel()

        vm.onAction(EditarCargoAction.AdicionarAjuste(TipoAjusteSalarial.AJUSTE))
        assertEquals(1, vm.uiState.value.totalAlteracoes)
        assertEquals(R.string.config_novo, vm.uiState.value.situacaoDoAjuste(vm.uiState.value.ajustes[1]))

        vm.onAction(EditarCargoAction.AlterarValorAjuste(0, 560000L))
        assertEquals(2, vm.uiState.value.totalAlteracoes)
        assertEquals(R.string.config_alterado, vm.uiState.value.situacaoDoAjuste(vm.uiState.value.ajustes[0]))

        vm.onAction(EditarCargoAction.RemoverAjuste(1)) // tira o novo
        vm.onAction(EditarCargoAction.RemoverAjuste(0)) // tira o salvo
        assertEquals(1, vm.uiState.value.totalAlteracoes)
        assertEquals(1, vm.uiState.value.ajustesRemovidos)
    }

    @Test
    fun `descartar volta ao salvo e zera a contagem`() {
        val vm = viewModel()

        vm.onAction(EditarCargoAction.AlterarFuncao("Gerente"))
        vm.onAction(EditarCargoAction.RemoverAjuste(0))
        vm.onAction(EditarCargoAction.AdicionarAjuste(TipoAjusteSalarial.AUMENTO))
        assertEquals(3, vm.uiState.value.totalAlteracoes)

        vm.descartar()

        val s = vm.uiState.value
        assertEquals(0, s.totalAlteracoes)
        assertEquals("Analista", s.funcao)
        assertEquals(1, s.ajustes.size)
        assertEquals(3L, s.ajustes[0].id)
        assertTrue(s.formularioValido)
    }

    @Test
    fun `salvar grava, recarrega, fica na tela e rebaseia a contagem`() {
        val vm = viewModel()
        val (eventos, job) = coletar(vm)

        vm.onAction(EditarCargoAction.AlterarFuncao("Gerente"))
        vm.onAction(EditarCargoAction.Salvar)

        coVerify { historicoRepository.salvar(match { it.id == 7L && it.funcao == "Gerente" }) }
        assertEquals(0, vm.uiState.value.totalAlteracoes) // recarregou do banco (mock devolve o cargo antigo)
        assertFalse(vm.uiState.value.isSaving)
        assertTrue(eventos.any { it is EditarCargoEvent.Salvo })
        assertFalse(eventos.any { it is EditarCargoEvent.SalvoComSucesso })
        job.cancel()
    }

    @Test
    fun `salvar e sair so avisa a saida se gravou`() {
        val vm = viewModel()
        val (eventos, job) = coletar(vm)

        coEvery { historicoRepository.salvar(any()) } throws IllegalStateException("falhou")
        vm.onAction(EditarCargoAction.AlterarFuncao("Gerente"))
        vm.onAction(EditarCargoAction.SalvarESair)
        assertFalse(eventos.any { it is EditarCargoEvent.SalvoComSucesso })
        assertTrue(eventos.any { it is EditarCargoEvent.MostrarErro })
        assertEquals(1, vm.uiState.value.totalAlteracoes)
        assertFalse(vm.uiState.value.isSaving)

        coEvery { historicoRepository.salvar(any()) } returns 7L
        vm.onAction(EditarCargoAction.SalvarESair)
        assertTrue(eventos.any { it is EditarCargoEvent.SalvoComSucesso })
        job.cancel()
    }

    @Test
    fun `salvar com campo invalido nao grava`() {
        val vm = viewModel()

        vm.onAction(EditarCargoAction.AlterarFuncao(""))
        vm.onAction(EditarCargoAction.Salvar)

        assertFalse(vm.uiState.value.formularioValido)
        coVerify(exactly = 0) { historicoRepository.salvar(any()) }
    }

    @Test
    fun `salvar grava so o que mudou nos ajustes`() {
        // Removido: exclui pelo id.
        val vmRemovido = viewModel()
        vmRemovido.onAction(EditarCargoAction.RemoverAjuste(0))
        vmRemovido.onAction(EditarCargoAction.Salvar)
        coVerify { historicoRepository.excluirAjuste(match { it.id == 3L }) }
        coVerify(exactly = 0) { historicoRepository.salvarAjuste(any()) }
    }

    @Test
    fun `ajuste novo id zero e gravado e o inalterado nao`() {
        val vm = viewModel()
        vm.onAction(EditarCargoAction.AdicionarAjuste(TipoAjusteSalarial.AJUSTE))
        vm.onAction(EditarCargoAction.AlterarValorAjuste(1, 600000L))
        vm.onAction(EditarCargoAction.Salvar)

        coVerify(exactly = 1) { historicoRepository.salvarAjuste(match { it.id == 0L }) }
        coVerify(exactly = 0) { historicoRepository.salvarAjuste(match { it.id == 3L }) }
        coVerify(exactly = 0) { historicoRepository.excluirAjuste(any()) }
    }

    @Test
    fun `falha parcial em salvarAjuste mantem a contagem e libera o salvar`() {
        val vm = viewModel()
        val (eventos, job) = coletar(vm)
        coEvery { historicoRepository.salvarAjuste(any()) } throws IllegalStateException("falhou")

        vm.onAction(EditarCargoAction.AlterarValorAjuste(0, 560000L))
        val antes = vm.uiState.value.totalAlteracoes
        vm.onAction(EditarCargoAction.Salvar)

        assertEquals(antes, vm.uiState.value.totalAlteracoes)
        assertFalse(vm.uiState.value.isSaving)
        assertTrue(eventos.any { it is EditarCargoEvent.MostrarErro })
        job.cancel()
    }

    @Test
    fun `dois salvar seguidos nao duplicam o ajuste novo`() {
        val vm = viewModel()
        // O banco simulado devolve o ajuste novo já com id depois de gravado.
        val noBanco = mutableListOf(reajuste)
        coEvery { historicoRepository.listarAjustes(7L) } answers { flowOf(noBanco.toList()) }
        coEvery { historicoRepository.salvarAjuste(any()) } answers {
            val a = firstArg<AjusteSalarial>()
            if (a.id == 0L) noBanco += a.copy(id = 10L)
            a.id
        }

        vm.onAction(EditarCargoAction.AdicionarAjuste(TipoAjusteSalarial.AJUSTE))
        vm.onAction(EditarCargoAction.AlterarValorAjuste(1, 600000L))
        vm.onAction(EditarCargoAction.Salvar)
        vm.onAction(EditarCargoAction.Salvar)

        coVerify(exactly = 1) { historicoRepository.salvarAjuste(match { it.id == 0L }) }
        assertEquals(2, noBanco.size)
    }

    @Test
    fun `releitura que falha avisa e bloqueia novo salvar`() {
        val vm = viewModel()
        val (eventos, job) = coletar(vm)
        var leituras = 0
        coEvery { historicoRepository.listarAjustes(7L) } answers {
            leituras++
            // A carga inicial já passou; 1ª: dentro do salvar; 2ª: releitura pós-salvar.
            if (leituras >= 2) throw IllegalStateException("sem banco") else flowOf(listOf(reajuste))
        }

        vm.onAction(EditarCargoAction.AdicionarAjuste(TipoAjusteSalarial.AJUSTE))
        vm.onAction(EditarCargoAction.AlterarValorAjuste(1, 600000L))
        vm.onAction(EditarCargoAction.Salvar)

        assertFalse(vm.uiState.value.isSaving)
        assertTrue(eventos.any { it is EditarCargoEvent.MostrarErro && it.mensagem.contains("Reabra a tela") })
        assertFalse(eventos.any { it is EditarCargoEvent.Salvo })

        vm.onAction(EditarCargoAction.Salvar)
        coVerify(exactly = 1) { historicoRepository.salvarAjuste(match { it.id == 0L }) }
        job.cancel()
    }
}
