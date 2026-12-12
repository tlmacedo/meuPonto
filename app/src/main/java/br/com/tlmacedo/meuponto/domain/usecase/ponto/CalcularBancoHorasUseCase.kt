// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/CalcularBancoHorasUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoEventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.TipoFechamento
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EventoBancoHorasRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import timber.log.Timber
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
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
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val empregoRepository: EmpregoRepository,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val eventoBancoHorasRepository: EventoBancoHorasRepository
) {

    private val tiposMarcadorZeramento = setOf(
        TipoAjusteSaldo.ZERAR_BANCO,
        TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO,
        TipoAjusteSaldo.ZERAR_BANCO_MANUAL
    )

    private fun AjusteSaldo.isMarcadorZeramento(): Boolean =
        tipo in tiposMarcadorZeramento

    private suspend fun buscarUltimoMarcadorZeramentoAteData(
        empregoId: Long,
        ateData: LocalDate
    ): AjusteSaldo? =
        ajusteSaldoRepository.buscarPorEmprego(empregoId)
            .filter { it.isMarcadorZeramento() && !it.data.isAfter(ateData) }
            .maxWithOrNull(compareBy<AjusteSaldo> { it.data }.thenBy { it.criadoEm })


    private suspend fun buscarUltimoEventoZeramentoAteData(
        empregoId: Long,
        ateData: LocalDate
    ) = eventoBancoHorasRepository.buscarUltimoEventoDoTipoAteDataHora(
        empregoId = empregoId,
        tipoEvento = TipoEventoBancoHoras.ZERAMENTO_CICLO,
        ateDataHora = ateData.atTime(23, 59, 59)
    )

    private suspend fun buscarUltimoEventoZeramentoAteDataHora(
        empregoId: Long,
        ateDataHora: LocalDateTime
    ) = eventoBancoHorasRepository.buscarUltimoEventoDoTipoAteDataHora(
        empregoId = empregoId,
        tipoEvento = TipoEventoBancoHoras.ZERAMENTO_CICLO,
        ateDataHora = ateDataHora
    )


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
     * Calcula o banco acumulado do ciclo até [ateData], sem aplicar resets de período RH.
     *
     * Fonte única de verdade compartilhada entre Home e Histórico:
     * acumula de [VersaoJornada.dataInicioCicloBancoAtual] até min([ateData], fim do ciclo, hoje).
     * Retorna 0 se o banco não estiver habilitado ou a data estiver fora do ciclo.
     */
    
    /**
     * Banco histórico até a data informada.
     *
     * Regra:
     * - toda data deve exibir o saldo acumulado daquele momento;
     * - eventos de zeramento reiniciam o acumulado dali para frente;
     * - datas anteriores ao zeramento continuam mostrando o histórico anterior.
     */
    suspend fun calcularBancoHistoricoAteData(empregoId: Long, ateData: LocalDate): Int {
        val hoje = LocalDate.now()
        val dataReferencia = minOf(ateData, hoje)

        val versao = versaoJornadaRepository.buscarVigente(empregoId) ?: return 0
        if (!versao.temBancoHoras) return 0

        val primeiraDataPonto = pontoRepository.buscarPrimeiraData(empregoId)
        val ajustesEmprego = ajusteSaldoRepository.buscarPorEmprego(empregoId)
        val ultimoMarcadorZeramento = ajustesEmprego
            .filter { it.isMarcadorZeramento() && !it.data.isAfter(dataReferencia) }
            .maxWithOrNull(compareBy<AjusteSaldo> { it.data }.thenBy { it.criadoEm })

        val primeiraDataAjuste = ajustesEmprego
            .filterNot { it.isMarcadorZeramento() }
            .minOfOrNull { it.data }

        val dataInicioHistorico = ultimoMarcadorZeramento?.data ?: listOfNotNull(
            versao.dataInicio,
            primeiraDataPonto,
            primeiraDataAjuste
        ).minOrNull() ?: return 0

        if (dataReferencia.isBefore(dataInicioHistorico)) return 0

        Timber.d(
            "Banco histórico: emprego=%s data=%s inicioHistorico=%s",
            empregoId,
            dataReferencia,
            dataInicioHistorico
        )

        return calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = dataInicioHistorico,
            dataFim = dataReferencia
        ).bancoHoras.saldoTotalMinutos
    }

    /**
     * Série diária de "banco histórico" (mesma semântica de [calcularBancoHistoricoAteData]:
     * eventos de zeramento reiniciam o acumulado) para um intervalo, calculada em uma única
     * passada — o valor de cada dia bate exatamente com o que a Home mostra em "Banco" para
     * aquele dia, ao contrário de somar `saldoDia` a partir de um saldo inicial arbitrário.
     *
     * Usado pelos gráficos: chamar [calcularBancoHistoricoAteData] uma vez por dia do período
     * seria O(n²) (cada chamada reprocessa desde o último zeramento até aquele dia); aqui o
     * cálculo do início do histórico é feito uma única vez e o loop diário roda uma única vez.
     */
    suspend fun calcularSerieBancoHistoricoNoIntervalo(
        empregoId: Long,
        dataInicioIntervalo: LocalDate,
        dataFimIntervalo: LocalDate
    ): Map<LocalDate, Int> {
        val hoje = LocalDate.now()
        val dataFimCalculo = minOf(dataFimIntervalo, hoje)
        if (dataFimCalculo.isBefore(dataInicioIntervalo)) return emptyMap()

        val versao = versaoJornadaRepository.buscarVigente(empregoId) ?: return emptyMap()
        if (!versao.temBancoHoras) return emptyMap()

        val primeiraDataPonto = pontoRepository.buscarPrimeiraData(empregoId)
        val ajustesEmprego = ajusteSaldoRepository.buscarPorEmprego(empregoId)
        val ultimoMarcadorZeramento = ajustesEmprego
            .filter { it.isMarcadorZeramento() && !it.data.isAfter(dataInicioIntervalo) }
            .maxWithOrNull(compareBy<AjusteSaldo> { it.data }.thenBy { it.criadoEm })

        val primeiraDataAjuste = ajustesEmprego
            .filterNot { it.isMarcadorZeramento() }
            .minOfOrNull { it.data }

        val dataInicioHistorico = ultimoMarcadorZeramento?.data ?: listOfNotNull(
            versao.dataInicio,
            primeiraDataPonto,
            primeiraDataAjuste
        ).minOrNull() ?: return emptyMap()

        if (dataFimCalculo.isBefore(dataInicioHistorico)) return emptyMap()

        val pontos = pontoRepository.buscarPorEmpregoEPeriodo(
            empregoId,
            dataInicioHistorico,
            dataFimCalculo
        )
        val ajustesPeriodo =
            ajusteSaldoRepository.buscarPorPeriodo(empregoId, dataInicioHistorico, dataFimCalculo)
        val ausencias =
            ausenciaRepository.buscarPorPeriodo(empregoId, dataInicioHistorico, dataFimCalculo)
        val feriados = feriadoRepository.buscarPorPeriodo(dataInicioHistorico, dataFimCalculo)

        val serie = linkedMapOf<LocalDate, Int>()
        calcularBancoHorasInterno(
            empregoId = empregoId,
            pontos = pontos,
            ajustes = ajustesPeriodo,
            ausencias = ausencias,
            feriados = feriados,
            dataInicio = dataInicioHistorico,
            dataFim = dataFimCalculo,
            aplicarResets = false,
            serieSaldoPorDia = serie
        )

        return serie.filterKeys { !it.isBefore(dataInicioIntervalo) }
    }

suspend fun calcularCicloAteData(empregoId: Long, ateData: LocalDate): Int {
        val hoje = LocalDate.now()
        val dataReferencia = minOf(ateData, hoje)

    val ultimoZeramento = buscarUltimoMarcadorZeramentoAteData(empregoId, dataReferencia)
    val dataInicioCalculo = ultimoZeramento?.data ?: run {
            val versao = versaoJornadaRepository.buscarVigente(empregoId) ?: return 0
            if (!versao.temBancoHoras) return 0
            versao.dataInicioCicloBancoAtual ?: return 0
        }

        if (dataReferencia.isBefore(dataInicioCalculo)) return 0

        Timber.d(
            "Banco ciclo: emprego=%s ate=%s ultimoZeramento=%s inicioCalculo=%s",
            empregoId,
            dataReferencia,
            ultimoZeramento?.data,
            dataInicioCalculo
        )

        return calcularParaPeriodo(
            empregoId = empregoId,
            dataInicio = dataInicioCalculo,
            dataFim = dataReferencia
        ).bancoHoras.saldoTotalMinutos
    }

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
            val saldoBase = Duration.ZERO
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
            pontos,
            ajustes,
            ausencias,
            feriados,
            dataInicio,
            ateData
        )

        val saldoFinal = resultadoInterno.saldoTotal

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
        val pontos = pontoRepository.buscarPorEmpregoEPeriodo(empregoId, dataInicio, dataFim)
        return calcularBancoHorasInterno(
            empregoId,
            pontos,
            ajustes,
            ausencias,
            feriados,
            dataInicio,
            dataFim,
            aplicarResets = false
        )
            .copy(ultimoFechamento = null)
    }

    private suspend fun calcularBancoHorasInterno(
        empregoId: Long,
        pontos: List<Ponto>,
        ajustes: List<AjusteSaldo>,
        ausencias: List<Ausencia>,
        feriados: List<Feriado>,
        dataInicio: LocalDate,
        dataFim: LocalDate,
        aplicarResets: Boolean = true,
        serieSaldoPorDia: MutableMap<LocalDate, Int>? = null
    ): ResultadoBancoHoras {
        val versaoVigente = versaoJornadaRepository.buscarVigente(empregoId)
        val ajustesNoPeriodo = ajustes.filter { it.data in dataInicio..dataFim }
        val marcadoresZeramentoPorData = ajustesNoPeriodo
            .filter { it.isMarcadorZeramento() }
            .groupBy { it.data }
        val ajustesComValorPorData = ajustesNoPeriodo
            .filterNot { it.isMarcadorZeramento() }
            .groupBy { it.data }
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

        // Pre-carrega todos os dados necessários para construir ContextoJornadaDia em memória,
        // evitando N queries por dia no loop (era ~4 queries/dia, agora são 0).
        val pontosPorData = pontos.groupBy { it.data }
        val emprego = empregoRepository.buscarPorId(empregoId)
        val configuracaoEmprego =
            emprego?.let { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) }
        val versoesJornada = versaoJornadaRepository.buscarPorEmprego(empregoId)
            .sortedByDescending { it.dataInicio }
        val horariosPorVersaoId = versoesJornada.associate { versao ->
            versao.id to horarioDiaSemanaRepository.buscarPorVersaoJornada(versao.id)
        }

        var saldoTotal = Duration.ZERO
        var trabalhadoTotal = Duration.ZERO
        var esperadoTotal = Duration.ZERO
        var diasTrabalhados = 0
        var diasComAusencia = 0
        var diasUteisSemRegistro = 0
        var totalAbonosMinutos = 0

        var dataAtual = dataInicio
        // Nunca contabilizar saldo/ajustes/eventos de dias futuros, independente de o
        // chamador ter ou não pré-clampado `dataFim` a "hoje" (mesmo padrão já usado em
        // calcularCicloAteData/calcularBancoHistoricoAteData). `dataFim` retornado no
        // resultado permanece o originalmente solicitado, apenas o somatório é limitado.
        val dataFimCalculo = minOf(dataFim, LocalDate.now())
        while (dataAtual <= dataFimCalculo) {
            // Zeramento de saldo em limites de semana/período RH.
            // Aplicado apenas quando o período de cálculo pode cruzar múltiplos ciclos RH
            // (caminho `calcular`/`invoke`). No caminho `calcularParaPeriodo`, o período já é
            // delimitado pelo início do ciclo e não deve sofrer resets intermediários.
            if (aplicarResets && dataAtual > dataInicio && versaoVigente != null) {
                if (versaoVigente.zerarSaldoSemanal &&
                    dataAtual.dayOfWeek == versaoVigente.primeiroDiaSemana.javaDayOfWeek
                ) {
                    saldoTotal = Duration.ZERO
                }
                if (versaoVigente.zerarSaldoPeriodoRH &&
                    dataAtual.dayOfMonth == versaoVigente.diaInicioFechamentoRH.coerceIn(1, 28)
                ) {
                    saldoTotal = Duration.ZERO
                }
            }

            if (marcadoresZeramentoPorData[dataAtual].orEmpty().isNotEmpty()) {
                saldoTotal = Duration.ZERO
            }

            val ausenciasDoDia = ausenciasPorData[dataAtual] ?: emptyList()
            val feriadoDoDia = feriadosPorData[dataAtual]

            val contextoJornadaDia = if (emprego != null && configuracaoEmprego != null) {
                val versao = versoesJornada.firstOrNull { it.dataInicio <= dataAtual }
                if (versao != null) {
                    val diaSemana = DiaSemana.fromJavaDayOfWeek(dataAtual.dayOfWeek)
                    val horarioDia =
                        horariosPorVersaoId[versao.id]?.find { it.diaSemana == diaSemana }
                    val cargaHorarioDia =
                        if (horarioDia?.ativo == true) horarioDia.cargaHorariaMinutos else 0
                    val jornadaDoDia =
                        if (cargaHorarioDia > 0) cargaHorarioDia + versao.acrescimoMinutosDiasPontes else 0
                    ContextoJornadaDia(
                        empregoId = empregoId,
                        data = dataAtual,
                        diaSemana = diaSemana,
                        emprego = emprego,
                        configuracaoEmprego = configuracaoEmprego,
                        versaoJornada = versao,
                        horarioDiaSemana = horarioDia,
                        jornadaDoDiaMinutos = jornadaDoDia,
                        acrescimoDiasPontesMinutos = versao.acrescimoMinutosDiasPontes,
                        intervaloMinimoMinutos = versao.intervaloMinimoAlmocoMinutos,
                        toleranciaVoltaIntervaloMinutos = versao.toleranciaRetornoIntervaloMinutos,
                        turnoMaximoMinutos = versao.turnoMaximoMinutos,
                        jornadaMaximaDiariaMinutos = versao.jornadaMaximaDiariaMinutos,
                        intervaloMinimoInterjornadaMinutos = versao.intervaloMinimoInterjornadaMinutos,
                        excedenteJornadaNaoContabilizaBanco = versao.excedenteJornadaNaoContabilizaBanco,
                        toleranciaAplicadaPrimeiroIntervalo = versao.toleranciaAplicadaPrimeiroIntervalo,
                        modoLimiteExcedente = versao.modoLimiteExcedente,
                        noturnoInicioMin = versao.noturnoInicioMin,
                        noturnoFimMin = versao.noturnoFimMin,
                        horaNoturnaSegundos = versao.horaNoturnaSegundos,
                        entradaIdeal = horarioDia?.entradaIdeal,
                        saidaIntervaloIdeal = horarioDia?.saidaIntervaloIdeal,
                        voltaIntervaloIdeal = horarioDia?.voltaIntervaloIdeal,
                        saidaIdeal = horarioDia?.saidaIdeal
                    )
                } else null
            } else null

            val resumoCompleto = if (contextoJornadaDia != null) {
                obterResumoDiaCompletoUseCase.invokeComPrecarregados(
                    data = dataAtual,
                    pontos = pontosPorData[dataAtual] ?: emptyList(),
                    ausencias = ausenciasDoDia,
                    feriados = listOfNotNull(feriadoDoDia),
                    contextoJornadaDia = contextoJornadaDia
                )
            } else {
                obterResumoDiaCompletoUseCase(empregoId = empregoId, data = dataAtual)
            }

            // Ausências que impactam o saldo devem ser contabilizadas mesmo sem ponto.
            //
            // Exemplos:
            // - Falta injustificada / compensação: debitam integralmente.
            // - Declaração: abona parte da jornada e o restante deve impactar o banco.
            //
            // Dia útil passado sem ponto, ausência ou feriado segue sendo uma pendência
            // operacional, mas não entra como débito automático no banco até que o usuário
            // regularize ou justifique o dia (o `saldoDiaMinutos` do resumo já devolve 0 para
            // esse dia; este gate evita contabilizá-lo mesmo se o resumo vier de outra fonte).
            val isDiaUtilPassadoSemRegistroSemJustificativa =
                !dataAtual.isAfter(LocalDate.now()) &&
                        dataAtual.isBefore(LocalDate.now()) &&
                        resumoCompleto.cargaHorariaEfetivaMinutos > 0 &&
                        resumoCompleto.pontos.isEmpty() &&
                        feriadoDoDia == null &&
                        ausenciasDoDia.isEmpty()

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
            }
            if (isDiaUtilPassadoSemRegistroSemJustificativa) diasUteisSemRegistro++
            val ajustesDoDiaMinutos =
                ajustesComValorPorData[dataAtual].orEmpty().sumOf { it.minutos }
            if (ajustesDoDiaMinutos != 0) {
                saldoTotal = saldoTotal.plusMinutes(ajustesDoDiaMinutos.toLong())
            }

            serieSaldoPorDia?.set(dataAtual, saldoTotal.toMinutes().toInt())

            dataAtual = dataAtual.plusDays(1)
        }

        val totalAjustesMinutos = ajustesNoPeriodo
            .filterNot { it.isMarcadorZeramento() }
            .sumOf { it.minutos }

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
