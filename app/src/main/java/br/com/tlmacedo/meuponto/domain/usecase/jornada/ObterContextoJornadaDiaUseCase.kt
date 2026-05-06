// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/jornada/ObterContextoJornadaDiaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.jornada

import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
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
            ) ?: return Resultado.VersaoNaoEncontrada(
                empregoId = empregoId,
                data = data
            )

            if (versao.empregoId != empregoId) {
                return Resultado.Erro(
                    mensagem = "A versão de jornada encontrada pertence a outro emprego. esperado=$empregoId, atual=${versao.empregoId}"
                )
            }

            val diaSemana = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek)

            val horarioDia = horarioDiaSemanaRepository.buscarPorVersaoEDia(
                versaoId = versao.id,
                diaSemana = diaSemana
            )

            if (horarioDia != null && horarioDia.versaoJornadaId != versao.id) {
                return Resultado.Erro(
                    mensagem = "O horário do dia pertence a outra versão. esperado=${versao.id}, atual=${horarioDia.versaoJornadaId}"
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

                    // HorarioDiaSemana tem defaults não-nulos (intervaloMinimo=60, tolerancia=0).
                    // O Elvis simples nunca ativa porque os campos nunca são null.
                    // Verificamos se o valor está acima do default antes de usá-lo,
                    // garantindo que VersaoJornada seja a fonte de verdade quando HorarioDiaSemana
                    // está no padrão. Em 1.3 esses campos serão removidos de HorarioDiaSemana.
                    intervaloMinimoMinutos =
                        if (horarioDia != null && horarioDia.intervaloMinimoMinutos > 0)
                            horarioDia.intervaloMinimoMinutos
                        else
                            versao.intervaloMinimoAlmocoMinutos,

                    toleranciaVoltaIntervaloMinutos =
                        if (horarioDia != null && horarioDia.toleranciaIntervaloMaisMinutos > 0)
                            horarioDia.toleranciaIntervaloMaisMinutos
                        else
                            versao.toleranciaIntervaloMaisMinutos,

                    turnoMaximoMinutos = versao.turnoMaximoMinutos,
                    jornadaMaximaDiariaMinutos = versao.jornadaMaximaDiariaMinutos,
                    intervaloMinimoInterjornadaMinutos = versao.intervaloMinimoInterjornadaMinutos,

                    entradaIdeal = horarioDia?.entradaIdeal,
                    saidaIntervaloIdeal = horarioDia?.saidaIntervaloIdeal,
                    voltaIntervaloIdeal = horarioDia?.voltaIntervaloIdeal,
                    saidaIdeal = horarioDia?.saidaIdeal
                )
            )
        } catch (e: Exception) {
            Resultado.Erro(
                mensagem = e.message ?: "Erro ao obter contexto da jornada do dia."
            )
        }
    }
}