package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.DefinirSaldoInicialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.GerenciarCicloBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RecalcularToleranciasPontosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.AtualizarVersaoJornadaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.VersaoJornadaUseCases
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

/**
 * Padrão de salvar (C-92) na edição de versão: contagem de alterações (total e por seção), valor anterior,
 * descartar e o salvar único da tela (todas as seções numa chamada).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
@OptIn(ExperimentalCoroutinesApi::class)
class EditarVersaoViewModelSalvarTudoTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val empregoRepository = mockk<EmpregoRepository>(relaxed = true)
    private val versaoRepository = mockk<VersaoJornadaRepository>(relaxed = true)
    private val horarioRepository = mockk<HorarioDiaSemanaRepository>(relaxed = true)
    private val useCases = mockk<VersaoJornadaUseCases>(relaxed = true)
    private val ajusteRepository = mockk<AjusteSaldoRepository>(relaxed = true)
    private val definirSaldoInicial = mockk<DefinirSaldoInicialUseCase>(relaxed = true)
    private val gerenciarCiclo = mockk<GerenciarCicloBancoHorasUseCase>(relaxed = true)
    private val recalcularTolerancias = mockk<RecalcularToleranciasPontosUseCase>(relaxed = true)

    private fun versao(banco: Boolean = false) = VersaoJornada(
        id = 7L,
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 1, 1),
        descricao = "Jornada 2026",
        bancoHorasHabilitado = banco,
        periodoBancoMeses = if (banco) 6 else 0,
        dataInicioCicloBancoAtual = if (banco) LocalDate.of(2026, 1, 1) else null,
    )

    private fun criarViewModel(versaoId: Long = 7L) = EditarVersaoViewModel(
        context = RuntimeEnvironment.getApplication(),
        textos = resolvedorDeTeste(RuntimeEnvironment.getApplication()),
        savedStateHandle = SavedStateHandle(
            mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 1L, MeuPontoDestinations.ARG_VERSAO_ID to versaoId)
        ),
        empregoRepository = empregoRepository,
        versaoJornadaRepository = versaoRepository,
        horarioDiaSemanaRepository = horarioRepository,
        versaoJornadaUseCases = useCases,
        ajusteSaldoRepository = ajusteRepository,
        definirSaldoInicialUseCase = definirSaldoInicial,
        gerenciarCicloBancoHorasUseCase = gerenciarCiclo,
        recalcularToleranciasPontosUseCase = recalcularTolerancias
    )

    private fun viewModelExistente(base: VersaoJornada = versao()): EditarVersaoViewModel {
        coEvery { versaoRepository.buscarPorId(base.id) } returns base
        coEvery { useCases.atualizar(any()) } returns Result.success(base)
        return criarViewModel(base.id)
    }

    /** Coleta os eventos da tela numa lista (a coleta é imediata: dispatcher sem fila). */
    private fun coletarEventos(vm: EditarVersaoViewModel): Pair<MutableList<EditarVersaoEvent>, Job> {
        val eventos = mutableListOf<EditarVersaoEvent>()
        val job = CoroutineScope(UnconfinedTestDispatcher()).launch { vm.eventos.collect { eventos += it } }
        return eventos to job
    }

    @Test
    fun `versao recem carregada tem zero alteracoes`() {
        val s = viewModelExistente().uiState.value

        assertEquals(0, s.totalAlteracoes)
        assertFalse(s.temAlteracoes)
        assertNull(s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoVersao.DESCRICAO))
    }

    @Test
    fun `contagem total e por secao conta um campo por alteracao`() {
        val vm = viewModelExistente()

        vm.onAction(EditarVersaoAction.AlterarDescricao("Nova"))
        vm.onAction(EditarVersaoAction.AlterarCargaHorariaDiaria(420))
        vm.onAction(EditarVersaoAction.AlterarIntervaloAlmoco(30))
        vm.onAction(EditarVersaoAction.AlterarExigeJustificativaInconsistencia(true))

        val s = vm.uiState.value
        assertEquals(4, s.totalAlteracoes)
        assertEquals(1, s.alteracoesDaSecao(SecaoVersao.VIGENCIA_IDENTIFICACAO))
        assertEquals(2, s.alteracoesDaSecao(SecaoVersao.JORNADA_CARGA))
        assertEquals(1, s.alteracoesDaSecao(SecaoVersao.VALIDACAO))
        assertEquals(0, s.alteracoesDaSecao(SecaoVersao.BANCO_HORAS))
    }

    @Test
    fun `ciclo do banco e saldo inicial contam por campo e nao por propriedade`() {
        val vm = viewModelExistente(versao(banco = true))

        // 6 meses -> 1 ano: troca duas propriedades (meses e anos), mas é UM campo
        vm.onAction(EditarVersaoAction.AlterarProgressoCicloBanco(20f))
        // horas e minutos do saldo inicial: UM campo; crédito/débito: outro
        vm.onAction(EditarVersaoAction.AlterarSaldoInicialHoras(2))
        vm.onAction(EditarVersaoAction.AlterarSaldoInicialMinutos(30))
        vm.onAction(EditarVersaoAction.AlterarSaldoInicialIsCredito(false))

        val s = vm.uiState.value
        assertEquals(3, s.totalAlteracoes)
        assertEquals("6 Meses", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoVersao.CICLO_BANCO))
        assertEquals("Crédito", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoVersao.SALDO_INICIAL_TIPO))
        assertEquals("0min", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoVersao.SALDO_INICIAL_DURACAO))
    }

    @Test
    fun `valor anterior sai formatado como o campo e volta a nulo ao desfazer a mao`() {
        val vm = viewModelExistente()

        vm.onAction(EditarVersaoAction.AlterarDescricao("Outra"))
        vm.onAction(EditarVersaoAction.AlterarJornadaMaxima(480))
        vm.onAction(EditarVersaoAction.AlterarDataInicio(LocalDate.of(2026, 2, 3)))

        val s = vm.uiState.value
        assertEquals("Jornada 2026", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoVersao.DESCRICAO))
        assertEquals("10h", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoVersao.JORNADA_MAXIMA))
        assertEquals("01/01/2026", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoVersao.DATA_INICIO, java.util.Locale.forLanguageTag("pt-BR")))
        assertEquals("01-01-2026", s.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoVersao.DATA_INICIO, java.util.Locale.US))

        vm.onAction(EditarVersaoAction.AlterarDescricao("Jornada 2026"))
        assertNull(vm.uiState.value.valorAnterior(RuntimeEnvironment.getApplication().resources, CampoVersao.DESCRICAO))
    }

    @Test
    fun `dia do RH digitado invalido conta como alteracao, mostra erro e bloqueia o salvar`() {
        val vm = viewModelExistente()

        vm.onAction(EditarVersaoAction.AlterarDiaInicioFechamentoTexto("40"))

        val s = vm.uiState.value
        assertEquals(1, s.alteracoesDaSecao(SecaoVersao.FECHAMENTO_SALDO))
        assertEquals("Use um dia de 1 a 28", RuntimeEnvironment.getApplication().getString(s.erroDiaInicioFechamento!!))
        assertFalse(s.podeSalvar)
        assertEquals(1, s.diaInicioFechamentoRH) // o valor salvo não muda enquanto o texto é inválido

        vm.onAction(EditarVersaoAction.Salvar)
        coVerify(exactly = 0) { useCases.atualizar(any()) }

        vm.onAction(EditarVersaoAction.AlterarDiaInicioFechamentoTexto("15"))
        assertEquals(15, vm.uiState.value.diaInicioFechamentoRH)
        assertTrue(vm.uiState.value.podeSalvar)
    }

    @Test
    fun `data fim antes do inicio bloqueia o salvar com erro no campo`() {
        val vm = viewModelExistente()

        vm.onAction(EditarVersaoAction.AlterarDataFim(LocalDate.of(2025, 12, 31)))

        assertTrue(vm.uiState.value.erroDataFim != null)
        assertFalse(vm.uiState.value.podeSalvar)
    }

    @Test
    fun `descartar volta tudo ao salvo e zera a contagem, inclusive o texto do dia do RH`() {
        val vm = viewModelExistente(versao(banco = true))

        vm.onAction(EditarVersaoAction.AlterarDescricao("X"))
        vm.onAction(EditarVersaoAction.AlterarDiaInicioFechamentoTexto(""))
        vm.onAction(EditarVersaoAction.AlterarBancoHorasHabilitado(false))
        vm.onAction(EditarVersaoAction.AlterarDivisorHoraMensal("999"))
        assertTrue(vm.uiState.value.totalAlteracoes >= 4)

        vm.descartar()

        val s = vm.uiState.value
        assertEquals(0, s.totalAlteracoes)
        assertEquals("Jornada 2026", s.descricao)
        assertEquals("1", s.diaInicioFechamentoTexto)
        assertTrue(s.bancoHorasHabilitado)
        assertEquals("200", s.divisorHoraMensalTexto)
        assertTrue(s.podeSalvar)
    }

    @Test
    fun `salvarTudo grava todas as secoes numa unica chamada e a barra some (contagem zera)`() {
        val vm = viewModelExistente()
        val capturado = slot<AtualizarVersaoJornadaUseCase.Params>()
        coEvery { useCases.atualizar(capture(capturado)) } returns Result.success(versao())

        // uma alteração em cada uma de quatro seções
        vm.onAction(EditarVersaoAction.AlterarDescricao("Nova"))
        vm.onAction(EditarVersaoAction.AlterarCargaHorariaDiaria(420))
        vm.onAction(EditarVersaoAction.AlterarOcultarSaldoTotal(true))
        vm.onAction(EditarVersaoAction.AlterarExigeJustificativaInconsistencia(true))
        assertEquals(4, vm.uiState.value.totalAlteracoes)

        // o banco devolve o que foi gravado
        coEvery { versaoRepository.buscarPorId(7L) } returns versao().copy(
            descricao = "Nova", cargaHorariaDiariaMinutos = 420, ocultarSaldoTotal = true,
            exigeJustificativaInconsistencia = true
        )
        vm.salvarTudo()

        coVerify(exactly = 1) { useCases.atualizar(any()) }
        assertEquals("Nova", capturado.captured.descricao)
        assertEquals(420, capturado.captured.cargaHorariaDiariaMinutos)
        assertTrue(capturado.captured.ocultarSaldoTotal)
        assertTrue(capturado.captured.exigeJustificativaInconsistencia)
        val s = vm.uiState.value
        assertEquals(0, s.totalAlteracoes)
        assertFalse(s.isLoading)
        assertFalse(s.isSaving)
    }

    @Test
    fun `salvar so a descricao com banco desligado nao mexe no saldo inicial existente`() {
        coEvery { ajusteRepository.buscarPorEmprego(1L) } returns listOf(
            AjusteSaldo(empregoId = 1L, data = LocalDate.of(2026, 1, 1), minutos = 120, tipo = TipoAjusteSaldo.SALDO_INICIAL, justificativa = "")
        )
        val vm = viewModelExistente(versao(banco = false))

        vm.onAction(EditarVersaoAction.AlterarDescricao("Só o nome"))
        vm.salvarTudo()

        coVerify(exactly = 1) { useCases.atualizar(any()) }
        coVerify(exactly = 0) { definirSaldoInicial(any(), any(), any(), any()) }
        coVerify(exactly = 0) { gerenciarCiclo(any()) }
    }

    @Test
    fun `desligar o banco com saldo antes preenchido termina com contagem zero`() {
        var saldoGravado: List<AjusteSaldo> = listOf(
            AjusteSaldo(empregoId = 1L, data = LocalDate.of(2026, 1, 1), minutos = 120, tipo = TipoAjusteSaldo.SALDO_INICIAL, justificativa = "")
        )
        coEvery { ajusteRepository.buscarPorEmprego(1L) } answers { saldoGravado }
        coEvery { definirSaldoInicial(any(), any(), any(), any()) } answers {
            // desligado: o saldo inicial é removido
            saldoGravado = emptyList()
            DefinirSaldoInicialUseCase.Resultado.Removido
        }
        val ligada = versao(banco = true)
        val desligada = versao(banco = false)
        coEvery { versaoRepository.buscarPorId(7L) } returnsMany listOf(ligada, desligada)
        coEvery { useCases.atualizar(any()) } returns Result.success(desligada)
        val vm = criarViewModel(7L)
        assertEquals(2 * 60, vm.uiState.value.saldoInicialHoras * 60 + vm.uiState.value.saldoInicialMinutos)

        vm.onAction(EditarVersaoAction.AlterarBancoHorasHabilitado(false))
        vm.salvarTudo()

        coVerify { definirSaldoInicial(1L, 0, any(), any()) }
        val s = vm.uiState.value
        assertEquals(0, s.saldoInicialHoras)
        assertEquals(0, s.originalSaldoInicialHoras)
        assertEquals(0, s.totalAlteracoes)
    }

    @Test
    fun `salvar e sair so volta se gravou`() {
        val vm = viewModelExistente()
        val (eventos, job) = coletarEventos(vm)

        vm.onAction(EditarVersaoAction.AlterarDescricao("A"))
        vm.onAction(EditarVersaoAction.SalvarESair)
        assertTrue(eventos.any { it is EditarVersaoEvent.Voltar })

        // com falha: não volta e as edições ficam
        eventos.clear()
        coEvery { useCases.atualizar(any()) } returns Result.failure(IllegalStateException("falhou"))
        vm.onAction(EditarVersaoAction.AlterarDescricao("B"))
        vm.onAction(EditarVersaoAction.SalvarESair)
        assertFalse(eventos.any { it is EditarVersaoEvent.Voltar })
        assertTrue(eventos.any { it is EditarVersaoEvent.MostrarMensagem && it.mensagem == "falhou" })
        assertEquals("B", vm.uiState.value.descricao)
        assertTrue(vm.uiState.value.totalAlteracoes > 0)
        job.cancel()
    }

    @Test
    fun `criacao nunca tem alteracoes e salvar navega`() {
        coEvery { versaoRepository.buscarVigente(1L) } returns null
        coEvery { useCases.criar(any()) } returns Result.success(versao())
        val vm = criarViewModel(versaoId = -1L)
        val (eventos, job) = coletarEventos(vm)

        vm.onAction(EditarVersaoAction.AlterarDescricao("Nova versão"))
        assertEquals(0, vm.uiState.value.totalAlteracoes)

        vm.onAction(EditarVersaoAction.Salvar)

        assertTrue(eventos.any { it is EditarVersaoEvent.SalvoComSucesso })
        job.cancel()
    }
}
