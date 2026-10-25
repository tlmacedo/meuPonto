// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCarga.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.YearMonth

/** Resultado de uma carga: os dias montados e o saldo (banco) até a véspera do primeiro dia. */
internal data class CargaHistorico(
    val resultado: ResultadoDiasHistorico,
    val saldoInicial: Int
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
    saldoCalculador: HistorySaldoCalculador
) {

    /** Saldo inicial por mês, reaproveitado entre cargas e invalidado quando os dados mudam. */
    private val saldosIniciais = HistorySaldoInicialCache(saldoCalculador)

    /**
     * Esvazia o cache quando o conteúdo que influi no saldo mudou em relação à emissão anterior
     * desta mesma carga; a primeira emissão nunca invalida.
     */
    private fun invalidarSeMudou(anterior: List<Any>?, atual: List<Any>) {
        if (anterior != null && anterior != atual) saldosIniciais.invalidar()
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
        var anterior: List<Any>? = null
        emitAll(
            combine(
                pontoRepository.observarPorEmpregoEPeriodo(empregoId, dataInicio, dataFim),
                ausenciaRepository.observarAtivasPorEmprego(empregoId),
                // Todos (inclusive inativos): a lista precisa deles para reativação.
                // MontarDiasHistoricoUseCase já descarta inativos ao montar os dias.
                feriadoRepository.observarTodos(),
                ajusteSaldoRepository.observarPorEmprego(empregoId)
            ) { pontos, ausencias, feriados, ajustes ->
                val atual = listOf(pontos, ausencias, feriados, ajustes)
                invalidarSeMudou(anterior, atual)
                anterior = atual
                val saldoPorMes = meses.associateWith { saldosIniciais.obter(empregoId, it.atDay(1)) }
                val pontosResolvidos = resolverFotos(pontos)
                val porMes = meses.map { mes ->
                    val inicio = maxOf(mes.atDay(1), dataInicio)
                    val fim = minOf(mes.atEndOfMonth(), dataFim)
                    val saldoIni = saldoPorMes.getValue(mes)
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
                CargaHistorico(
                    resultado = ResultadoDiasHistorico(
                        diasHistorico = porMes.flatMap { it.diasHistorico }.sortedByDescending { it.data },
                        saldosAcumulados = porMes.fold(emptyMap()) { acc, r -> acc + r.saldosAcumulados },
                        resumoPeriodo = ultimo.resumoPeriodo,
                        todasAusencias = ultimo.todasAusencias,
                        todosFeriados = ultimo.todosFeriados
                    ),
                    saldoInicial = saldoPorMes.getValue(meses.first())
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
        var anterior: List<Any>? = null
        emitAll(
            combine(
                pontoRepository.observarPorEmpregoEPeriodo(empregoId, dataInicio, dataFim),
                ausenciaRepository.observarAtivasPorEmprego(empregoId),
                feriadoRepository.observarTodosAtivos(),
                ajusteSaldoRepository.observarPorEmprego(empregoId)
            ) { pontos, ausencias, feriados, ajustes ->
                val atual = listOf(pontos, ausencias, feriados, ajustes)
                invalidarSeMudou(anterior, atual)
                anterior = atual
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
                    saldoInicialPeriodo = saldoInicial,
                    saldoInicialCalendario = saldoInicial
                )
                CargaHistorico(resultado, saldoInicial)
            }
        )
    }
}
