// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/ObterResumoPeriodoCompletoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.AbrangenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.CalcularMetadataFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import java.time.LocalDate
import javax.inject.Inject

/**
 * Gera o resumo completo de um período carregando dados em lote.
 *
 * Mantém a integridade do cálculo porque cada dia ainda é montado por
 * ObterResumoDiaCompletoUseCase.invokeComDados(...), mas evita que cada data
 * busque pontos, ausências, feriados, versão e horários separadamente.
 */
class ObterResumoPeriodoCompletoUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val feriadoRepository: FeriadoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val empregoRepository: EmpregoRepository,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val calcularMetadataFeriasUseCase: CalcularMetadataFeriasUseCase,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase
) {

    suspend operator fun invoke(
        empregoId: Long,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): GerarResumoPeriodoUseCase.ResumoPeriodo {
        if (dataFim.isBefore(dataInicio)) {
            throw FalhaDominio(TextoRelatorio.ERRO_DATA_FINAL_ANTERIOR.texto())
        }

        val emprego = empregoRepository.buscarPorId(empregoId)
            ?: throw IllegalStateException(textoTecnico("Emprego não encontrado para id=$empregoId."))

        val configuracao = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
            ?: throw IllegalStateException(textoTecnico("Configuração não encontrada para empregoId=$empregoId."))

        val pontosPorData = pontoRepository
            .buscarPorEmpregoEPeriodo(empregoId, dataInicio, dataFim)
            .groupBy { it.data }

        val ausenciasPeriodo = ausenciaRepository
            .buscarPorPeriodo(empregoId, dataInicio, dataFim)
            .filter { it.ativo }

        val feriadosPeriodo = feriadoRepository
            .buscarPorPeriodo(dataInicio, dataFim)
            .filter { it.ativo }

        val ajustesPorData = ajusteSaldoRepository
            .buscarPorPeriodo(empregoId, dataInicio, dataFim)
            .groupBy { it.data }
            .mapValues { (_, ajustes) -> ajustes.sumOf { it.minutos } }

        val versoes = versaoJornadaRepository
            .buscarPorEmprego(empregoId)
            .sortedBy { it.dataInicio }

        if (versoes.isEmpty()) {
            throw IllegalStateException(textoTecnico("Versão de jornada não encontrada para empregoId=$empregoId."))
        }

        val horariosPorVersao = carregarHorariosPorVersao(versoes)

        val resumos =
            mutableListOf<br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto>()

        var dataAtual = dataInicio
        while (!dataAtual.isAfter(dataFim)) {
            val versao = versaoAplicavel(
                versoes = versoes,
                data = dataAtual,
                empregoId = empregoId
            )

            val diaSemana = DiaSemana.fromJavaDayOfWeek(dataAtual.dayOfWeek)
            val horarioDia = horariosPorVersao[versao.id]?.get(diaSemana)

            val contexto = montarContexto(
                empregoId = empregoId,
                data = dataAtual,
                diaSemana = diaSemana,
                emprego = emprego,
                configuracao = configuracao,
                versao = versao,
                horarioDia = horarioDia
            )

            val ausenciasDoDia = ausenciasPeriodo.filter { ausencia ->
                ausencia.dataInicio <= dataAtual && ausencia.dataFim >= dataAtual
            }

            val feriadosDoDia = feriadosPeriodo.filter { feriado ->
                feriado.ocorreEm(dataAtual) && feriado.aplicaAoEmprego(empregoId)
            }

            val metadataFerias = ausenciasDoDia
                .firstOrNull { it.tipo == TipoAusencia.Ferias }
                ?.let { calcularMetadataFeriasUseCase(it, dataAtual) }

            resumos.add(
                obterResumoDiaCompletoUseCase.invokeComDados(
                    data = dataAtual,
                    pontos = pontosPorData[dataAtual].orEmpty(),
                    ausencias = ausenciasDoDia,
                    feriados = feriadosDoDia,
                    contextoJornadaDia = contexto,
                    metadataFerias = metadataFerias
                )
            )

            dataAtual = dataAtual.plusDays(1)
        }

        return GerarResumoPeriodoUseCase.calcular(
            dataInicio = dataInicio,
            dataFim = dataFim,
            resumos = resumos,
            ajustes = ajustesPorData
        )
    }

    private suspend fun carregarHorariosPorVersao(
        versoes: List<VersaoJornada>
    ): Map<Long, Map<DiaSemana, HorarioDiaSemana>> {
        return versoes.associate { versao ->
            versao.id to horarioDiaSemanaRepository
                .buscarPorVersaoJornada(versao.id)
                .associateBy { it.diaSemana }
        }
    }

    private fun versaoAplicavel(
        versoes: List<VersaoJornada>,
        data: LocalDate,
        empregoId: Long
    ): VersaoJornada {
        return versoes
            .filter { versao ->
                versao.empregoId == empregoId &&
                        !data.isBefore(versao.dataInicio) &&
                        (versao.dataFim == null || !data.isAfter(versao.dataFim))
            }
            .maxByOrNull { it.dataInicio }
            ?: throw IllegalStateException(
                textoTecnico("Versão de jornada não encontrada para empregoId=$empregoId em $data.")
            )
    }

    private fun montarContexto(
        empregoId: Long,
        data: LocalDate,
        diaSemana: DiaSemana,
        emprego: br.com.tlmacedo.meuponto.domain.model.Emprego,
        configuracao: br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego,
        versao: VersaoJornada,
        horarioDia: HorarioDiaSemana?
    ): ContextoJornadaDia {
        if (versao.empregoId != empregoId) {
            throw IllegalStateException(
                textoTecnico("A versão de jornada encontrada pertence a outro emprego. esperado=$empregoId, atual=${versao.empregoId}")
            )
        }

        if (horarioDia != null && horarioDia.versaoJornadaId != versao.id) {
            throw IllegalStateException(
                textoTecnico("O horário do dia pertence a outra versão. esperado=${versao.id}, atual=${horarioDia.versaoJornadaId}")
            )
        }

        val cargaHorarioDia = if (horarioDia?.ativo == true) {
            horarioDia.cargaHorariaMinutos
        } else {
            0
        }

        val jornadaDoDia = if (cargaHorarioDia > 0) {
            cargaHorarioDia + versao.acrescimoMinutosDiasPontes
        } else {
            0
        }

        return ContextoJornadaDia(
            empregoId = empregoId,
            data = data,
            diaSemana = diaSemana,

            emprego = emprego,
            configuracaoEmprego = configuracao,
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
    }

    private fun Feriado.aplicaAoEmprego(empregoId: Long): Boolean {
        return when (abrangencia) {
            AbrangenciaFeriado.GLOBAL -> true
            AbrangenciaFeriado.EMPREGO_ESPECIFICO -> this.empregoId == empregoId
        }
    }
}
