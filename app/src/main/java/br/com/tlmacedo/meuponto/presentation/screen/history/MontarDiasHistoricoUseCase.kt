// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/MontarDiasHistoricoUseCase.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.pendencias.ContextoDiaSemRegistro
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.jornada.construirContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ValidarIntegridadeDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import java.time.LocalDate
import javax.inject.Inject

/**
 * Monta, dia a dia, a lista de [InfoDiaHistorico] de um período — combinando pontos,
 * ausências, feriados e ajustes de saldo. Extraído do antigo método privado
 * `HistoryViewModel.processarDadosPeriodos` para ser reaproveitado; o único consumidor atual é o Histórico.
 */
class MontarDiasHistoricoUseCase @Inject constructor(
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val validarIntegridadeDiaUseCase: ValidarIntegridadeDiaUseCase,
    private val pontoRepository: PontoRepository,
    private val justificativaDiaRepository: JustificativaDiaRepository
) {
    private data class VersaoCache(
        val versao: br.com.tlmacedo.meuponto.domain.model.VersaoJornada,
        val horariosPorDia: Map<DiaSemana, br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana>
    )

    suspend operator fun invoke(
        empregoId: Long,
        emprego: Emprego,
        configuracaoEmprego: ConfiguracaoEmprego?,
        dataInicio: LocalDate,
        dataFim: LocalDate,
        periodosSelecionados: List<PeriodoHistorico>,
        pontos: List<Ponto>,
        ausencias: List<Ausencia>,
        feriados: List<Feriado>,
        ajustes: List<AjusteSaldo>,
        saldoInicialPeriodo: Int,
        saldoInicialCalendario: Int = saldoInicialPeriodo
    ): ResultadoDiasHistorico {
        val hoje = LocalDate.now()
        val pontosPorDia = pontos.groupBy { it.data }

        val feriadosPorData = mutableMapOf<LocalDate, Feriado>()
        val anosNoPeriodo = (dataInicio.year..dataFim.year).toList()
        for (feriado in feriados.filter { it.ativo }) {
            for (ano in anosNoPeriodo) {
                feriado.getDataParaAno(ano)?.let { data ->
                    if (data in dataInicio..dataFim) {
                        feriadosPorData[data] = feriado
                    }
                }
            }
        }

        val ausenciasPorData = mutableMapOf<LocalDate, MutableList<Ausencia>>()
        for (ausencia in ausencias.filter { it.ativo && it.dataInicio <= dataFim && it.dataFim >= dataInicio }) {
            var data = maxOf(ausencia.dataInicio, dataInicio)
            while (data <= minOf(ausencia.dataFim, dataFim)) {
                ausenciasPorData.getOrPut(data) { mutableListOf() }.add(ausencia)
                data = data.plusDays(1)
            }
        }

        val ajustesPorData = ajustes.filter { it.data in dataInicio..minOf(dataFim, hoje) }
            .groupBy { it.data }
            .mapValues { (_, list) -> list.sumOf { it.minutos } }

        // Pre-carrega todas as versões e seus horários antes do loop,
        // eliminando a query por-dia em buscarPorEmpregoEData.
        val todasVersoesJornada = versaoJornadaRepository.buscarPorEmprego(empregoId)
            .sortedByDescending { it.dataInicio }
        val versaoCache = todasVersoesJornada.associate { versao ->
            versao.id to VersaoCache(
                versao,
                horarioDiaSemanaRepository.buscarPorVersaoJornada(versao.id)
                    .associateBy { it.diaSemana }
            )
        }.toMutableMap()

        // Contexto de "dia sem registro": uma busca de cada por montagem (sem N+1 no laço).
        val primeiraBatida = pontoRepository.buscarPrimeiraData(empregoId)
        val justificativasPorData = justificativaDiaRepository
            .listarPorPeriodo(empregoId, dataInicio, dataFim)
            .associateBy { it.data }

        val resumosDiaCompletoParaAgregacao =
            mutableListOf<br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto>()
        val diasHistorico = mutableListOf<InfoDiaHistorico>()
        val saldosAcumulados = mutableMapOf<LocalDate, Int>()
        // Inicia com o banco até a véspera do calendário (não do período RH),
        // para que cada dia acumule exatamente um saldo e sem double-counting.
        var saldoAcumulado = saldoInicialCalendario

        var dataAtual = dataInicio
        while (dataAtual <= dataFim) {
            val isFuturo = dataAtual.isAfter(hoje)
            val isInAnySelectedPeriod =
                periodosSelecionados.any { dataAtual >= it.dataInicio && dataAtual <= it.dataFim }

            val pontosNoDia =
                if (isFuturo) emptyList() else (pontosPorDia[dataAtual] ?: emptyList())
            val ausenciasDoDia = ausenciasPorData[dataAtual] ?: emptyList()
            val feriadosDoDia = feriadosPorData[dataAtual]?.let { listOf(it) } ?: emptyList()

            val diaSemana = DiaSemana.fromJavaDayOfWeek(dataAtual.dayOfWeek)
            val versaoJornada = todasVersoesJornada.firstOrNull { it.dataInicio <= dataAtual }

            val horarioDia = if (versaoJornada != null) {
                versaoCache[versaoJornada.id]?.horariosPorDia?.get(diaSemana)
            } else {
                null
            }

            // Otimização: usa dados já carregados no combine flow, evitando
            // consultas individuais ao banco por dia (pontos, ausências, feriados e contexto).
            val resumoCompleto = if (versaoJornada != null && configuracaoEmprego != null) {
                val contexto = construirContextoJornadaDia(
                    empregoId = empregoId,
                    emprego = emprego,
                    configuracao = configuracaoEmprego,
                    versaoJornada = versaoJornada,
                    horarioDia = horarioDia,
                    data = dataAtual,
                    diaSemana = diaSemana
                )
                obterResumoDiaCompletoUseCase.invokeComPrecarregados(
                    data = dataAtual,
                    pontos = pontosNoDia,
                    ausencias = ausenciasDoDia,
                    feriados = feriadosDoDia,
                    contextoJornadaDia = contexto
                )
            } else {
                val cargaBasePadrao = versaoJornada?.cargaHorariaDiariaMinutos ?: 480
                val acrescimoPontes = versaoJornada?.acrescimoMinutosDiasPontes ?: 0
                val toleranciaGlobal = versaoJornada?.toleranciaRetornoIntervaloMinutos ?: 0
                obterResumoDiaCompletoUseCase.invokeComDados(
                    data = dataAtual,
                    pontos = pontosNoDia,
                    ausencias = ausenciasDoDia,
                    feriados = feriadosDoDia,
                    horarioDia = horarioDia,
                    cargaHorariaBasePadrao = cargaBasePadrao,
                    acrescimoPontes = acrescimoPontes,
                    toleranciaIntervaloGlobal = toleranciaGlobal
                )
            }

            val pontosAnteriores = if (resumoCompleto.pontos.isNotEmpty()) {
                pontosPorDia[dataAtual.minusDays(1)] ?: emptyList()
            } else emptyList()
            val pendenciaDia = validarIntegridadeDiaUseCase(
                resumo = resumoCompleto,
                configuracaoEmprego = configuracaoEmprego,
                pontosAnteriores = pontosAnteriores,
                contextoSemRegistro = ContextoDiaSemRegistro(
                    primeiraBatida = primeiraBatida,
                    justificativa = justificativasPorData[dataAtual]
                )
            )
            val infoDia = InfoDiaHistorico(
                resumoCompleto = resumoCompleto,
                pendenciaDia = pendenciaDia
            )
            diasHistorico.add(infoDia)

            if (isInAnySelectedPeriod) {
                resumosDiaCompletoParaAgregacao.add(resumoCompleto)
            }

            if (!isFuturo) {
                // Performance:
                // O saldo inicial do período já vem do CalcularBancoHorasUseCase,
                // que é a fonte confiável até a véspera/início do período.
                // A partir dele, acumulamos os ResumoDiaCompleto do próprio período
                // em uma passada, evitando calcularAteData(...) para cada dia.
                saldoAcumulado += resumoCompleto.saldoDiaMinutos
                saldoAcumulado += ajustesPorData[dataAtual] ?: 0
            }

            saldosAcumulados[dataAtual] = saldoAcumulado
            dataAtual = dataAtual.plusDays(1)
        }

        // Utiliza o cálculo centralizado no UseCase para garantir paridade
        val domainResumo = GerarResumoPeriodoUseCase.calcular(
            dataInicio = dataInicio,
            dataFim = dataFim,
            resumos = resumosDiaCompletoParaAgregacao,
            ajustes = ajustesPorData
        )

        val resumoPeriodo = ResumoPeriodo(
            totalMinutosTrabalhados = domainResumo.totalTrabalhadoMinutos,
            saldoPeriodoMinutos = domainResumo.saldoPeriodoMinutos,
            diasCompletos = domainResumo.diasCompletos,
            diasIncompletos = domainResumo.diasIncompletos,
            diasComProblemas = domainResumo.diasComProblemas,
            diasUteis = domainResumo.diasUteis,
            totalHorasUteisMinutos = domainResumo.totalHorasUteisMinutos,
            diasTrabalhados = domainResumo.diasTrabalhados,
            diasAusenciaTotal = domainResumo.diasAusenciaTotal,
            quantidadeFaltas = domainResumo.quantidadeFaltas,
            totalMinutosAusenciaAbonada = domainResumo.totalMinutosAusenciaAbonada,
            totalMinutosAusenciaNaoAbonada = domainResumo.totalMinutosAusenciaNaoAbonada,
            totalMinutosAtestado = domainResumo.totalMinutosAtestado,
            totalMinutosFaltaJustificada = domainResumo.totalMinutosFaltaJustificada,
            totalMinutosDayOff = domainResumo.totalMinutosDayOff,
            diasDescansoTotal = domainResumo.diasDescansoTotal,
            quantidadeFerias = domainResumo.quantidadeFerias,
            quantidadeFeriados = domainResumo.quantidadeFeriados,
            diasFolgasSemanaisTotal = domainResumo.diasFolgasSemanaisTotal,
            diasDescanso = domainResumo.diasDescanso,
            diasFeriado = domainResumo.diasFeriado,
            diasFerias = domainResumo.diasFerias,
            diasFolga = domainResumo.diasFolga,
            diasFolgaDayOff = domainResumo.diasFolgaDayOff,
            diasFolgaCompensacao = domainResumo.diasFolgaCompensacao,
            diasAtestado = domainResumo.diasAtestado,
            diasFaltaJustificada = domainResumo.diasFaltaJustificada,
            diasFaltaInjustificada = domainResumo.diasFaltaInjustificada,
            diasFaltas = domainResumo.diasFaltas,
            diasFeriasFeriadosDescanso = domainResumo.diasFeriasFeriadosDescanso,
            totalMinutosAbonados = domainResumo.totalAbonadoMinutos,
            totalMinutosTolerancia = domainResumo.totalMinutosTolerancia,
            totalMinutosDeclaracoesAtestadosFaltas = domainResumo.totalMinutosAusenciaAbonada + domainResumo.totalMinutosDeclaracoes,
            totalDiasPeriodo = domainResumo.totalDiasCorridos,
            totalAjustesMinutos = domainResumo.totalAjustesMinutos,
            quantidadeDeclaracoes = domainResumo.quantidadeDeclaracoes,
            totalMinutosDeclaracoes = domainResumo.totalMinutosDeclaracoes,
            quantidadeAtestados = domainResumo.quantidadeAtestados,
            nomesFeriados = domainResumo.nomesFeriados,
            eventosSaldo = ajustes
                .filter { ajuste ->
                    !ajuste.data.isAfter(hoje) &&
                            periodosSelecionados.any { periodo ->
                                ajuste.data in periodo.dataInicio..periodo.dataFim
                            }
                }
                .sortedWith(compareBy<AjusteSaldo> { it.data }.thenBy { it.criadoEm }),
            diasDescansoFuturo = domainResumo.diasDescansoFuturo,
            diasFeriadoFuturo = domainResumo.diasFeriadoFuturo,
            diasFeriasFuturo = domainResumo.diasFeriasFuturo,
            diasFolgaFuturo = domainResumo.diasFolgaFuturo,
            diasFuturos = domainResumo.diasFuturos
        )

        return ResultadoDiasHistorico(
            diasHistorico = diasHistorico.sortedByDescending { it.data },
            saldosAcumulados = saldosAcumulados,
            resumoPeriodo = resumoPeriodo,
            todasAusencias = ausencias,
            todosFeriados = feriados
        )
    }
}

data class ResultadoDiasHistorico(
    val diasHistorico: List<InfoDiaHistorico>,
    val saldosAcumulados: Map<LocalDate, Int>,
    val resumoPeriodo: ResumoPeriodo,
    val todasAusencias: List<Ausencia>,
    val todosFeriados: List<Feriado>
)
