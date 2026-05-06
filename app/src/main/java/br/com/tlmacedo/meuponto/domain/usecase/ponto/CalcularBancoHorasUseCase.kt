// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/CalcularBancoHorasUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoFechamento
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject

/**
 * Caso de uso responsável pelo cálculo complexo do saldo do banco de horas.
 *
 * Consolida registros de ponto, fechamentos anteriores, ajustes manuais,
 * ausências registradas e feriados para determinar o saldo acumulado exato
 * em um determinado período ou até a data atual.
 *
 * @author Thiago
 * @since 1.0.0
 * @updated 8.0.0 - Integração total com VersaoJornada para cálculos retroativos precisos
 */
class CalcularBancoHorasUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val fechamentoPeriodoRepository: FechamentoPeriodoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val feriadoRepository: FeriadoRepository,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase
) {

    /**
     * Objeto que contém o resultado detalhado do cálculo do banco de horas.
     */
    data class ResultadoBancoHoras(
        val saldoTotal: Duration,
        val trabalhadoTotal: Duration = Duration.ZERO,
        val esperadoTotal: Duration = Duration.ZERO,
        val dataInicio: LocalDate,
        val dataFim: LocalDate,
        val diasTrabalhados: Int,
        val diasComAusencia: Int = 0,
        val diasUteisSemRegistro: Int = 0,
        val totalAjustesMinutos: Int,
        val totalAbonosMinutos: Int = 0,
        val ultimoFechamento: FechamentoPeriodo?
    ) {
        val bancoHoras: BancoHoras get() = BancoHoras(saldoTotal = saldoTotal)
        val saldoFormatado: String get() = bancoHoras.formatarSaldo()
        val positivo: Boolean get() = !saldoTotal.isNegative && !saldoTotal.isZero
        val negativo: Boolean get() = saldoTotal.isNegative
    }

    /**
     * Observa o saldo do banco de horas de forma reativa.
     *
     * @param empregoId ID do emprego
     * @param ateData Data limite para o cálculo (inclusive)
     * @return Flow que emite o resultado sempre que houver mudanças nos dados subjacentes
     */
    operator fun invoke(
        empregoId: Long,
        ateData: LocalDate = LocalDate.now()
    ): Flow<ResultadoBancoHoras> {
        return combine(
            pontoRepository.observarPorEmprego(empregoId),
            fechamentoPeriodoRepository.observarPorEmpregoId(empregoId),
            ajusteSaldoRepository.observarPorEmprego(empregoId),
            ausenciaRepository.observarAtivasPorEmprego(empregoId),
            feriadoRepository.observarTodosAtivos()
        ) { pontos, fechamentos, ajustes, ausencias, feriados ->
            // Busca o último fechamento manual ou automático para usar como base do saldo
            val fechamentoRelevante = fechamentos
                .filter {
                    it.tipo in listOf(
                        TipoFechamento.BANCO_HORAS,
                        TipoFechamento.CICLO_BANCO_AUTOMATICO
                    )
                }
                .filter { it.dataFimPeriodo < ateData }
                .maxByOrNull { it.dataFimPeriodo }

            calcularBancoHoras(
                empregoId,
                pontos,
                fechamentoRelevante,
                ajustes,
                ausencias,
                feriados,
                ateData
            )
        }
    }

    /**
     * Executa o cálculo de forma suspensa (não reativa).
     */
    suspend fun calcular(
        empregoId: Long,
        ateData: LocalDate = LocalDate.now()
    ): ResultadoBancoHoras {
        val ultimoFechamento =
            fechamentoPeriodoRepository.buscarUltimoFechamentoBancoAteData(empregoId, ateData)
        val dataInicio = ultimoFechamento?.dataFimPeriodo?.plusDays(1)
            ?: pontoRepository.buscarPrimeiraData(empregoId) ?: ateData

        val pontos = pontoRepository.buscarPorEmpregoEPeriodo(empregoId, dataInicio, ateData)
        val ajustes = ajusteSaldoRepository.buscarPorPeriodo(empregoId, dataInicio, ateData)
        val ausencias = ausenciaRepository.buscarPorPeriodo(empregoId, dataInicio, ateData)
        val feriados = feriadoRepository.buscarPorPeriodo(dataInicio, ateData)

        return calcularBancoHoras(
            empregoId,
            pontos,
            ultimoFechamento,
            ajustes,
            ausencias,
            feriados,
            ateData
        )
    }

    suspend fun calcularAteData(empregoId: Long, ateData: LocalDate): ResultadoBancoHoras =
        calcular(empregoId, ateData)

    /**
     * Calcula o banco de horas para um período específico, ignorando fechamentos.
     */
    suspend fun calcularParaPeriodo(
        empregoId: Long,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): ResultadoBancoHoras {
        val ajustes = ajusteSaldoRepository.buscarPorPeriodo(empregoId, dataInicio, dataFim)
        val ausencias = ausenciaRepository.buscarPorPeriodo(empregoId, dataInicio, dataFim)
        val feriados = feriadoRepository.buscarPorPeriodo(dataInicio, dataFim)

        return calcularBancoHorasParaPeriodo(
            empregoId,
            ajustes,
            ausencias,
            feriados,
            dataInicio,
            dataFim
        )
    }

    private suspend fun calcularBancoHoras(
        empregoId: Long,
        pontos: List<Ponto>,
        ultimoFechamento: FechamentoPeriodo?,
        ajustes: List<AjusteSaldo>,
        ausencias: List<Ausencia>,
        feriados: List<Feriado>,
        ateData: LocalDate
    ): ResultadoBancoHoras {
        val dataInicio =
            ultimoFechamento?.dataFimPeriodo?.plusDays(1) ?: pontos.minOfOrNull { it.data }
            ?: ateData

        if (dataInicio > ateData) {
            val saldoBase = if (ultimoFechamento?.tipo?.automatico == true)
                Duration.ofMinutes(ultimoFechamento.saldoAnteriorMinutos.toLong())
            else Duration.ZERO
            return ResultadoBancoHoras(
                saldoTotal = saldoBase,
                trabalhadoTotal = Duration.ZERO,
                esperadoTotal = Duration.ZERO,
                dataInicio = ateData,
                dataFim = ateData,
                diasTrabalhados = 0,
                diasComAusencia = 0,
                diasUteisSemRegistro = 0,
                totalAjustesMinutos = 0,
                totalAbonosMinutos = 0,
                ultimoFechamento = ultimoFechamento
            )
        }

        val resultadoInterno = calcularBancoHorasInterno(
            empregoId,
            ajustes,
            ausencias,
            feriados,
            dataInicio,
            ateData
        )

        val saldoFinal = if (ultimoFechamento?.tipo?.automatico == true) {
            resultadoInterno.saldoTotal.plusMinutes(ultimoFechamento.saldoAnteriorMinutos.toLong())
        } else {
            resultadoInterno.saldoTotal
        }

        return resultadoInterno.copy(
            saldoTotal = saldoFinal,
            ultimoFechamento = ultimoFechamento
        )
    }

    private suspend fun calcularBancoHorasParaPeriodo(
        empregoId: Long,
        ajustes: List<AjusteSaldo>,
        ausencias: List<Ausencia>,
        feriados: List<Feriado>,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): ResultadoBancoHoras {
        return calcularBancoHorasInterno(
            empregoId,
            ajustes,
            ausencias,
            feriados,
            dataInicio,
            dataFim
        )
            .copy(ultimoFechamento = null)
    }

    private suspend fun calcularBancoHorasInterno(
        empregoId: Long,
        ajustes: List<AjusteSaldo>,
        ausencias: List<Ausencia>,
        feriados: List<Feriado>,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): ResultadoBancoHoras {
        val ajustesNoPeriodo = ajustes.filter { it.data in dataInicio..dataFim }
        val ausenciasNoPeriodo =
            ausencias.filter { it.ativo && it.dataInicio <= dataFim && it.dataFim >= dataInicio }

        val feriadosPorData = mutableMapOf<LocalDate, Feriado>()
        val anosNoPeriodo = (dataInicio.year..dataFim.year).toList()
        for (feriado in feriados.filter { it.ativo }) {
            for (ano in anosNoPeriodo) {
                feriado.getDataParaAno(ano)?.let { data ->
                    if (data in dataInicio..dataFim) feriadosPorData[data] = feriado
                }
            }
        }

        val ausenciasPorData = mutableMapOf<LocalDate, MutableList<Ausencia>>()
        for (ausencia in ausenciasNoPeriodo) {
            var data = maxOf(ausencia.dataInicio, dataInicio)
            while (data <= minOf(ausencia.dataFim, dataFim)) {
                ausenciasPorData.getOrPut(data) { mutableListOf() }.add(ausencia)
                data = data.plusDays(1)
            }
        }

        var saldoTotal = Duration.ZERO
        var trabalhadoTotal = Duration.ZERO
        var esperadoTotal = Duration.ZERO
        var diasTrabalhados = 0
        var diasComAusencia = 0
        var diasUteisSemRegistro = 0
        var totalAbonosMinutos = 0

        var dataAtual = dataInicio
        while (dataAtual <= dataFim) {
            val ausenciasDoDia = ausenciasPorData[dataAtual] ?: emptyList()
            val feriadoDoDia = feriadosPorData[dataAtual]

            val resumoCompleto = obterResumoDiaCompletoUseCase(
                empregoId = empregoId,
                data = dataAtual
            )

            // Ausências que impactam o saldo devem ser contabilizadas mesmo sem ponto.
            //
            // Exemplos:
            // - Falta injustificada / compensação: debitam integralmente.
            // - Declaração: abona parte da jornada e o restante deve impactar o banco.
            //
            // Importante:
            // tempoAbonadoMinutos é computável para saldo/banco, mas não é hora trabalhada real.
            val deveContabilizarSaldo = resumoCompleto.resumoDia.temRegistro
                || resumoCompleto.isFaltaInjustificada
                || resumoCompleto.resumoDia.isDiminuirBanco
                || resumoCompleto.temDeclaracao
                || resumoCompleto.tempoAbonadoMinutos > 0

            if (deveContabilizarSaldo) {
                if (resumoCompleto.jornadaCompleta) diasTrabalhados++
                if (ausenciasDoDia.isNotEmpty()) diasComAusencia++

                totalAbonosMinutos += resumoCompleto.tempoAbonadoMinutos
                trabalhadoTotal = trabalhadoTotal.plus(resumoCompleto.horasTrabalhadas)
                esperadoTotal = esperadoTotal.plus(resumoCompleto.cargaHorariaEfetiva)
                saldoTotal = saldoTotal.plus(resumoCompleto.saldoDia)
            } else {
                // Só conta como dia útil sem registro quando não há ausência registrada
                val jornadaEsperada = resumoCompleto.cargaHorariaEfetivaMinutos
                if (jornadaEsperada > 0 && feriadoDoDia == null && ausenciasDoDia.isEmpty()) {
                    diasUteisSemRegistro++
                }
            }
            dataAtual = dataAtual.plusDays(1)
        }

        val totalAjustesMinutos = ajustesNoPeriodo.sumOf { it.minutos }
        saldoTotal = saldoTotal.plusMinutes(totalAjustesMinutos.toLong())

        return ResultadoBancoHoras(
            saldoTotal = saldoTotal,
            trabalhadoTotal = trabalhadoTotal,
            esperadoTotal = esperadoTotal,
            dataInicio = dataInicio,
            dataFim = dataFim,
            diasTrabalhados = diasTrabalhados,
            diasComAusencia = diasComAusencia,
            diasUteisSemRegistro = diasUteisSemRegistro,
            totalAjustesMinutos = totalAjustesMinutos,
            totalAbonosMinutos = totalAbonosMinutos,
            ultimoFechamento = null
        )
    }
}
