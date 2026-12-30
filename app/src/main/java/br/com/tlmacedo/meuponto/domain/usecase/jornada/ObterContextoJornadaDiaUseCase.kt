// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/jornada/ObterContextoJornadaDiaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.jornada

import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.time.LocalDate
import javax.inject.Inject

/**
 * Caso de uso responsável por consolidar todas as regras e configurações aplicáveis
 * a um emprego em uma data específica.
 *
 * Este UseCase é fundamental para garantir que cálculos retroativos usem as regras
 * vigentes na época (via versionamento de jornada) e que as configurações de
 * tolerância, carga horária e intervalos estejam corretas para o dia da semana.
 *
 * @author Thiago
 * @since 8.0.0
 */
class ObterContextoJornadaDiaUseCase @Inject constructor(
    private val empregoRepository: EmpregoRepository,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository
) {

    sealed class Resultado {
        data class Sucesso(
            val contexto: ContextoJornadaDia
        ) : Resultado()

        data class EmpregoNaoEncontrado(
            val empregoId: Long
        ) : Resultado()

        data class ConfiguracaoNaoEncontrada(
            val empregoId: Long
        ) : Resultado()

        data class VersaoNaoEncontrada(
            val empregoId: Long,
            val data: LocalDate
        ) : Resultado()

        data class Erro(
            val mensagem: String
        ) : Resultado()
    }

    suspend operator fun invoke(
        empregoId: Long,
        data: LocalDate
    ): Resultado {
        return try {
            val emprego = empregoRepository.buscarPorId(empregoId)
                ?: return Resultado.EmpregoNaoEncontrado(empregoId)

            val configuracao = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
                ?: return Resultado.ConfiguracaoNaoEncontrada(empregoId)

            val versao = versaoJornadaRepository.buscarPorEmpregoEData(
                empregoId = empregoId,
                data = data
            ) ?: versaoJornadaRepository.listarPorEmprego(empregoId).lastOrNull()
            ?: return Resultado.VersaoNaoEncontrada(
                empregoId = empregoId,
                data = data
            )

            if (versao.empregoId != empregoId) {
                return Resultado.Erro(
                    mensagem = textoTecnico("A versão de jornada encontrada pertence a outro emprego. esperado=$empregoId, atual=${versao.empregoId}")
                )
            }

            val diaSemana = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek)

            val horarioDia = horarioDiaSemanaRepository.buscarPorVersaoEDia(
                versaoId = versao.id,
                diaSemana = diaSemana
            )

            if (horarioDia != null && horarioDia.versaoJornadaId != versao.id) {
                return Resultado.Erro(
                    mensagem = textoTecnico("O horário do dia pertence a outra versão. esperado=${versao.id}, atual=${horarioDia.versaoJornadaId}")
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

            Resultado.Sucesso(
                ContextoJornadaDia(
                    empregoId = empregoId,
                    data = data,
                    diaSemana = diaSemana,

                    emprego = emprego,
                    configuracaoEmprego = configuracao,
                    versaoJornada = versao,
                    horarioDiaSemana = horarioDia,

                    jornadaDoDiaMinutos = jornadaDoDia,
                    acrescimoDiasPontesMinutos = versao.acrescimoMinutosDiasPontes,

                    // Fonte de verdade das regras globais do dia.
                    //
                    // Importante:
                    // HorarioDiaSemana ainda possui campos duplicados de intervalo por legado,
                    // mas esses campos têm defaults não-nulos e podem mascarar a configuração
                    // real definida na versão da jornada. Até a Fase 1.3 remover essa duplicidade,
                    // a VersaoJornada governa intervalo mínimo e tolerância de retorno.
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
            )
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Resultado.Erro(
                mensagem = e.message ?: textoTecnico("Erro ao obter contexto da jornada do dia.")
            )
        }
    }
}