package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.usecase.ferias.TextoFerias
import br.com.tlmacedo.meuponto.domain.texto.texto
import io.mockk.every
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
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

/**
 * Formulário de ausência do tipo Férias integrado aos ciclos reais (Task 10), com regressão dos
 * demais tipos (continuam pelo Criar/AtualizarAusenciaUseCase).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AusenciaFormFeriasCicloTest {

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
    private val registrarFerias = mockk<RegistrarFeriasNoCicloUseCase>()
    private val vincularFerias = mockk<VincularFeriasAoCicloUseCase>()
    private val descanso = mockk<DescansoOuFeriadoProvider>()

    private fun ciclo(numero: Int, id: Long?, ignorado: Boolean = false): CicloFerias {
        val inicio = admissao.plusYears((numero - 1).toLong())
        return CicloFerias(
            id = id, empregoId = empregoId, numero = numero, inicioAquisitivo = inicio,
            fimAquisitivo = inicio.plusYears(1).minusDays(1), fimConcessivo = inicio.plusYears(2).minusDays(1),
            ignorado = ignorado
        )
    }

    private fun comSaldo(ciclo: CicloFerias, gozados: Int, ferias: List<Ausencia> = emptyList()) = CicloComSaldo(
        ciclo, SaldoCiclo(30, 0, gozados, 0, 0),
        if (gozados >= 30) EstadoCiclo.QUITADO else EstadoCiclo.DISPONIVEL, ferias
    )

    private val feriasDoCiclo4 = listOf(
        Ausencia(id = 41, empregoId = empregoId, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2025, 1, 6), dataFim = LocalDate.of(2025, 1, 10), periodoAquisitivoId = 4),
        Ausencia(id = 42, empregoId = empregoId, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2025, 4, 7), dataFim = LocalDate.of(2025, 4, 11), periodoAquisitivoId = 4)
    )

    // Ciclo 1 quitado, ciclo 2 ignorado, ciclo 3 com saldo (sugerido), ciclo 4 com 2 períodos.
    private val c1 = comSaldo(ciclo(1, 1), 30)
    private val c2 = comSaldo(ciclo(2, 2, ignorado = true), 0)
    private val c3 = comSaldo(ciclo(3, null), 0)
    private val c4 = comSaldo(ciclo(4, 4), 10, feriasDoCiclo4)

    init {
        coEvery { obterEmpregoAtivo() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(
            Emprego(id = empregoId, nome = "Empresa", dataInicioTrabalho = admissao)
        )
        coEvery { calcularMetadata(any(), any()) } returns null
        coEvery { obterCiclos(empregoId, any()) } returns
            VisaoFerias(empregoId, admissao, ConfiguracaoFerias(empregoId), listOf(c1, c2, c3, c4), emptyList())
        coEvery { descanso.para(empregoId, any()) } returns { false }
    }

    private fun criarViewModel(ausenciaId: Long = 0L, tipo: String? = null) = AusenciaFormViewModel(
        savedStateHandle = SavedStateHandle(buildMap {
            put("ausenciaId", ausenciaId)
            if (tipo != null) put("tipo", tipo)
            put("data", "2026-12-01")
        }),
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
        registrarFeriasNoCicloUseCase = registrarFerias,
        vincularFeriasAoCicloUseCase = vincularFerias,
        descansoOuFeriadoProvider = descanso,
        textos = resolvedorDeTeste()
    )

    private fun recusa(texto: TextoDominio) = ResultadoValidacaoFerias(CodigoValidacaoFerias.MAXIMO_PERIODOS, texto)

    // ------------------------------------------------------------------
    // (a) Carregamento dos ciclos
    // ------------------------------------------------------------------

    @Test
    fun `ferias novo carrega ciclos reais sem ignorados e sugere o primeiro com saldo`() {
        val estado = criarViewModel().uiState.value

        coVerify(exactly = 1) { obterCiclos(empregoId, any()) }
        assertEquals(listOf(c1, c3, c4), estado.ciclosDisponiveis)
        assertEquals(c3, estado.cicloSelecionado)
        // O ciclo escolhido também alimenta as datas do período aquisitivo (metadados e validação).
        assertEquals(c3.ciclo.inicioAquisitivo, estado.dataInicioPeriodoAquisitivo)
        assertEquals(c3.ciclo.fimAquisitivo, estado.dataFimPeriodoAquisitivo)
        assertFalse(estado.mostrarDicaAdmissao)
    }

    @Test
    fun `escolher o tipo ferias depois de outro tipo carrega os ciclos`() {
        val vm = criarViewModel(tipo = "Atestado")
        coVerify(exactly = 0) { obterCiclos(any(), any()) }
        assertTrue(vm.uiState.value.ciclosDisponiveis.isEmpty())

        vm.onAction(AusenciaFormAction.SelecionarTipo(TipoAusencia.Ferias))

        coVerify(exactly = 1) { obterCiclos(empregoId, any()) }
        assertEquals(c3, vm.uiState.value.cicloSelecionado)
    }

    @Test
    fun `sem admissao nao carrega ciclos e mostra a dica`() {
        coEvery { obterEmpregoAtivo() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(
            Emprego(id = empregoId, nome = "Empresa", dataInicioTrabalho = null)
        )
        val estado = criarViewModel().uiState.value

        coVerify(exactly = 0) { obterCiclos(any(), any()) }
        assertTrue(estado.ciclosDisponiveis.isEmpty())
        assertNull(estado.cicloSelecionado)
        assertTrue(estado.mostrarDicaAdmissao)
    }

    @Test
    fun `falha ao carregar ciclos nao derruba o formulario`() {
        coEvery { obterCiclos(empregoId, any()) } throws IllegalStateException("banco")
        val estado = criarViewModel().uiState.value

        assertFalse(estado.isLoading)
        assertTrue(estado.ciclosDisponiveis.isEmpty())
        assertNull(estado.cicloSelecionado)
    }

    @Test
    fun `rotulo do ciclo mostra numero, aquisitivo e dias restantes`() {
        assertEquals("Ciclo 4 · 10/11/2024 a 09/11/2025 · restam 20 dias", rotuloCicloFerias(context.resources, c4))
        assertEquals("Ciclo 1 · 10/11/2021 a 09/11/2022 · restam 0 dias", rotuloCicloFerias(context.resources, c1))
    }

    // ------------------------------------------------------------------
    // Validação em tempo real
    // ------------------------------------------------------------------

    @Test
    fun `periodo curto demais para completar o ciclo mostra a regra em tempo real`() {
        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.SelecionarCicloFerias(c4))
        // Ciclo 4 já tem 5 + 5 dias; um 3º período de 5 dias deixa 15 dias sem caber em mais períodos.
        vm.onAction(AusenciaFormAction.SelecionarDataInicio(LocalDate.of(2026, 12, 1)))
        vm.onAction(AusenciaFormAction.SelecionarDataFim(LocalDate.of(2026, 12, 5)))

        assertEquals(c4, vm.uiState.value.cicloSelecionado)
        assertTrue(vm.uiState.value.validacaoCiclo!!.contains("14"))

        // Um período de 20 dias fecha o ciclo corretamente: a mensagem some.
        vm.onAction(AusenciaFormAction.SelecionarDataFim(LocalDate.of(2026, 12, 20)))
        assertNull(vm.uiState.value.validacaoCiclo)
    }

    // ------------------------------------------------------------------
    // (b) e (c) Salvar novo gozo pelo ciclo
    // ------------------------------------------------------------------

    @Test
    fun `salvar novo gozo usa RegistrarFeriasNoCiclo com o ciclo escolhido e nao o Criar`() {
        val inicio = slot<LocalDate>()
        val fim = slot<LocalDate>()
        val criada = Ausencia(id = 99, empregoId = empregoId, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2026, 12, 1), dataFim = LocalDate.of(2026, 12, 30))
        coEvery { registrarFerias(c3.ciclo, capture(inicio), capture(fim), any(), any(), any(), any()) } returns
            ResultadoRegistroFerias.Sucesso(criada, c3.ciclo.copy(id = 3))

        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.SelecionarDataFim(LocalDate.of(2026, 12, 30)))
        vm.onAction(AusenciaFormAction.Salvar)

        coVerify(exactly = 1) { registrarFerias(c3.ciclo, any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { criarAusencia(any<Ausencia>()) }
        coVerify(exactly = 0) { atualizarAusencia(any()) }
        assertEquals(LocalDate.of(2026, 12, 1), inicio.captured)
        assertEquals(LocalDate.of(2026, 12, 30), fim.captured)
        assertNull(vm.uiState.value.erro)
    }

    @Test
    fun `inicio proximo de descanso pede confirmacao e so grava depois de confirmar`() {
        val aviso = ResultadoValidacaoFerias(CodigoValidacaoFerias.INICIO_PROXIMO_DESCANSO, TextoFerias.INICIO_PROXIMO_DESCANSO.texto())
        val criada = Ausencia(id = 99, empregoId = empregoId, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2026, 12, 3), dataFim = LocalDate.of(2026, 12, 22))
        coEvery { registrarFerias(any(), any(), any(), any(), any(), any(), any(), false) } returns
            ResultadoRegistroFerias.ConfirmarInicioProximoDescanso(aviso)
        coEvery { registrarFerias(any(), any(), any(), any(), any(), any(), any(), true) } returns
            ResultadoRegistroFerias.Sucesso(criada, c3.ciclo.copy(id = 3))

        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.Salvar)

        assertEquals(
            "A CLT veda iniciar férias nos 2 dias antes de descanso/feriado. Registrar mesmo assim?",
            vm.uiState.value.confirmacaoInicioProximoDescanso
        )
        assertFalse(vm.uiState.value.isSalvando)
        assertNull(vm.uiState.value.erro)
        coVerify(exactly = 0) { registrarFerias(any(), any(), any(), any(), any(), any(), any(), true) }

        vm.onAction(AusenciaFormAction.ConfirmarInicioProximoDescanso)

        coVerify(exactly = 1) { registrarFerias(any(), any(), any(), any(), any(), any(), any(), true) }
        assertNull(vm.uiState.value.confirmacaoInicioProximoDescanso)
        assertNull(vm.uiState.value.erro)
    }

    @Test
    fun `cancelar a confirmacao do inicio nao grava`() {
        val aviso = ResultadoValidacaoFerias(CodigoValidacaoFerias.INICIO_PROXIMO_DESCANSO, TextoFerias.INICIO_PROXIMO_DESCANSO.texto())
        coEvery { registrarFerias(any(), any(), any(), any(), any(), any(), any(), false) } returns
            ResultadoRegistroFerias.ConfirmarInicioProximoDescanso(aviso)

        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.Salvar)
        vm.onAction(AusenciaFormAction.CancelarConfirmacaoInicio)

        assertNull(vm.uiState.value.confirmacaoInicioProximoDescanso)
        coVerify(exactly = 0) { registrarFerias(any(), any(), any(), any(), any(), any(), any(), true) }
    }

    @Test
    fun `recusa do dominio aparece no campo de erro do formulario`() {
        coEvery { registrarFerias(any(), any(), any(), any(), any(), any(), any()) } returns
            ResultadoRegistroFerias.Recusado(recusa(TextoFerias.MAXIMO_PERIODOS.texto(3)))

        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.Salvar)

        assertEquals("As férias podem ser divididas em no máximo 3 períodos.", vm.uiState.value.erro)
        assertFalse(vm.uiState.value.isSalvando)
    }

    @Test
    fun `erro do dominio aparece no campo de erro do formulario`() {
        coEvery { registrarFerias(any(), any(), any(), any(), any(), any(), any()) } returns
            ResultadoRegistroFerias.Erro(TextoFerias.CICLO_IGNORADO.texto())

        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.Salvar)

        assertEquals("Este ciclo está ignorado. Reative-o para lançar férias.", vm.uiState.value.erro)
        assertFalse(vm.uiState.value.isSalvando)
    }

    @Test
    fun `erro da criacao da ausencia aparece no campo de erro do formulario`() {
        coEvery { registrarFerias(any(), any(), any(), any(), any(), any(), any()) } returns
            ResultadoRegistroFerias.Erro(TextoAusencia.SOBREPOSICAO.texto())

        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.Salvar)

        assertEquals("Já existe uma ausência registrada neste período", vm.uiState.value.erro)
        assertFalse(vm.uiState.value.isSalvando)
    }

    @Test
    fun `excecao inesperada ao registrar vira mensagem sem crash`() {
        coEvery { descanso.para(empregoId, any()) } throws IllegalStateException("jornada")

        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.Salvar)

        assertEquals("Não foi possível salvar as férias.", vm.uiState.value.erro)
        assertFalse(vm.uiState.value.isSalvando)
        coVerify(exactly = 0) { criarAusencia(any<Ausencia>()) }
    }

    @Test
    fun `sem admissao salvar ferias segue o caminho antigo pelo Criar`() {
        coEvery { obterEmpregoAtivo() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(
            Emprego(id = empregoId, nome = "Empresa", dataInicioTrabalho = null)
        )
        coEvery { ausenciaRepository.buscarFeriasPorPeriodoAquisitivo(any(), any(), any()) } returns emptyList()
        val salvo = slot<Ausencia>()
        coEvery { criarAusencia(capture(salvo)) } answers { ResultadoCriarAusencia.Sucesso(salvo.captured.copy(id = 5)) }

        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.SelecionarDataInicioPeriodoAquisitivo(LocalDate.of(2025, 1, 1)))
        vm.onAction(AusenciaFormAction.SelecionarDataFimPeriodoAquisitivo(LocalDate.of(2025, 12, 31)))
        vm.onAction(AusenciaFormAction.SelecionarDataFim(LocalDate.of(2026, 12, 30)))
        vm.onAction(AusenciaFormAction.Salvar)

        coVerify(exactly = 1) { criarAusencia(any<Ausencia>()) }
        coVerify(exactly = 0) { registrarFerias(any(), any(), any(), any(), any(), any(), any()) }
        assertNull(salvo.captured.periodoAquisitivoId)
        assertEquals(LocalDate.of(2025, 1, 1), salvo.captured.dataInicioPeriodoAquisitivo)
    }

    // ------------------------------------------------------------------
    // (d) Edição e vínculo
    // ------------------------------------------------------------------

    private val feriasSemCiclo = Ausencia(
        id = 50, empregoId = empregoId, tipo = TipoAusencia.Ferias,
        dataInicio = LocalDate.of(2023, 7, 3), dataFim = LocalDate.of(2023, 7, 22),
        periodoAquisitivoId = null, dataInicioPeriodoAquisitivo = null, dataFimPeriodoAquisitivo = null
    )

    @Test
    fun `editar ferias sem ciclo oferece vincular e vincular chama o caso de uso`() {
        coEvery { ausenciaRepository.buscarPorId(50) } returns feriasSemCiclo
        val vinculada = feriasSemCiclo.copy(
            periodoAquisitivoId = 3,
            dataInicioPeriodoAquisitivo = c3.ciclo.inicioAquisitivo,
            dataFimPeriodoAquisitivo = c3.ciclo.fimAquisitivo
        )
        coEvery { vincularFerias(50, c3.ciclo) } returns ResultadoVinculo.Sucesso(vinculada, c3.ciclo.copy(id = 3))

        val vm = criarViewModel(ausenciaId = 50)
        assertTrue(vm.uiState.value.podeVincular)
        // Editar não escolhe ciclo nem mexe nas datas de PA sozinho.
        assertNull(vm.uiState.value.dataInicioPeriodoAquisitivo)

        vm.vincular(c3)

        coVerify(exactly = 1) { vincularFerias(50, c3.ciclo) }
        val estado = vm.uiState.value
        assertEquals(3L, estado.periodoAquisitivoId)
        assertEquals(c3.ciclo.inicioAquisitivo, estado.dataInicioPeriodoAquisitivo)
        assertEquals(c3.ciclo.fimAquisitivo, estado.dataFimPeriodoAquisitivo)
        assertFalse(estado.podeVincular)
        assertNull(estado.erro)
    }

    @Test
    fun `vinculo recusado mostra a mensagem e mantem a ferias sem ciclo`() {
        coEvery { ausenciaRepository.buscarPorId(50) } returns feriasSemCiclo
        coEvery { vincularFerias(50, c4.ciclo) } returns
            ResultadoVinculo.Recusado(recusa(TextoFerias.EXCEDE_DIREITO.texto(30, 0, 30)))

        val vm = criarViewModel(ausenciaId = 50)
        vm.vincular(c4)

        val estado = vm.uiState.value
        assertEquals("Gozados (30) + vendidos (0) passam dos 30 dias de direito.", estado.erro)
        assertNull(estado.periodoAquisitivoId)
        assertTrue(estado.podeVincular)
    }

    @Test
    fun `editar ferias ja vinculada preserva o vinculo e salva pelo Atualizar`() {
        val vinculada = feriasDoCiclo4[0].copy(
            dataInicioPeriodoAquisitivo = c4.ciclo.inicioAquisitivo,
            dataFimPeriodoAquisitivo = c4.ciclo.fimAquisitivo
        )
        coEvery { ausenciaRepository.buscarPorId(41) } returns vinculada
        val salvo = slot<Ausencia>()
        coEvery { atualizarAusencia(capture(salvo)) } answers { ResultadoAtualizarAusencia.Sucesso(salvo.captured) }

        val vm = criarViewModel(ausenciaId = 41)
        assertFalse(vm.uiState.value.podeVincular)
        assertEquals(c4, vm.uiState.value.cicloSelecionado)

        vm.onAction(AusenciaFormAction.AtualizarObservacao("Viagem"))
        vm.onAction(AusenciaFormAction.Salvar)

        coVerify(exactly = 1) { atualizarAusencia(any()) }
        coVerify(exactly = 0) { registrarFerias(any(), any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { vincularFerias(any(), any()) }
        assertEquals(4L, salvo.captured.periodoAquisitivoId)
        assertEquals("Viagem", salvo.captured.observacao)
    }

    @Test
    fun `vinculo com ciclo que nao existe mais tambem oferece vincular como no hub`() {
        val orfa = feriasSemCiclo.copy(
            periodoAquisitivoId = 99,
            dataInicioPeriodoAquisitivo = LocalDate.of(2022, 11, 10),
            dataFimPeriodoAquisitivo = LocalDate.of(2023, 11, 9)
        )
        coEvery { ausenciaRepository.buscarPorId(50) } returns orfa
        coEvery { obterCiclos(empregoId, any()) } returns
            VisaoFerias(empregoId, admissao, ConfiguracaoFerias(empregoId), listOf(c1, c2, c3, c4), listOf(orfa))
        coEvery { vincularFerias(50, c3.ciclo) } returns
            ResultadoVinculo.Sucesso(orfa.copy(periodoAquisitivoId = 3), c3.ciclo.copy(id = 3))

        val vm = criarViewModel(ausenciaId = 50)
        assertTrue(vm.uiState.value.podeVincular)
        // O vínculo gravado continua o mesmo até o usuário vincular.
        assertEquals(99L, vm.uiState.value.periodoAquisitivoId)

        vm.onAction(AusenciaFormAction.SelecionarCicloFerias(c3))
        assertEquals(c3, vm.uiState.value.cicloSelecionado)
        vm.onAction(AusenciaFormAction.VincularAoCiclo(c3))

        coVerify(exactly = 1) { vincularFerias(50, c3.ciclo) }
        assertEquals(3L, vm.uiState.value.periodoAquisitivoId)
    }

    @Test
    fun `seletor nao troca o ciclo de uma ferias ja vinculada`() {
        val vinculada = feriasDoCiclo4[0].copy(
            dataInicioPeriodoAquisitivo = c4.ciclo.inicioAquisitivo,
            dataFimPeriodoAquisitivo = c4.ciclo.fimAquisitivo
        )
        coEvery { ausenciaRepository.buscarPorId(41) } returns vinculada

        val vm = criarViewModel(ausenciaId = 41)
        vm.onAction(AusenciaFormAction.SelecionarCicloFerias(c3))

        val estado = vm.uiState.value
        assertEquals(c4, estado.cicloSelecionado)
        assertEquals(4L, estado.periodoAquisitivoId)
        assertEquals(c4.ciclo.inicioAquisitivo, estado.dataInicioPeriodoAquisitivo)
        assertTrue(estado.feriasVinculadaAoCiclo)
        coVerify(exactly = 0) { vincularFerias(any(), any()) }
    }

    // ------------------------------------------------------------------
    // (e) Regressão: outros tipos seguem o caminho de sempre
    // ------------------------------------------------------------------

    @Test
    fun `salvar Atestado continua pelo CriarAusencia`() {
        val salvo = slot<Ausencia>()
        coEvery { criarAusencia(capture(salvo)) } answers { ResultadoCriarAusencia.Sucesso(salvo.captured.copy(id = 9)) }

        val vm = criarViewModel(tipo = "Atestado")
        vm.onAction(AusenciaFormAction.AtualizarObservacao("Consulta médica"))
        vm.onAction(AusenciaFormAction.Salvar)

        coVerify(exactly = 1) { criarAusencia(any<Ausencia>()) }
        coVerify(exactly = 0) { registrarFerias(any(), any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { obterCiclos(any(), any()) }
        assertEquals(TipoAusencia.Atestado, salvo.captured.tipo)
        assertNull(salvo.captured.periodoAquisitivoId)
        assertNull(salvo.captured.dataInicioPeriodoAquisitivo)
    }

    @Test
    fun `salvar Falta justificada continua pelo CriarAusencia`() {
        val salvo = slot<Ausencia>()
        coEvery { criarAusencia(capture(salvo)) } answers { ResultadoCriarAusencia.Sucesso(salvo.captured.copy(id = 9)) }

        val vm = criarViewModel(tipo = "Justificada")
        vm.onAction(AusenciaFormAction.AtualizarObservacao("Velório"))
        vm.onAction(AusenciaFormAction.Salvar)

        coVerify(exactly = 1) { criarAusencia(any<Ausencia>()) }
        coVerify(exactly = 0) { registrarFerias(any(), any(), any(), any(), any(), any(), any()) }
        assertEquals(TipoAusencia.Falta.Justificada, salvo.captured.tipo)
    }

    @Test
    fun `trocar de ferias para DayOff no novo salva pelo CriarAusencia sem ciclo`() {
        val salvo = slot<Ausencia>()
        coEvery { criarAusencia(capture(salvo)) } answers { ResultadoCriarAusencia.Sucesso(salvo.captured.copy(id = 9)) }

        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.SelecionarTipo(TipoAusencia.DayOff))
        vm.onAction(AusenciaFormAction.Salvar)

        coVerify(exactly = 1) { criarAusencia(any<Ausencia>()) }
        coVerify(exactly = 0) { registrarFerias(any(), any(), any(), any(), any(), any(), any()) }
        assertEquals(TipoAusencia.DayOff, salvo.captured.tipo)
        assertNull(salvo.captured.periodoAquisitivoId)
        assertNull(salvo.captured.dataInicioPeriodoAquisitivo)
    }

    @Test
    fun `editar Atestado continua pelo AtualizarAusencia`() {
        val atestado = Ausencia(
            id = 60, empregoId = empregoId, tipo = TipoAusencia.Atestado,
            dataInicio = LocalDate.of(2026, 3, 2), dataFim = LocalDate.of(2026, 3, 2), observacao = "Gripe"
        )
        coEvery { ausenciaRepository.buscarPorId(60) } returns atestado
        val salvo = slot<Ausencia>()
        coEvery { atualizarAusencia(capture(salvo)) } answers { ResultadoAtualizarAusencia.Sucesso(salvo.captured) }

        val vm = criarViewModel(ausenciaId = 60)
        assertFalse(vm.uiState.value.podeVincular)
        vm.onAction(AusenciaFormAction.Salvar)

        coVerify(exactly = 1) { atualizarAusencia(any()) }
        coVerify(exactly = 0) { criarAusencia(any<Ausencia>()) }
        coVerify(exactly = 0) { obterCiclos(any(), any()) }
        assertEquals("Gripe", salvo.captured.observacao)
        assertNull(salvo.captured.periodoAquisitivoId)
    }

    // ------------------------------------------------------------------
    // Vários empregos: a admissão vem do emprego da própria ausência
    // ------------------------------------------------------------------

    private val outroEmpregoId = 8L
    private val feriasDoOutroEmprego = Ausencia(
        id = 80, empregoId = outroEmpregoId, tipo = TipoAusencia.Ferias,
        dataInicio = LocalDate.of(2026, 2, 2), dataFim = LocalDate.of(2026, 2, 21), periodoAquisitivoId = 81
    )

    @Test
    fun `editar ferias de outro emprego usa a admissao desse emprego mesmo sem admissao no ativo`() {
        coEvery { obterEmpregoAtivo() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(
            Emprego(id = empregoId, nome = "Ativo", dataInicioTrabalho = null)
        )
        val admissaoOutro = LocalDate.of(2023, 5, 2)
        val cicloOutro = comSaldo(
            CicloFerias(id = 81, empregoId = outroEmpregoId, numero = 1, inicioAquisitivo = admissaoOutro,
                fimAquisitivo = admissaoOutro.plusYears(1).minusDays(1), fimConcessivo = admissaoOutro.plusYears(2).minusDays(1)),
            20, listOf(feriasDoOutroEmprego)
        )
        coEvery { obterCiclos(outroEmpregoId, any()) } returns
            VisaoFerias(outroEmpregoId, admissaoOutro, ConfiguracaoFerias(outroEmpregoId), listOf(cicloOutro), emptyList())
        coEvery { ausenciaRepository.buscarPorId(80) } returns feriasDoOutroEmprego

        val estado = criarViewModel(ausenciaId = 80).uiState.value

        coVerify(exactly = 1) { obterCiclos(outroEmpregoId, any()) }
        assertEquals(admissaoOutro, estado.dataInicioTrabalho)
        assertFalse(estado.mostrarDicaAdmissao)
        assertEquals(cicloOutro, estado.cicloSelecionado)
    }

    @Test
    fun `editar ferias de outro emprego sem admissao mostra a dica mesmo com admissao no ativo`() {
        coEvery { obterCiclos(outroEmpregoId, any()) } returns
            VisaoFerias(outroEmpregoId, null, ConfiguracaoFerias(outroEmpregoId), emptyList(), emptyList())
        coEvery { ausenciaRepository.buscarPorId(80) } returns feriasDoOutroEmprego

        val estado = criarViewModel(ausenciaId = 80).uiState.value

        assertNull(estado.dataInicioTrabalho)
        assertTrue(estado.mostrarDicaAdmissao)
        assertTrue(estado.ciclosDisponiveis.isEmpty())
    }

    // ------------------------------------------------------------------
    // Guarda de envio duplo no ViewModel
    // ------------------------------------------------------------------

    @Test
    fun `salvar em andamento ignora novo envio`() {
        val portao = kotlinx.coroutines.CompletableDeferred<ResultadoRegistroFerias>()
        coEvery { registrarFerias(any(), any(), any(), any(), any(), any(), any(), any()) } coAnswers { portao.await() }

        val vm = criarViewModel()
        vm.onAction(AusenciaFormAction.Salvar)
        assertTrue(vm.uiState.value.isSalvando)
        vm.onAction(AusenciaFormAction.Salvar)

        coVerify(exactly = 1) { registrarFerias(any(), any(), any(), any(), any(), any(), any(), any()) }
        portao.complete(ResultadoRegistroFerias.Erro(TextoAusencia.SOBREPOSICAO.texto()))
    }
}
