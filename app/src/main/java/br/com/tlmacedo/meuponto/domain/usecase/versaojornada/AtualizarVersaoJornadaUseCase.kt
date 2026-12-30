// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/versaojornada/AtualizarVersaoJornadaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.versaojornada

import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import br.com.tlmacedo.meuponto.domain.model.LimitesSimulacao
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.jornada.TextoJornada
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * UseCase para atualizar uma versão de jornada existente.
 *
 * Responsabilidades:
 * - Validar dados de entrada
 * - Verificar sobreposição de datas (excluindo a própria versão)
 * - Gerenciar vigência
 *
 * @author Thiago
 * @since 4.0.0
 */
class AtualizarVersaoJornadaUseCase @Inject constructor(
    private val versaoJornadaRepository: VersaoJornadaRepository
) {
    /**
     * Atualiza uma versão de jornada existente.
     *
     * @param params Parâmetros para atualização
     * @return Result com a versão atualizada ou erro
     */
    suspend operator fun invoke(params: Params): Result<VersaoJornada> {
        // Nulo preserva o valor armazenado; informado tem de estar na faixa (falha antes de tocar no banco).
        LimitesSimulacao.validar(params.divisorHoraMensal, params.adicionalHoraExtraPercentual, params.adicionalNoturnoPercentual)
            ?.let { return it.comoFalha() }
        return try {
            // 1. Buscar versão existente
            val versaoExistente = versaoJornadaRepository.buscarPorId(params.versaoId)
                ?: return TextoJornada.VERSAO_NAO_ENCONTRADA.texto().comoFalha()

            // 2. Buscar outras versões do mesmo emprego
            val outrasVersoes = versaoJornadaRepository
                .buscarPorEmprego(versaoExistente.empregoId)
                .filter { it.id != params.versaoId }

            // 3. Validar sobreposição de datas
            val sobreposicao = verificarSobreposicao(
                dataInicio = params.dataInicio,
                dataFim = params.dataFim,
                versoesExistentes = outrasVersoes,
                versaoIdIgnorar = params.versaoId
            )
            if (sobreposicao != null) {
                return falhaDeSobreposicao(sobreposicao)
            }

            // 4. Se está sendo definida como vigente, desativar outras
            if (params.vigente && !versaoExistente.vigente) {
                outrasVersoes
                    .filter { it.vigente }
                    .forEach { versao ->
                        versaoJornadaRepository.atualizar(
                            versao.copy(
                                vigente = false,
                                dataFim = params.dataInicio.minusDays(1),
                                atualizadoEm = LocalDateTime.now()
                            )
                        )
                    }
            }

            // 5. Atualizar a versão
            val versaoAtualizada = versaoExistente.copy(
                dataInicio = params.dataInicio,
                dataFim = params.dataFim,
                descricao = params.descricao?.ifBlank { null },
                vigente = params.vigente,
                jornadaMaximaDiariaMinutos = params.jornadaMaximaDiariaMinutos,
                intervaloMinimoInterjornadaMinutos = params.intervaloMinimoInterjornadaMinutos,
                intervaloMinimoAlmocoMinutos = params.intervaloMinimoAlmocoMinutos,
                intervaloMinimoDescansoMinutos = params.intervaloMinimoDescansoMinutos,
                toleranciaRetornoIntervaloMinutos = params.toleranciaRetornoIntervaloMinutos,
                excedenteJornadaNaoContabilizaBanco = params.excedenteJornadaNaoContabilizaBanco,
                toleranciaAplicadaPrimeiroIntervalo = params.toleranciaAplicadaPrimeiroIntervalo,
                // Nulo = mantém o valor atual da versão (telas antigas não conhecem estes campos)
                modoLimiteExcedente = params.modoLimiteExcedente ?: versaoExistente.modoLimiteExcedente,
                noturnoInicioMin = params.noturnoInicioMin ?: versaoExistente.noturnoInicioMin,
                noturnoFimMin = params.noturnoFimMin ?: versaoExistente.noturnoFimMin,
                horaNoturnaSegundos = params.horaNoturnaSegundos ?: versaoExistente.horaNoturnaSegundos,
                divisorHoraMensal = params.divisorHoraMensal ?: versaoExistente.divisorHoraMensal,
                adicionalHoraExtraPercentual = params.adicionalHoraExtraPercentual
                    ?: versaoExistente.adicionalHoraExtraPercentual,
                adicionalNoturnoPercentual = params.adicionalNoturnoPercentual
                    ?: versaoExistente.adicionalNoturnoPercentual,
                turnoMaximoMinutos = params.turnoMaximoMinutos,

                // Carga horária
                cargaHorariaDiariaMinutos = params.cargaHorariaDiariaMinutos,
                acrescimoMinutosDiasPontes = params.acrescimoMinutosDiasPontes,
                cargaHorariaSemanalMinutos = params.cargaHorariaSemanalMinutos,

                // Período/Saldo
                primeiroDiaSemana = params.primeiroDiaSemana,
                diaInicioFechamentoRH = params.diaInicioFechamentoRH,
                zerarSaldoSemanal = params.zerarSaldoSemanal,
                zerarSaldoPeriodoRH = params.zerarSaldoPeriodoRH,
                ocultarSaldoTotal = params.ocultarSaldoTotal,

                // Banco de Horas
                bancoHorasHabilitado = params.bancoHorasHabilitado,
                periodoBancoDias = params.periodoBancoDias,
                periodoBancoSemanas = params.periodoBancoSemanas,
                periodoBancoMeses = params.periodoBancoMeses,
                periodoBancoAnos = params.periodoBancoAnos,
                dataInicioCicloBancoAtual = params.dataInicioCicloBancoAtual,
                diasUteisLembreteFechamento = params.diasUteisLembreteFechamento,
                habilitarSugestaoAjuste = params.habilitarSugestaoAjuste,
                zerarBancoAntesPeriodo = params.zerarBancoAntesPeriodo,

                // Validação
                exigeJustificativaInconsistencia = params.exigeJustificativaInconsistencia,

                atualizadoEm = LocalDateTime.now()
            )

            versaoJornadaRepository.atualizar(versaoAtualizada)

            Timber.i("Versão de jornada atualizada: ${params.versaoId}")
            Result.success(versaoAtualizada)

        } catch (e: Exception) {
            Timber.e(e, "Erro ao atualizar versão de jornada")
            Result.failure(FalhaDominio(e.textoDeErroInterno(), e))
        }
    }

    /**
     * Parâmetros para atualização de versão de jornada.
     */
    data class Params(
        val versaoId: Long,
        val dataInicio: LocalDate,
        val dataFim: LocalDate? = null,
        val descricao: String? = null,
        val vigente: Boolean = true,
        val jornadaMaximaDiariaMinutos: Int = 600,
        val intervaloMinimoInterjornadaMinutos: Int = 660,
        val intervaloMinimoAlmocoMinutos: Int = 60,
        val intervaloMinimoDescansoMinutos: Int = 15,
        val toleranciaRetornoIntervaloMinutos: Int = 5,
        val excedenteJornadaNaoContabilizaBanco: Boolean = false,
        val toleranciaAplicadaPrimeiroIntervalo: Boolean = true,
        /** CHM-20261130-3F748AF8: nulo mantém o valor atual da versão. */
        val modoLimiteExcedente: ModoLimiteExcedente? = null,
        val noturnoInicioMin: Int? = null,
        val noturnoFimMin: Int? = null,
        val horaNoturnaSegundos: Int? = null,
        val divisorHoraMensal: Int? = null,
        val adicionalHoraExtraPercentual: Int? = null,
        val adicionalNoturnoPercentual: Int? = null,
        val turnoMaximoMinutos: Int = 360,

        // Carga horária
        val cargaHorariaDiariaMinutos: Int = 480,
        val acrescimoMinutosDiasPontes: Int = 12,
        val cargaHorariaSemanalMinutos: Int = 2460,

        // Período/Saldo
        val primeiroDiaSemana: br.com.tlmacedo.meuponto.domain.model.DiaSemana = br.com.tlmacedo.meuponto.domain.model.DiaSemana.SEGUNDA,
        val diaInicioFechamentoRH: Int = 1,
        val zerarSaldoSemanal: Boolean = false,
        val zerarSaldoPeriodoRH: Boolean = false,
        val ocultarSaldoTotal: Boolean = false,

        // Banco de Horas
        val bancoHorasHabilitado: Boolean = false,
        val periodoBancoDias: Int = 0,
        val periodoBancoSemanas: Int = 0,
        val periodoBancoMeses: Int = 0,
        val periodoBancoAnos: Int = 0,
        val dataInicioCicloBancoAtual: LocalDate? = null,
        val diasUteisLembreteFechamento: Int = 3,
        val habilitarSugestaoAjuste: Boolean = false,
        val zerarBancoAntesPeriodo: Boolean = false,

        // Validação
        val exigeJustificativaInconsistencia: Boolean = false
    )
}
