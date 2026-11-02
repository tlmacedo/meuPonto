// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/ListarPendenciasPontoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.JustificativaDia
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.pendencias.ContextoDiaSemRegistro
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.jornada.construirContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import timber.log.Timber
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * Lista todas as pendências de ponto em um período, agrupadas pela nova classificação de produto.
 *
 * @author Thiago
 * @since 13.0.0
 */
class ListarPendenciasPontoUseCase @Inject constructor(
    private val validarIntegridadeDia: ValidarIntegridadeDiaUseCase,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val justificativaDiaRepository: JustificativaDiaRepository,
    private val pontoRepository: PontoRepository
) {
    data class ResultadoPendencias(
        val bloqueados: List<PendenciaDia>,
        val pendentes: List<PendenciaDia>,
        val informativos: List<PendenciaDia>,
        val emAndamento: List<PendenciaDia>,
        val normais: List<PendenciaDia>
    ) {
        val total: Int get() = bloqueados.size + pendentes.size + informativos.size + emAndamento.size
        val temPendencias: Boolean get() = total > 0
    }

    suspend operator fun invoke(
        empregoId: Long,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): ResultadoPendencias {
        // 1ª batida e justificativas do período são carregadas uma única vez, fora do laço.
        val primeiraBatida = pontoRepository.buscarPrimeiraData(empregoId)
        val justificativas = justificativaDiaRepository
            .listarPorPeriodo(empregoId, dataInicio, dataFim)
            .associateBy { it.data }

        val pendencias = mutableListOf<PendenciaDia>()
        var data = dataInicio
        while (!data.isAfter(dataFim)) {
            val contexto = ContextoDiaSemRegistro(primeiraBatida, justificativas[data])
            validarIntegridadeDia.invokeComContexto(empregoId, data, contexto)?.let { pendencias.add(it) }
            data = data.plusDays(1)
        }

        return agrupar(pendencias)
    }

    /**
     * Versão em lote: pré-carrega configuração/versões de jornada/horários uma única vez
     * e usa a overload de ValidarIntegridadeDiaUseCase que não faz I/O por dia, evitando
     * centenas/milhares de queries Room sequenciais em períodos longos (ex.: índice de
     * busca da Home, que varre todo o histórico do vínculo).
     */
    suspend fun invokeComPrecarregados(
        empregoId: Long,
        emprego: Emprego,
        dataInicio: LocalDate,
        dataFim: LocalDate,
        pontos: List<Ponto>,
        ausencias: List<Ausencia>,
        feriados: List<Feriado>
    ): ResultadoPendencias {
        val inicioMs = System.currentTimeMillis()
        Timber.i(
            "evento=listar_pendencias_batch_inicio func=invokeComPrecarregados empregoId=%d dias=%d",
            empregoId,
            ChronoUnit.DAYS.between(dataInicio, dataFim) + 1
        )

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

        val configuracaoEmprego = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)

        // 1ª batida e justificativas do período: uma consulta cada, fora do laço.
        val primeiraBatida = pontoRepository.buscarPrimeiraData(empregoId)
        val justificativasPorData: Map<LocalDate, JustificativaDia> = justificativaDiaRepository
            .listarPorPeriodo(empregoId, dataInicio, dataFim)
            .associateBy { it.data }

        val todasVersoesJornada = versaoJornadaRepository.buscarPorEmprego(empregoId)
            .sortedByDescending { it.dataInicio }
        val horariosPorVersao = todasVersoesJornada.associate { versao ->
            versao.id to horarioDiaSemanaRepository.buscarPorVersaoJornada(versao.id)
                .associateBy { it.diaSemana }
        }

        val pendencias = mutableListOf<PendenciaDia>()
        var dataAtual = dataInicio
        while (!dataAtual.isAfter(dataFim)) {
            val pontosNoDia = pontosPorDia[dataAtual] ?: emptyList()
            val ausenciasDoDia = ausenciasPorData[dataAtual] ?: emptyList()
            val feriadosDoDia = feriadosPorData[dataAtual]?.let { listOf(it) } ?: emptyList()

            val diaSemana = DiaSemana.fromJavaDayOfWeek(dataAtual.dayOfWeek)
            val versaoJornada = todasVersoesJornada.firstOrNull { it.dataInicio <= dataAtual }
            val horarioDia = versaoJornada?.let { horariosPorVersao[it.id]?.get(diaSemana) }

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

            validarIntegridadeDia(
                resumoCompleto,
                configuracaoEmprego,
                pontosAnteriores,
                ContextoDiaSemRegistro(primeiraBatida, justificativasPorData[dataAtual])
            )
                ?.let { pendencias.add(it) }

            dataAtual = dataAtual.plusDays(1)
        }

        Timber.i(
            "evento=listar_pendencias_batch_fim func=invokeComPrecarregados empregoId=%d duracaoMs=%d pendencias=%d",
            empregoId,
            System.currentTimeMillis() - inicioMs,
            pendencias.size
        )

        return agrupar(pendencias)
    }

    private fun agrupar(pendencias: List<PendenciaDia>): ResultadoPendencias {
        return ResultadoPendencias(
            bloqueados = pendencias
                .filter { it.status == StatusDiaPonto.BLOQUEADO }
                .sortedByDescending { it.data },
            pendentes = pendencias
                .filter { it.status == StatusDiaPonto.PENDENTE_JUSTIFICATIVA }
                .sortedByDescending { it.data },
            informativos = pendencias
                .filter { it.status == StatusDiaPonto.INFO }
                .sortedByDescending { it.data },
            emAndamento = pendencias
                .filter { it.status == StatusDiaPonto.EM_ANDAMENTO }
                .sortedByDescending { it.data },
            normais = pendencias
                .filter { it.status == StatusDiaPonto.NORMAL }
                .sortedByDescending { it.data }
        )
    }
}
