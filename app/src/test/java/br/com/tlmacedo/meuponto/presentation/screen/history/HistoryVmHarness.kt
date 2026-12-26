package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import android.content.res.Resources
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.feriado.ImportarFeriadosNacionaisUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Textos reais de `res/values` para os testes do Histórico. */
internal val recursosHistorico: Resources by lazy { recursosDeArquivo() }

/** [Context] que só entrega os recursos: é o que o ViewModel usa. */
internal fun contextoDeTeste(): Context = mockk { every { resources } returns recursosHistorico }

/** Relógio fixo dos testes do Histórico (sem depender da data real); `hoje` = 2026-10-25. */
internal fun relogioFixoEm(dia: LocalDate): Clock =
    Clock.fixed(dia.atTime(12, 0).atZone(ZoneId.of("America/Sao_Paulo")).toInstant(), ZoneId.of("America/Sao_Paulo"))

/**
 * Montagem comum dos testes de ViewModel das correções do review (falhas de carga, observação do
 * emprego, cache). Repositórios relaxados, fontes controláveis e contadores de chamadas.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class HistoryVmHarness {

    val dispatcher = StandardTestDispatcher()

    val pontoRepository = mockk<PontoRepository>(relaxed = true)
    val ausenciaRepository = mockk<AusenciaRepository>(relaxed = true)
    val feriadoRepository = mockk<FeriadoRepository>(relaxed = true)
    val versaoJornadaRepository = mockk<VersaoJornadaRepository>(relaxed = true)
    val configuracaoEmpregoRepository = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
    val montarDias = mockk<MontarDiasHistoricoUseCase>(relaxed = true)
    val calcularBancoHorasUseCase = mockk<CalcularBancoHorasUseCase>(relaxed = true)
    val obterEmpregoAtivoUseCase = mockk<ObterEmpregoAtivoUseCase>(relaxed = true)
    val ajusteSaldoRepository = mockk<AjusteSaldoRepository>(relaxed = true)
    val preferenciasRepository = mockk<PreferenciasRepository>(relaxed = true)
    val gerarResumoPeriodoUseCase = mockk<GerarResumoPeriodoUseCase>(relaxed = true)
    val exportarRelatorioCsvUseCase = mockk<ExportarRelatorioCsvUseCase>(relaxed = true)
    val resolverFotoPontoUseCase = mockk<ResolverFotoPontoUseCase>(relaxed = true)

    /** Relógio fixo injetado no ViewModel; os testes derivam "hoje" dele. */
    val relogio: Clock = relogioFixoEm(LocalDate.of(2026, 10, 25))
    val hoje: LocalDate = LocalDate.now(relogio)
    val mesAtual: YearMonth = YearMonth.from(hoje)

    fun emprego(id: Long = 1L, nome: String = "Emprego Teste") = mockk<Emprego>(relaxed = true) {
        every { this@mockk.id } returns id
        every { this@mockk.nome } returns nome
        every { dataInicioTrabalho } returns null
    }

    /** Emprego ativo controlável: reemitir um emprego com outro conteúdo simula editar o emprego. */
    val empregoAtivo = MutableStateFlow(emprego())

    private val resultadoVazio = ResultadoDiasHistorico(
        diasHistorico = emptyList(),
        saldosAcumulados = emptyMap(),
        resumoPeriodo = ResumoPeriodo(),
        todasAusencias = emptyList(),
        todosFeriados = emptyList()
    )

    /** Conta as chamadas ao banco histórico (cada saldo inicial calculado). */
    var chamadasBanco = 0

    fun preparar() {
        Dispatchers.setMain(dispatcher)
        every { obterEmpregoAtivoUseCase.observar() } returns empregoAtivo
        every { preferenciasRepository.observarHistoricoVisualizacaoCalendario() } returns flowOf(true)
        every { preferenciasRepository.observarHistoricoResumoCiclo() } returns flowOf(false)
        every { preferenciasRepository.observarResumoPeriodoItensVisiveis() } returns flowOf(emptySet())
        every { preferenciasRepository.observarResumoPeriodoOrdemItens() } returns flowOf(emptyList())
        every { preferenciasRepository.observarDicaArrastarResumoVista() } returns flowOf(false)
        every { pontoRepository.observarPorEmpregoEPeriodo(any(), any(), any()) } returns flowOf(emptyList())
        every { pontoRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        every { ausenciaRepository.observarAtivasPorEmprego(any()) } returns flowOf(emptyList())
        every { feriadoRepository.observarTodosAtivos() } returns flowOf(emptyList())
        every { feriadoRepository.observarTodos() } returns flowOf(emptyList())
        every { ajusteSaldoRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        every { versaoJornadaRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        every { configuracaoEmpregoRepository.observarPorEmpregoId(any()) } returns flowOf(null)
        coEvery { versaoJornadaRepository.buscarVigente(any()) } returns null
        coEvery { calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } answers { chamadasBanco++; 0 }
        coEvery {
            montarDias(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } returns resultadoVazio
    }

    fun encerrar() = Dispatchers.resetMain()

    fun criarViewModel(): HistoryViewModel {
        val viewModel = HistoryViewModel(
        contextoDeTeste(),
            pontoRepository, ausenciaRepository, feriadoRepository, versaoJornadaRepository,
            configuracaoEmpregoRepository, montarDias, calcularBancoHorasUseCase, obterEmpregoAtivoUseCase,
            ajusteSaldoRepository, preferenciasRepository, gerarResumoPeriodoUseCase, exportarRelatorioCsvUseCase,
            resolverFotoPontoUseCase, mockk<ImportarFeriadosNacionaisUseCase>(relaxed = true), SavedStateHandle(), relogio
        )
        avancar()
        return viewModel
    }

    fun avancar() = dispatcher.scheduler.advanceUntilIdle()
}
