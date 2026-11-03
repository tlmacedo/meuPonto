// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCarga.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.ConcurrentHashMap

/** Resultado de uma carga: os dias montados e o saldo (banco) até a véspera do primeiro dia. */
internal data class CargaHistorico(
    val resultado: ResultadoDiasHistorico,
    /** Null quando o saldo inicial não pôde ser calculado (indisponível; 0 só semeia o acumulado). */
    val saldoInicial: Int?
)

/**
 * Leitura reativa dos dados do Histórico para um intervalo de datas, usada tanto para a janela
 * contínua de meses quanto para o mês de RH do cabeçalho.
 *
 * O saldo inicial é o `calcularSaldoInicialDoPeriodo` do primeiro dia do intervalo e a acumulação
 * dia a dia é a do [MontarDiasHistoricoUseCase] (`saldoInicialCalendario`), como sempre foi.
 */
internal class HistoryCarga(
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val feriadoRepository: FeriadoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val resolverFotoPontoUseCase: ResolverFotoPontoUseCase,
    private val montarDiasHistoricoUseCase: MontarDiasHistoricoUseCase,
    saldoCalculador: HistorySaldoCalculador,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    hoje: () -> LocalDate = { LocalDate.now() }
) {

    /** Saldo inicial por mês, reaproveitado entre cargas e invalidado quando os dados mudam. */
    private val saldosIniciais = HistorySaldoInicialCache(saldoCalculador, hoje)

    /**
     * Última impressão digital dos dados que influem no saldo, por emprego e por fluxo (janela ou
     * mês de RH): os dois fluxos observam feriados de formas diferentes (todos x ativos), então
     * comparar a impressão de um com a do outro esvaziaria o cache sem mudança real. O cache em si
     * é compartilhado, pois o saldo inicial de uma data é o mesmo nos dois.
     */
    private val impressaoPorFluxo = ConcurrentHashMap<Pair<Long, Fluxo>, Int>()

    /** Descarta o cache de saldos (ex.: o emprego ativo emitiu de novo). */
    fun invalidarSaldos() = saldosIniciais.invalidar()

    /**
     * Fluxo dos dados que o saldo inicial usa mas que a janela não observa: TODOS os pontos do
     * emprego (inclusive anteriores à janela), versões de jornada e configuração do emprego.
     */
    private fun sinaisDoSaldo(empregoId: Long): Flow<List<Any?>> = combine(
        pontoRepository.observarPorEmprego(empregoId),
        versaoJornadaRepository.observarPorEmprego(empregoId),
        configuracaoEmpregoRepository.observarPorEmpregoId(empregoId)
    ) { pontos, versoes, configuracao -> listOf(pontos, versoes, configuracao) }

    /**
     * Compara a impressão dos dados com a última vista para o emprego (mesmo em outra carga ou
     * depois de trocar de emprego e voltar) e esvazia o cache quando mudou.
     */
    private fun invalidarSeMudou(empregoId: Long, fluxo: Fluxo, dados: List<Any?>) {
        val impressao = dados.hashCode()
        val anterior = impressaoPorFluxo.put(empregoId to fluxo, impressao)
        if (anterior != null && anterior != impressao) saldosIniciais.invalidar()
    }

    /**
     * Janela contínua de meses: cada mês civil parte do saldo real da véspera do seu dia 1 (que
     * respeita zeramentos de ciclo e emprego sem banco), como no caminho antigo, onde cada mês
     * carregado tinha o seu saldo inicial. O saldo de um dia não depende de onde a janela começa.
     *
     * Os saldos iniciais vêm do cache por mês (um cálculo por mês novo) e são lidos dentro do
     * `combine`, de modo que uma edição com a tela aberta os recalcula.
     */
    fun observarPorMes(
        empregoId: Long,
        emprego: Emprego,
        configuracao: ConfiguracaoEmprego?,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): Flow<CargaHistorico> = flow {
        val meses = generateSequence(YearMonth.from(dataInicio)) { it.plusMonths(1) }
            .takeWhile { it <= YearMonth.from(dataFim) }.toList()
        emitAll(
            combine(
                pontoRepository.observarPorEmpregoEPeriodo(empregoId, dataInicio, dataFim),
                ausenciaRepository.observarAtivasPorEmprego(empregoId),
                // Todos (inclusive inativos): a lista precisa deles para reativação.
                // MontarDiasHistoricoUseCase já descarta inativos ao montar os dias.
                feriadoRepository.observarTodos(),
                ajusteSaldoRepository.observarPorEmprego(empregoId),
                sinaisDoSaldo(empregoId)
            ) { pontos, ausencias, feriados, ajustes, sinais ->
                invalidarSeMudou(empregoId, Fluxo.JANELA, listOf(ausencias, feriados, ajustes, sinais))
                val saldoPorMes = meses.associateWith { saldosIniciais.obter(empregoId, it.atDay(1)) }
                val pontosResolvidos = resolverFotos(pontos)
                val porMes = meses.map { mes ->
                    val inicio = maxOf(mes.atDay(1), dataInicio)
                    val fim = minOf(mes.atEndOfMonth(), dataFim)
                    val saldoIni = saldoPorMes.getValue(mes) ?: 0
                    montarDiasHistoricoUseCase(
                        empregoId = empregoId,
                        emprego = emprego,
                        configuracaoEmprego = configuracao,
                        dataInicio = inicio,
                        dataFim = fim,
                        periodosSelecionados = listOf(PeriodoHistorico(inicio, fim)),
                        pontos = pontosResolvidos.filter { it.data in inicio..fim },
                        ausencias = ausencias,
                        feriados = feriados,
                        ajustes = ajustes,
                        saldoInicialPeriodo = saldoIni,
                        saldoInicialCalendario = saldoIni
                    )
                }
                val ultimo = porMes.last()
                val algumMesSemSaldo = saldoPorMes.values.any { it == null }
                CargaHistorico(
                    resultado = ResultadoDiasHistorico(
                        diasHistorico = porMes.flatMap { it.diasHistorico }.sortedByDescending { it.data },
                        saldosAcumulados = porMes.fold(emptyMap()) { acc, r -> acc + r.saldosAcumulados },
                        resumoPeriodo = ultimo.resumoPeriodo,
                        todasAusencias = ultimo.todasAusencias,
                        todosFeriados = ultimo.todosFeriados
                    ),
                    // Qualquer mês sem saldo inicial deixa o acumulado errado: a carga toda fica indisponível.
                    saldoInicial = if (algumMesSemSaldo) null else saldoPorMes.getValue(meses.first())
                )
            }
        )
    }

    private suspend fun resolverFotos(pontos: List<Ponto>): List<Ponto> = pontos.map { ponto ->
        if (ponto.temFotoComprovante) return@map ponto
        val path = resolverFotoPontoUseCase(ponto) ?: return@map ponto
        ponto.copy(fotoComprovantePath = path)
    }

    /** Intervalo único (mês de RH do cabeçalho): saldo inicial na véspera do primeiro dia. */
    fun observar(
        empregoId: Long,
        emprego: Emprego,
        configuracao: ConfiguracaoEmprego?,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): Flow<CargaHistorico> = flow {
        emitAll(
            combine(
                pontoRepository.observarPorEmpregoEPeriodo(empregoId, dataInicio, dataFim),
                ausenciaRepository.observarAtivasPorEmprego(empregoId),
                feriadoRepository.observarTodosAtivos(),
                ajusteSaldoRepository.observarPorEmprego(empregoId),
                sinaisDoSaldo(empregoId)
            ) { pontos, ausencias, feriados, ajustes, sinais ->
                invalidarSeMudou(empregoId, Fluxo.RESUMO, listOf(ausencias, feriados, ajustes, sinais))
                val saldoInicial = saldosIniciais.obter(empregoId, dataInicio)
                // Resolver foto paths ausentes do banco via filesystem (idempotente)
                val pontosResolvidos = resolverFotos(pontos)
                val resultado = montarDiasHistoricoUseCase(
                    empregoId = empregoId,
                    emprego = emprego,
                    configuracaoEmprego = configuracao,
                    dataInicio = dataInicio,
                    dataFim = dataFim,
                    periodosSelecionados = listOf(PeriodoHistorico(dataInicio, dataFim)),
                    pontos = pontosResolvidos,
                    ausencias = ausencias,
                    feriados = feriados,
                    ajustes = ajustes,
                    saldoInicialPeriodo = saldoInicial ?: 0,
                    saldoInicialCalendario = saldoInicial ?: 0
                )
                CargaHistorico(resultado, saldoInicial)
            }
        )
    }
}

/** Fluxo de carga que observa os dados do saldo (cada um tem a sua impressão digital). */
private enum class Fluxo { JANELA, RESUMO }
