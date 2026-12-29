package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Padrão de salvar (C-92) nas Opções de registro: contagem, valor anterior, descartar, salvar e mudanças externas. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
@OptIn(ExperimentalCoroutinesApi::class)
class OpcoesRegistroViewModelSalvarTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val configuracaoRepository = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
    private val empregoRepository = mockk<EmpregoRepository>(relaxed = true)

    /** O que o banco tem agora; o repositório observa e devolve este valor. */
    private val banco = MutableStateFlow<ConfiguracaoEmprego?>(null)

    private fun viewModel(inicial: ConfiguracaoEmprego = ConfiguracaoEmprego(empregoId = 5L, id = 9L)): OpcoesRegistroViewModel {
        banco.value = inicial
        coEvery { configuracaoRepository.buscarPorEmpregoId(5L) } answers { banco.value }
        coEvery { configuracaoRepository.observarPorEmpregoId(5L) } returns banco
        coEvery { configuracaoRepository.atualizar(any()) } answers { banco.value = firstArg() }
        return OpcoesRegistroViewModel(
            RuntimeEnvironment.getApplication(), resolvedorDeTeste(RuntimeEnvironment.getApplication()),
            SavedStateHandle(mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 5L)),
            configuracaoRepository,
            empregoRepository,
        )
    }

    private fun coletar(vm: OpcoesRegistroViewModel): Pair<MutableList<OpcoesRegistroEvent>, Job> {
        val eventos = mutableListOf<OpcoesRegistroEvent>()
        val job = CoroutineScope(UnconfinedTestDispatcher()).launch { vm.eventos.collect { eventos += it } }
        return eventos to job
    }

    @Test
    fun `recem carregado tem zero alteracoes`() {
        val s = viewModel().uiState.value

        assertFalse(s.isLoading)
        assertEquals(0, s.totalAlteracoes)
        assertNull(s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoOpcao.NSR_HABILITAR))
    }

    @Test
    fun `conta um campo por alteracao, por grupo, e mostra o valor anterior`() {
        val vm = viewModel(ConfiguracaoEmprego(empregoId = 5L, id = 9L, habilitarNsr = true, tipoNsr = TipoNsr.NUMERICO))

        vm.onAction(OpcoesRegistroAction.AlterarTipoNsr(TipoNsr.ALFANUMERICO))
        vm.onAction(OpcoesRegistroAction.AlterarFotoHabilitada(true))
        vm.onAction(OpcoesRegistroAction.AlterarExibirDuracaoTurno(false))

        val s = vm.uiState.value
        assertEquals(3, s.totalAlteracoes)
        assertEquals(1, s.alteracoesDa(SecaoOpcoes.NSR))
        assertEquals(1, s.alteracoesDa(SecaoOpcoes.FOTO))
        assertEquals("Numérico", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoOpcao.NSR_TIPO))
        assertEquals("desligado", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoOpcao.FOTO_HABILITAR))
        assertEquals("ligado", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoOpcao.EXIB_TURNO))

        vm.onAction(OpcoesRegistroAction.AlterarFotoHabilitada(false))
        assertEquals(2, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `subcampo escondido nao conta e desligar a mae zera o dependente`() {
        val vm = viewModel(ConfiguracaoEmprego(empregoId = 5L, id = 9L, habilitarNsr = true, nsrObrigatorio = true))

        vm.onAction(OpcoesRegistroAction.AlterarHabilitarNsr(false))

        val s = vm.uiState.value
        assertFalse(s.valores.nsrObrigatorio)
        assertEquals(1, s.totalAlteracoes) // só o interruptor-mãe; o "obrigatório" ficou escondido
    }

    @Test
    fun `tolerancia fica entre 0 e 120 minutos`() {
        val vm = viewModel(ConfiguracaoEmprego(empregoId = 5L, id = 9L, comentarioHabilitado = true, comentarioObrigatorioHoraExtra = true, limiteHoraExtraSemComentario = 15))

        vm.onAction(OpcoesRegistroAction.AlterarLimiteHoraExtraSemComentario(999))
        assertEquals(120, vm.uiState.value.valores.limiteHoraExtraSemComentario)
        assertEquals("15 min", vm.uiState.value.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoOpcao.COM_TOLERANCIA))

        vm.onAction(OpcoesRegistroAction.AlterarLimiteHoraExtraSemComentario(-5))
        assertEquals(0, vm.uiState.value.valores.limiteHoraExtraSemComentario)
    }

    @Test
    fun `descartar volta ao salvo e zera a contagem`() {
        val vm = viewModel()

        vm.onAction(OpcoesRegistroAction.AlterarHabilitarNsr(true))
        vm.onAction(OpcoesRegistroAction.AlterarFotoHabilitada(true))
        assertEquals(2, vm.uiState.value.totalAlteracoes)

        vm.descartar()

        assertEquals(0, vm.uiState.value.totalAlteracoes)
        assertEquals(vm.uiState.value.salvo, vm.uiState.value.valores)
    }

    @Test
    fun `salvar grava, fica na tela e rebaseia a contagem`() {
        val vm = viewModel()
        val gravado = slot<ConfiguracaoEmprego>()
        coEvery { configuracaoRepository.atualizar(capture(gravado)) } answers { banco.value = gravado.captured }
        val (eventos, job) = coletar(vm)

        vm.onAction(OpcoesRegistroAction.AlterarHabilitarNsr(true))
        vm.onAction(OpcoesRegistroAction.Salvar)

        assertTrue(gravado.captured.habilitarNsr)
        assertEquals(0, vm.uiState.value.totalAlteracoes)
        assertFalse(vm.uiState.value.isSaving)
        assertTrue(eventos.any { it is OpcoesRegistroEvent.SalvoComSucesso })
        assertFalse(eventos.any { it is OpcoesRegistroEvent.Voltar })
        job.cancel()
    }

    @Test
    fun `salvar nao desfaz o local de trabalho confirmado em outra tela`() {
        val vm = viewModel() // carregou sem local
        // O "Local de trabalho" grava latitude, longitude, raio e liga a localização, com esta tela na pilha.
        banco.value = banco.value!!.copy(latitude = -3.1, longitude = -60.0, raioGeofencing = 350, habilitarLocalizacao = true)
        val gravado = slot<ConfiguracaoEmprego>()
        coEvery { configuracaoRepository.atualizar(capture(gravado)) } answers { banco.value = gravado.captured }

        // O resumo e o interruptor já acompanham a mudança externa, sem contar como alteração.
        assertTrue(vm.uiState.value.localDefinido)
        assertEquals(350, vm.uiState.value.raioGeofencing)
        assertTrue(vm.uiState.value.valores.habilitarLocalizacao)
        assertEquals(0, vm.uiState.value.totalAlteracoes)

        vm.onAction(OpcoesRegistroAction.AlterarFotoHabilitada(true))
        vm.onAction(OpcoesRegistroAction.Salvar)

        assertEquals(-3.1, gravado.captured.latitude!!, 0.0)
        assertEquals(-60.0, gravado.captured.longitude!!, 0.0)
        assertEquals(350, gravado.captured.raioGeofencing)
        assertTrue(gravado.captured.habilitarLocalizacao)
        assertTrue(gravado.captured.fotoHabilitada)
    }

    @Test
    fun `mudanca externa nao apaga a edicao pendente do mesmo campo`() {
        val vm = viewModel()

        vm.onAction(OpcoesRegistroAction.AlterarHabilitarLocalizacao(false)) // sem efeito visível (já desligada)
        vm.onAction(OpcoesRegistroAction.AlterarLocalizacaoAutomatica(true))
        banco.value = banco.value!!.copy(habilitarLocalizacao = true)

        // O campo mexido (automática) continua pendente; o não mexido (habilitar) seguiu o banco.
        assertTrue(vm.uiState.value.valores.localizacaoAutomatica)
        assertTrue(vm.uiState.value.valores.habilitarLocalizacao)
    }

    @Test
    fun `salvar e sair so volta se gravou`() {
        val vm = viewModel()
        val (eventos, job) = coletar(vm)

        coEvery { configuracaoRepository.atualizar(any()) } throws IllegalStateException("falhou")
        vm.onAction(OpcoesRegistroAction.AlterarFotoHabilitada(true))
        vm.onAction(OpcoesRegistroAction.SalvarESair)
        assertFalse(eventos.any { it is OpcoesRegistroEvent.Voltar })
        assertTrue(eventos.any { it is OpcoesRegistroEvent.MostrarErro })
        assertEquals(1, vm.uiState.value.totalAlteracoes)
        assertFalse(vm.uiState.value.isSaving)

        coEvery { configuracaoRepository.atualizar(any()) } returns Unit
        vm.onAction(OpcoesRegistroAction.SalvarESair)
        assertTrue(eventos.any { it is OpcoesRegistroEvent.Voltar })
        coVerify(exactly = 2) { configuracaoRepository.atualizar(any()) }
        job.cancel()
    }

    @Test
    fun `sem configuracao no banco o salvar insere uma nova`() {
        coEvery { configuracaoRepository.buscarPorEmpregoId(5L) } returns null
        coEvery { configuracaoRepository.observarPorEmpregoId(5L) } returns MutableStateFlow(null)
        coEvery { configuracaoRepository.inserir(any()) } returns 1L
        val vm = OpcoesRegistroViewModel(
            RuntimeEnvironment.getApplication(), resolvedorDeTeste(RuntimeEnvironment.getApplication()),
            SavedStateHandle(mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 5L)),
            configuracaoRepository, empregoRepository,
        )

        vm.onAction(OpcoesRegistroAction.AlterarHabilitarNsr(true))
        vm.onAction(OpcoesRegistroAction.Salvar)

        coVerify { configuracaoRepository.inserir(match { it.empregoId == 5L && it.habilitarNsr }) }
    }

    @Test
    fun `falha ao carregar libera a tela e avisa`() {
        // O gate segura a leitura até o coletor existir (o fluxo de eventos não repete o que já saiu).
        val gate = CompletableDeferred<Unit>()
        coEvery { configuracaoRepository.buscarPorEmpregoId(5L) } coAnswers {
            gate.await()
            throw IllegalStateException("banco caiu")
        }
        coEvery { configuracaoRepository.observarPorEmpregoId(5L) } returns banco
        val vm = OpcoesRegistroViewModel(
            RuntimeEnvironment.getApplication(), resolvedorDeTeste(RuntimeEnvironment.getApplication()),
            SavedStateHandle(mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 5L)),
            configuracaoRepository,
            empregoRepository,
        )
        val (eventos, job) = coletar(vm)
        assertTrue(vm.uiState.value.isLoading)

        gate.complete(Unit)

        assertFalse(vm.uiState.value.isLoading)
        assertTrue(eventos.any { it is OpcoesRegistroEvent.MostrarErro })
        job.cancel()
    }

    @Test
    fun `erro no Flow da configuracao e tratado e avisa`() {
        val gate = CompletableDeferred<Unit>()
        coEvery { configuracaoRepository.buscarPorEmpregoId(5L) } returns ConfiguracaoEmprego(empregoId = 5L, id = 9L)
        coEvery { configuracaoRepository.observarPorEmpregoId(5L) } returns flow<ConfiguracaoEmprego?> {
            gate.await()
            throw IllegalStateException("flow falhou")
        }
        val vm = OpcoesRegistroViewModel(
            RuntimeEnvironment.getApplication(), resolvedorDeTeste(RuntimeEnvironment.getApplication()),
            SavedStateHandle(mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 5L)),
            configuracaoRepository,
            empregoRepository,
        )
        val (eventos, job) = coletar(vm)

        gate.complete(Unit)

        assertTrue(eventos.any { it is OpcoesRegistroEvent.MostrarErro })
        assertFalse(vm.uiState.value.isLoading)
        job.cancel()
    }
}
