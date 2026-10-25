// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCarga.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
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
    private val saldoCalculador: HistorySaldoCalculador
) {

    fun observar(
        empregoId: Long,
        emprego: Emprego,
        configuracao: ConfiguracaoEmprego?,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): Flow<CargaHistorico> = flow {
        val saldoInicial = saldoCalculador.calcularSaldoInicialDoPeriodo(empregoId, dataInicio)
        emitAll(
            combine(
                pontoRepository.observarPorEmpregoEPeriodo(empregoId, dataInicio, dataFim),
                ausenciaRepository.observarAtivasPorEmprego(empregoId),
                feriadoRepository.observarTodosAtivos(),
                ajusteSaldoRepository.observarPorEmprego(empregoId)
            ) { pontos, ausencias, feriados, ajustes ->
                // Resolver foto paths ausentes do banco via filesystem (idempotente)
                val pontosResolvidos = pontos.map { ponto ->
                    if (ponto.temFotoComprovante) return@map ponto
                    val path = resolverFotoPontoUseCase(ponto) ?: return@map ponto
                    ponto.copy(fotoComprovantePath = path)
                }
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
