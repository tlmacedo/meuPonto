package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import io.mockk.every
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.ResultadoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.SaldoCiclo
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.AtualizarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.CriarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoAtualizarAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoCriarAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.CalcularMetadataFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.feriado.VerificarDiaEspecialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.DescansoOuFeriadoProvider
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ObterCiclosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegistrarFeriasNoCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ResultadoRegistroFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ResultadoVinculo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.VincularFeriasAoCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.VisaoFerias
import br.com.tlmacedo.meuponto.domain.usecase.foto.SalvarImagemAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import br.com.tlmacedo.meuponto.util.foto.PhotoCaptureManager
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import java.time.LocalTime
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiEvent
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.ModoPeriodo

/** Padrão de salvar (C-92) em Editar ausência: contagem sem alteração fantasma, descartar, salvar na tela e sair. */
@OptIn(ExperimentalCoroutinesApi::class)
class AusenciaFormViewModelSalvarTest {

    private val context = mockk<Context> { every { resources } returns recursosDeArquivo() }


    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val empregoId = 7L
    private val admissao = LocalDate.of(2021, 11, 10)

    private val ausenciaRepository = mockk<AusenciaRepository>(relaxed = true)
    private val criarAusencia = mockk<CriarAusenciaUseCase>()
    private val atualizarAusencia = mockk<AtualizarAusenciaUseCase>()
    private val obterEmpregoAtivo = mockk<ObterEmpregoAtivoUseCase>()
    private val calcularMetadata = mockk<CalcularMetadataFeriasUseCase>()
    private val obterCiclos = mockk<ObterCiclosFeriasUseCase>()
    private val descanso = mockk<DescansoOuFeriadoProvider>()

    /** O que o banco tem agora; o repositório devolve este valor. */
    private var banco: Ausencia? = null

    private val ciclo4 = CicloFerias(
        id = 4, empregoId = empregoId, numero = 4, inicioAquisitivo = LocalDate.of(2024, 11, 10),
        fimAquisitivo = LocalDate.of(2025, 11, 9), fimConcessivo = LocalDate.of(2026, 11, 9)
    )

    /** Declaração com duração e hora nulas: o formulário aplica 60 min e 08:00 ao abrir (não pode contar). */
    private val declaracao = Ausencia(
        id = 31, empregoId = empregoId, tipo = TipoAusencia.Declaracao, dataInicio = LocalDate.of(2026, 12, 1),
        dataFim = LocalDate.of(2026, 12, 1), observacao = "Consulta", horaInicio = null,
        duracaoDeclaracaoMinutos = null, duracaoAbonoMinutos = null
    )

    private val ferias = Ausencia(
        id = 41, empregoId = empregoId, tipo = TipoAusencia.Ferias, dataInicio = LocalDate.of(2026, 1, 12),
        dataFim = LocalDate.of(2026, 1, 21), periodoAquisitivoId = 4, descricao = "Férias",
        dataInicioPeriodoAquisitivo = ciclo4.inicioAquisitivo, dataFimPeriodoAquisitivo = ciclo4.fimAquisitivo
    )

    init {
        coEvery { obterEmpregoAtivo() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(
            Emprego(id = empregoId, nome = "Empresa", dataInicioTrabalho = admissao)
        )
        coEvery { calcularMetadata(any(), any()) } returns null
        coEvery { obterCiclos(empregoId, any()) } returns VisaoFerias(
            empregoId, admissao, ConfiguracaoFerias(empregoId),
            listOf(CicloComSaldo(ciclo4, SaldoCiclo(30, 0, 10, 0, 0), EstadoCiclo.DISPONIVEL, listOf(ferias))), emptyList()
        )
        coEvery { descanso.para(empregoId, any()) } returns { false }
        coEvery { ausenciaRepository.buscarPorId(any()) } answers { banco }
        coEvery { atualizarAusencia(any()) } answers {
            val salva = firstArg<Ausencia>()
            banco = salva
            ResultadoAtualizarAusencia.Sucesso(salva)
        }
    }

    private fun viewModel(original: Ausencia): AusenciaFormViewModel {
        banco = original
        return AusenciaFormViewModel(
            savedStateHandle = SavedStateHandle(mapOf("ausenciaId" to original.id)),
            context = context,
            ausenciaRepository = ausenciaRepository,
            criarAusenciaUseCase = criarAusencia,
            atualizarAusenciaUseCase = atualizarAusencia,
            obterEmpregoAtivoUseCase = obterEmpregoAtivo,
            calcularMetadataFeriasUseCase = calcularMetadata,
            photoCaptureManager = mockk<PhotoCaptureManager>(relaxed = true),
            verificarDiaEspecialUseCase = mockk<VerificarDiaEspecialUseCase>(relaxed = true),
            salvarImagemAusenciaUseCase = mockk<SalvarImagemAusenciaUseCase>(relaxed = true),
            obterResumoDiaCompletoUseCase = mockk<ObterResumoDiaCompletoUseCase>(relaxed = true),
            agendarLembretesUseCase = mockk<AgendarLembretesUseCase>(relaxed = true),
            obterCiclosFeriasUseCase = obterCiclos,
            registrarFeriasNoCicloUseCase = mockk<RegistrarFeriasNoCicloUseCase>(),
            vincularFeriasAoCicloUseCase = mockk<VincularFeriasAoCicloUseCase>(),
            descansoOuFeriadoProvider = descanso,
            textos = resolvedorDeTeste()
        )
    }

    private fun coletar(vm: AusenciaFormViewModel): Pair<MutableList<AusenciaFormUiEvent>, Job> {
        val eventos = mutableListOf<AusenciaFormUiEvent>()
        val job = CoroutineScope(UnconfinedTestDispatcher()).launch { vm.uiEvent.collect { eventos += it } }
        return eventos to job
    }

    @Test
    fun `declaracao recem aberta tem zero alteracoes apesar dos padroes aplicados`() {
        val s = viewModel(declaracao).uiState.value

        assertTrue(s.isEdicao)
        assertEquals(60, s.duracaoDeclaracaoTotalMinutos) // padrão aplicado ao abrir
        assertEquals(0, s.totalAlteracoes)
    }

    @Test
    fun `ferias com ciclo recem abertas tem zero alteracoes`() {
        val s = viewModel(ferias).uiState.value

        assertEquals(4L, s.cicloSelecionado?.ciclo?.id)
        assertEquals(0, s.totalAlteracoes)
    }

    @Test
    fun `criacao nao conta alteracoes`() {
        val vm = viewModel(declaracao.copy(id = 0))

        assertFalse(vm.uiState.value.isEdicao)
        vm.onAction(AusenciaFormAction.AtualizarObservacao("outra"))
        assertEquals(0, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `escolher o tipo preenche a descricao padrao gravada, em portugues fixo`() {
        // Vai para a coluna ausencias.descricao: o valor é o de sempre (literal), não o rótulo de tela.
        val vm = viewModel(declaracao.copy(id = 0))

        vm.onAction(AusenciaFormAction.SelecionarTipo(TipoAusencia.Atestado))
        assertEquals("Atestado", vm.uiState.value.descricao)

        // Descrição já preenchida não é trocada ao mudar o tipo.
        vm.onAction(AusenciaFormAction.SelecionarTipo(TipoAusencia.Falta.Injustificada))
        assertEquals("Atestado", vm.uiState.value.descricao)
    }

    @Test
    fun `conta um por campo visivel e mostra o valor anterior`() {
        val vm = viewModel(declaracao)

        vm.onAction(AusenciaFormAction.AtualizarObservacao("Dentista"))
        vm.onAction(AusenciaFormAction.SelecionarHoraInicio(LocalTime.of(9, 30)))
        vm.onAction(AusenciaFormAction.AtualizarDuracaoDeclaracao(2, 0))
        vm.onAction(AusenciaFormAction.SelecionarDataInicio(LocalDate.of(2026, 12, 3)))

        val s = vm.uiState.value
        assertEquals(4, s.totalAlteracoes)
        assertEquals("Consulta", s.valorAnterior(context.resources, CampoAusencia.OBSERVACAO))
        assertEquals("08:00", s.valorAnterior(context.resources, CampoAusencia.HORA_INICIO, java.util.Locale.forLanguageTag("pt-BR")))
        assertEquals("1h", s.valorAnterior(context.resources, CampoAusencia.DURACAO))
        assertEquals("01/12/2026", s.valorAnterior(context.resources, CampoAusencia.DATA_INICIO, java.util.Locale.forLanguageTag("pt-BR")))

        vm.onAction(AusenciaFormAction.AtualizarObservacao("Consulta"))
        assertEquals(3, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `periodo em um campo so conta uma alteracao e mostra o periodo anterior`() {
        val vm = viewModel(ferias)

        vm.onAction(AusenciaFormAction.SelecionarPeriodo(LocalDate.of(2026, 2, 2), LocalDate.of(2026, 2, 11)))

        val s = vm.uiState.value
        assertEquals(LocalDate.of(2026, 2, 2), s.dataInicio)
        assertEquals(LocalDate.of(2026, 2, 11), s.dataFim)
        assertEquals(1, s.totalAlteracoes)
        assertEquals(
            "12/01/2026 – 21/01/2026",
            s.valorAnterior(context.resources, CampoAusencia.PERIODO, java.util.Locale.forLanguageTag("pt-BR"))
        )
        // O início e o fim não contam à parte: o campo desenhado é um só.
        assertNull(s.valorAnterior(context.resources, CampoAusencia.DATA_INICIO))
    }

    @Test
    fun `mudar so o fim do periodo tambem e uma alteracao e voltar ao gravado zera`() {
        val vm = viewModel(ferias)

        vm.onAction(AusenciaFormAction.SelecionarPeriodo(ferias.dataInicio, LocalDate.of(2026, 1, 30)))
        assertEquals(1, vm.uiState.value.totalAlteracoes)

        vm.onAction(AusenciaFormAction.SelecionarPeriodo(ferias.dataInicio, ferias.dataFim))
        assertEquals(0, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `periodo com fim antes do inicio fecha no inicio`() {
        val vm = viewModel(ferias)

        vm.onAction(AusenciaFormAction.SelecionarPeriodo(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 1)))

        assertEquals(LocalDate.of(2026, 3, 10), vm.uiState.value.dataInicio)
        assertEquals(LocalDate.of(2026, 3, 10), vm.uiState.value.dataFim)
    }

    @Test
    fun `modo quantidade de dias conta inicio e quantidade em campos separados`() {
        val vm = viewModel(ferias)

        vm.onAction(AusenciaFormAction.SelecionarModoPeriodo(ModoPeriodo.QUANTIDADE_DIAS))
        // Só trocar de modo não altera nada gravado.
        assertEquals(0, vm.uiState.value.totalAlteracoes)

        vm.onAction(AusenciaFormAction.AtualizarQuantidadeDias(5))
        vm.onAction(AusenciaFormAction.SelecionarDataInicio(LocalDate.of(2026, 1, 14)))

        val s = vm.uiState.value
        assertEquals(2, s.totalAlteracoes)
        assertEquals("10 dias", s.valorAnterior(context.resources, CampoAusencia.QUANTIDADE_DIAS))
        assertEquals("12/01/2026", s.valorAnterior(context.resources, CampoAusencia.DATA_INICIO, java.util.Locale.forLanguageTag("pt-BR")))
        assertNull(s.valorAnterior(context.resources, CampoAusencia.PERIODO))
    }

    @Test
    fun `descartar relê o gravado e zera a contagem`() {
        val vm = viewModel(declaracao)

        vm.onAction(AusenciaFormAction.AtualizarObservacao("Dentista"))
        vm.onAction(AusenciaFormAction.AtualizarDuracaoDeclaracao(3, 0))
        assertEquals(2, vm.uiState.value.totalAlteracoes)

        vm.onAction(AusenciaFormAction.Descartar)

        val s = vm.uiState.value
        assertEquals(0, s.totalAlteracoes)
        assertEquals("Consulta", s.observacao)
        assertEquals(60, s.duracaoDeclaracaoTotalMinutos)
        assertFalse(s.isLoading)
    }

    @Test
    fun `salvar fica na tela, relê o gravado e zera a contagem`() {
        val vm = viewModel(declaracao)
        val (eventos, job) = coletar(vm)

        vm.onAction(AusenciaFormAction.AtualizarObservacao("Dentista"))
        vm.onAction(AusenciaFormAction.Salvar)

        coVerify(exactly = 1) { atualizarAusencia(match { it.observacao == "Dentista" }) }
        val s = vm.uiState.value
        assertEquals(0, s.totalAlteracoes)
        assertEquals("Dentista", s.salvo?.observacao)
        assertFalse(s.isSalvando)
        assertFalse(eventos.any { it is AusenciaFormUiEvent.SalvoComSucesso })
        assertTrue(eventos.any { it is AusenciaFormUiEvent.MostrarMensagem })
        job.cancel()
    }

    @Test
    fun `salvar e sair avisa a saida`() {
        val vm = viewModel(declaracao)
        val (eventos, job) = coletar(vm)

        vm.onAction(AusenciaFormAction.AtualizarObservacao("Dentista"))
        vm.onAction(AusenciaFormAction.SalvarESair)

        assertTrue(eventos.any { it is AusenciaFormUiEvent.SalvoComSucesso })
        job.cancel()
    }

    @Test
    fun `erro do dominio mantem as alteracoes e nao sai`() {
        val vm = viewModel(declaracao)
        val (eventos, job) = coletar(vm)
        coEvery { atualizarAusencia(any()) } returns ResultadoAtualizarAusencia.Erro(TextoAusencia.SOBREPOSICAO.texto())

        vm.onAction(AusenciaFormAction.AtualizarObservacao("Dentista"))
        vm.onAction(AusenciaFormAction.SalvarESair)

        assertEquals(1, vm.uiState.value.totalAlteracoes)
        assertEquals("Já existe uma ausência registrada neste período", vm.uiState.value.erro)
        assertFalse(vm.uiState.value.isSalvando)
        assertFalse(eventos.any { it is AusenciaFormUiEvent.SalvoComSucesso })
        job.cancel()
    }

    @Test
    fun `salvar sem motivo mostra a mensagem e nao grava`() {
        val vm = viewModel(declaracao)
        val (eventos, job) = coletar(vm)

        vm.onAction(AusenciaFormAction.AtualizarObservacao(""))
        vm.onAction(AusenciaFormAction.Salvar)

        coVerify(exactly = 0) { atualizarAusencia(any()) }
        assertTrue(eventos.any { it is AusenciaFormUiEvent.MostrarErro })
        job.cancel()
    }

    @Test
    fun `excecao no atualizar libera o salvar, mantem alteracoes e avisa`() {
        val vm = viewModel(declaracao)
        val (eventos, job) = coletar(vm)
        coEvery { atualizarAusencia(any()) } throws IllegalStateException("banco caiu")

        vm.onAction(AusenciaFormAction.AtualizarObservacao("Dentista"))
        vm.onAction(AusenciaFormAction.Salvar)

        assertFalse(vm.uiState.value.isSalvando)
        assertEquals(1, vm.uiState.value.totalAlteracoes)
        assertTrue(eventos.any { it is AusenciaFormUiEvent.MostrarErro })
        job.cancel()
    }

    @Test
    fun `descartar em ferias com ciclo zera a contagem e mantem o ciclo`() {
        val vm = viewModel(ferias)

        vm.onAction(AusenciaFormAction.SelecionarDataInicio(LocalDate.of(2026, 1, 14)))
        assertTrue(vm.uiState.value.totalAlteracoes > 0)

        vm.onAction(AusenciaFormAction.Descartar)

        assertEquals(0, vm.uiState.value.totalAlteracoes)
        assertEquals(4L, vm.uiState.value.cicloSelecionado?.ciclo?.id)
        assertEquals(ferias.dataInicio, vm.uiState.value.dataInicio)
    }

    @Test
    fun `descartar em folga volta ao tipo de folga gravado`() {
        val folga = Ausencia(
            id = 51, empregoId = empregoId, tipo = TipoAusencia.DayOff, dataInicio = LocalDate.of(2026, 12, 4),
            dataFim = LocalDate.of(2026, 12, 4), tipoFolga = TipoFolga.DAY_OFF, observacao = "Ponte"
        )
        val vm = viewModel(folga)

        vm.onAction(AusenciaFormAction.SelecionarTipoFolga(TipoFolga.COMPENSACAO))
        assertTrue(vm.uiState.value.totalAlteracoes > 0)

        vm.onAction(AusenciaFormAction.Descartar)

        assertEquals(0, vm.uiState.value.totalAlteracoes)
        assertEquals(TipoFolga.DAY_OFF, vm.uiState.value.tipoFolga)
    }

    @Test
    fun `descartar e depois cancelar volta sem alteracoes pendentes`() {
        val vm = viewModel(declaracao)
        val (eventos, job) = coletar(vm)

        vm.onAction(AusenciaFormAction.AtualizarObservacao("Dentista"))
        vm.onAction(AusenciaFormAction.Descartar)
        vm.onAction(AusenciaFormAction.Cancelar)

        assertEquals(0, vm.uiState.value.totalAlteracoes)
        assertTrue(eventos.any { it is AusenciaFormUiEvent.Voltar })
        job.cancel()
    }
}
