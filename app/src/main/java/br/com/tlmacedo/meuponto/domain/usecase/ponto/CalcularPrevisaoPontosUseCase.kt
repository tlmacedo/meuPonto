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
 * Calcula a previsão dos próximos pontos com base no primeiro registro do dia e no
 * contexto de jornada do dia.
 *
 * Regra do horário de saída final:
 *   saída = hora de entrada + jornadaDoDiaMinutos (já inclui acrescimoMinutosDiasPontes)
 *           + intervalo entre turnos (se houver)
 *
 * Os horários intermediários (saída intervalo, volta intervalo) são calculados via
 * offset fixo sobre os horários ideais configurados no ContextoJornadaDia.
 */
class CalcularPrevisaoPontosUseCase @Inject constructor() {

    operator fun invoke(
        pontosRegistrados: List<Ponto>,
        contextoJornadaDia: ContextoJornadaDia
    ): PrevisaoPontos {
        if (pontosRegistrados.isEmpty()) return PrevisaoPontos()
        if (contextoJornadaDia.jornadaDoDiaMinutos <= 0) return PrevisaoPontos()

        val horaEntrada = pontosRegistrados
            .minByOrNull { it.dataHora }
            ?.horaEfetiva
            ?: return PrevisaoPontos()

        // Offset usado apenas para os horários intermediários
        val offsetMinutos: Long? = contextoJornadaDia.entradaIdeal?.let { entradaIdeal ->
            ChronoUnit.MINUTES.between(entradaIdeal, horaEntrada)
        }

        val saidaIntervaloPrevisao: LocalTime? = offsetMinutos?.let {
            contextoJornadaDia.saidaIntervaloIdeal?.plusMinutes(it)
        }

        val voltaIntervaloPrevisao: LocalTime? = offsetMinutos?.let {
            contextoJornadaDia.voltaIntervaloIdeal?.plusMinutes(it)
        }

        // Saída final = entrada + jornada do dia (com acréscimo) + intervalo entre turnos
        val intervaloAlmocoMinutos = calcularIntervaloAlmocoMinutos(contextoJornadaDia)
        val saidaFinalPrevisao = horaEntrada.plusMinutes(
            contextoJornadaDia.jornadaDoDiaMinutos.toLong() + intervaloAlmocoMinutos
        )

        val n = pontosRegistrados.size

        return when (n) {
            1 -> PrevisaoPontos(
                // Se não há horário de saída para intervalo, o turno atual vai direto para saída final
                saidaShiftAtual = saidaIntervaloPrevisao ?: saidaFinalPrevisao,
                proximosShifts = if (voltaIntervaloPrevisao != null) {
                    listOf(PrevisaoShift(voltaIntervaloPrevisao, saidaFinalPrevisao))
                } else emptyList()
            )

            2 -> {
                // Quando o usuário já saiu para o intervalo, a volta é calculada a partir
                // da hora CONSIDERADA da saída + intervalo mínimo configurado na jornada.
                val saidaIntervaloEfetiva = pontosRegistrados.sortedBy { it.dataHora }[1].horaEfetiva
                val voltaIntervaloEfetiva = saidaIntervaloEfetiva
                    .plusMinutes(contextoJornadaDia.intervaloMinimoMinutos.toLong())
                PrevisaoPontos(
                    saidaShiftAtual = null,
                    proximosShifts = if (contextoJornadaDia.intervaloMinimoMinutos > 0 ||
                        contextoJornadaDia.voltaIntervaloIdeal != null
                    ) {
                        listOf(PrevisaoShift(voltaIntervaloEfetiva, saidaFinalPrevisao))
                    } else emptyList()
                )
            }

            3 -> {
                val sorted = pontosRegistrados.sortedBy { it.dataHora }
                val horaSaidaIntervalo = sorted[1].horaEfetiva
                val horaVoltaIntervalo = sorted[2].horaEfetiva
                val minutosTrabalhadosPrimeiro =
                    ChronoUnit.MINUTES.between(horaEntrada, horaSaidaIntervalo)
                val minutosRestantes = maxOf(
                    0L,
                    contextoJornadaDia.jornadaDoDiaMinutos.toLong() - minutosTrabalhadosPrimeiro
                )
                PrevisaoPontos(
                    saidaShiftAtual = horaVoltaIntervalo.plusMinutes(minutosRestantes),
                    proximosShifts = emptyList()
                )
            }

            else -> PrevisaoPontos()
        }
    }

    private fun calcularIntervaloAlmocoMinutos(contexto: ContextoJornadaDia): Long {
        val saida = contexto.saidaIntervaloIdeal
        val volta = contexto.voltaIntervaloIdeal
        return when {
            saida != null && volta != null -> ChronoUnit.MINUTES.between(saida, volta)
            saida != null || volta != null -> contexto.intervaloMinimoMinutos.toLong()
            else -> 0L
        }
    }
}
