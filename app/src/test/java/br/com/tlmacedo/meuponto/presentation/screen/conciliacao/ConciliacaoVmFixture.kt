package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import android.content.Context
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.cargo.ObterSalarioVigenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.SimularPagamentoHorasExtrasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.CalcularDivergenciaDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ConciliarExcedenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeContextoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ListarDiasParaConciliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.RegistrarExtratoOficialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ReverterConciliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/**
 * Montagem comum dos testes da ViewModel de conciliação: fakes de repositório/contexto com os casos de uso
 * REAIS (o domínio de verdade é quem aceita ou recusa o que a tela monta). Hoje fixo em 20/10/2026.
 */
internal class ConciliacaoVmFixture(private val despachante: CoroutineDispatcher) {
    val fuso: ZoneId = ZoneId.of("America/Boa_Vista")
    val repo = FakeConciliacaoRepository()
    val ctx = FakeContextoConciliacao(banco = 331)
    val obterEmprego = mockk<ObterEmpregoAtivoUseCase>()
    private val emprego = mockk<Emprego>(relaxed = true) { every { id } returns 1L }
    val salarioVigente = mockk<ObterSalarioVigenteUseCase>()
    val versoes = mockk<VersaoJornadaRepository>()
    val simulador = SimuladorDoDia(contextoDeTeste(), resolvedorDeTeste(contextoDeTeste()), SimularPagamentoHorasExtrasUseCase(salarioVigente, versoes), versoes)

    init {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        // 15/10 do chamado: app creditou 01h48, a empresa 03h36; retido de 03h33. 16/10: sem retido.
        // Simulação: salário FICTÍCIO de 6.000,00 e versão de jornada padrão (divisor 200, 50%, 20%).
        coEvery { salarioVigente.invoke(any(), any()) } returns 6000.0
        coEvery { versoes.buscarPorEmpregoEData(any(), any()) } returns
            VersaoJornada(empregoId = 1, dataInicio = LocalDate.of(2026, 1, 1))
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 213)
        ctx.dia(d(16), saldoDiaMinutos = 100, retidoMinutos = 0)
    }

    fun d(dia: Int, mes: Int = 10): LocalDate = LocalDate.of(2026, mes, dia)

    fun criar(
        hoje: LocalDate = d(20),
        listar: ListarDiasParaConciliacaoUseCase =
            ListarDiasParaConciliacaoUseCase(repo, CalcularDivergenciaDiaUseCase(repo, ctx), despachante)
    ) = ConciliacaoViewModel(
        contextoDeTeste(), resolvedorDeTeste(contextoDeTeste()), obterEmprego, listar, repo, RegistrarExtratoOficialUseCase(repo),
        CalcularDivergenciaDiaUseCase(repo, ctx), ConciliarExcedenteUseCase(repo, ctx),
        ReverterConciliacaoUseCase(repo), simulador, Clock.fixed(hoje.atStartOfDay(fuso).toInstant(), fuso)
    )
}

internal fun ConciliacaoViewModel.evento(codigo: String, credito: String = "", debito: String = "") =
    onAction(ConciliacaoAction.AdicionarEvento(EventoExtratoForm(codigo = codigo, descricao = "Evento $codigo", credito = credito, debito = debito)))

internal fun ConciliacaoViewModel.decisao(minutos: String, justificativa: String = "Folha de outubro") =
    onAction(ConciliacaoAction.AdicionarDecisao(DecisaoForm(minutos = minutos, justificativa = justificativa)))

/** Coleta os eventos (snackbar) desde já; o fluxo sem replay precisa de coletor inscrito antes da emissão. */
internal fun TestScope.coletarEventos(vm: ConciliacaoViewModel): MutableList<ConciliacaoEvent> {
    val lista = mutableListOf<ConciliacaoEvent>()
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.eventos.toList(lista) }
    return lista
}

internal fun msg(texto: String) = ConciliacaoEvent.MostrarMensagem(texto)

/** Simulador com salário FICTÍCIO de 6.000,00 e versão de jornada padrão, para os testes que não o exercitam. */
internal fun simuladorDeTeste(): SimuladorDoDia {
    val salario = mockk<ObterSalarioVigenteUseCase>()
    val versoes = mockk<VersaoJornadaRepository>()
    coEvery { salario.invoke(any(), any()) } returns 6000.0
    coEvery { versoes.buscarPorEmpregoEData(any(), any()) } returns
        VersaoJornada(empregoId = 1, dataInicio = LocalDate.of(2026, 1, 1))
    return SimuladorDoDia(contextoDeTeste(), resolvedorDeTeste(contextoDeTeste()), SimularPagamentoHorasExtrasUseCase(salario, versoes), versoes)
}

/** Contexto de teste com os textos reais de `res/values`. */
internal fun contextoDeTeste(): Context = mockk { every { resources } returns recursosDeArquivo() }
