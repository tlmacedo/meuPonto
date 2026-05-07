// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/CalcularPrevisaoPontosUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * Turno previsto para exibição como placeholder visual na tela de ponto.
 *
 * Não é persistido nem usado em cálculos — apenas para orientação do usuário.
 */
data class PrevisaoShift(
    val horaEntrada: LocalTime,
    val horaSaida: LocalTime
)

/**
 * Resultado da previsão de pontos para o dia atual.
 *
 * @property saidaShiftAtual Hora prevista de saída do turno atualmente aberto (null se não há turno aberto).
 * @property proximosShifts Turnos futuros completos (entrada + saída) previstos.
 */
data class PrevisaoPontos(
    val saidaShiftAtual: LocalTime? = null,
    val proximosShifts: List<PrevisaoShift> = emptyList()
) {
    val temPrevisao: Boolean get() = saidaShiftAtual != null || proximosShifts.isNotEmpty()
}

/**
 * Calcula a previsão dos próximos pontos com base no primeiro registro do dia e nos
 * horários ideais configurados no contexto da jornada.
 *
 * A lógica usa offset fixo: diferença entre a hora real de entrada e a hora ideal,
 * aplicada uniformemente a todos os horários ideais restantes.
 *
 * O parâmetro [acrescimoMinutosSaida] deve ser passado pelo chamador já resolvido:
 * - Dias com jornada ativa sem férias nem feriado (qualquer tipo): valor de VersaoJornada.acrescimoMinutosDiasPontes
 * - Dias com férias ou feriado (Oficial, DiaPonte, Facultativo): 0
 */
class CalcularPrevisaoPontosUseCase @Inject constructor() {

    operator fun invoke(
        pontosRegistrados: List<Ponto>,
        contextoJornadaDia: ContextoJornadaDia,
        acrescimoMinutosSaida: Int = 0
    ): PrevisaoPontos {
        if (pontosRegistrados.isEmpty()) return PrevisaoPontos()

        val entradaIdeal = contextoJornadaDia.entradaIdeal ?: return PrevisaoPontos()
        val saidaIdeal = contextoJornadaDia.saidaIdeal ?: return PrevisaoPontos()

        val horaEntrada = pontosRegistrados
            .minByOrNull { it.dataHora }
            ?.hora
            ?: return PrevisaoPontos()

        val offsetMinutos = ChronoUnit.MINUTES.between(entradaIdeal, horaEntrada)

        val saidaIntervaloPrevisao = contextoJornadaDia.saidaIntervaloIdeal
            ?.plusMinutes(offsetMinutos)

        val voltaIntervaloPrevisao = contextoJornadaDia.voltaIntervaloIdeal
            ?.plusMinutes(offsetMinutos)

        val saidaFinalPrevisao = saidaIdeal
            .plusMinutes(offsetMinutos + acrescimoMinutosSaida)

        val n = pontosRegistrados.size

        return when (n) {
            1 -> PrevisaoPontos(
                saidaShiftAtual = saidaIntervaloPrevisao,
                proximosShifts = if (voltaIntervaloPrevisao != null) {
                    listOf(PrevisaoShift(voltaIntervaloPrevisao, saidaFinalPrevisao))
                } else emptyList()
            )
            2 -> PrevisaoPontos(
                saidaShiftAtual = null,
                proximosShifts = if (voltaIntervaloPrevisao != null) {
                    listOf(PrevisaoShift(voltaIntervaloPrevisao, saidaFinalPrevisao))
                } else emptyList()
            )
            3 -> PrevisaoPontos(
                saidaShiftAtual = saidaFinalPrevisao,
                proximosShifts = emptyList()
            )
            else -> PrevisaoPontos()
        }
    }
}
