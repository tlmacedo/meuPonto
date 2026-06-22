// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/mapper/PontoIntervaloMapper.kt
package br.com.tlmacedo.meuponto.domain.mapper

import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs

/**
 * Converte pontos do dia em turnos.
 *
 * Regra de almoço:
 * - o almoço do dia é único;
 * - precisa cumprir o intervalo mínimo;
 * - precisa estar dentro da janela do horário ideal de saída para almoço;
 * - entre candidatos, vence o intervalo cuja saída está mais próxima do ideal;
 * - se o almoço principal cumpriu o mínimo exato, ele já consome o almoço do dia;
 * - nenhum outro intervalo posterior pode virar almoço nem receber tolerância de almoço.
 *
 * Observação:
 * - a hora considerada já persistida continua sendo usada para cálculo de duração;
 * - o intervalo real exibido continua usando a hora real.
 */
fun List<Ponto>.toIntervalosPonto(
    intervaloMinimoMinutos: Int = 60,
    toleranciaVoltaIntervaloMinutos: Int = 0,
    saidaIntervaloIdeal: LocalTime? = null
): List<IntervaloPonto> {
    val pontosOrdenados = sortedWith(
        /*
         * A ordenação precisa usar dataHora real, e não data + hora.
         * Em registro do dia seguinte, data representa o dia de competência
         * do ciclo, enquanto dataHora guarda o instante real do ponto.
         */
        compareBy<Ponto> { it.dataHora }
            .thenBy { it.id }
    )

    if (pontosOrdenados.isEmpty()) return emptyList()

    val turnosBase = pontosOrdenados
        .chunked(2)
        .map { par ->
            TurnoBase(
                entrada = par[0],
                saida = par.getOrNull(1)
            )
        }

    val pausas = calcularPausasEntreTurnos(
        turnos = turnosBase,
        intervaloMinimoMinutos = intervaloMinimoMinutos,
        toleranciaVoltaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
        saidaIntervaloIdeal = saidaIntervaloIdeal
    )

    val indiceTurnoAlmocoPrincipal =
        pausas.values
            .firstOrNull { it.ehAlmocoPrincipal }
            ?.indiceTurnoAtual

    val indiceTurnoComToleranciaArmazenada =
        turnosBase.indexOfFirst { turno ->
            turno.entrada.temAjusteTolerancia &&
                    turnosBase.indexOf(turno) == indiceTurnoAlmocoPrincipal
        }
            .takeIf { it >= 0 }

    val indiceTurnoComToleranciaDerivada =
        if (indiceTurnoComToleranciaArmazenada == null) {
            selecionarTurnoQueRecebeTolerancia(pausas)
        } else {
            null
        }

    return turnosBase.mapIndexed { index, turno ->
        val pausaAntes = pausas[index]
        val entrada = turno.entrada

        /*
         * Tolerância armazenada só pode ser aceita se pertence ao almoço
         * principal. Isso evita exibir tolerância antiga em outro intervalo
         * quando um almoço mínimo anterior já consumiu o almoço do dia.
         */
        val toleranciaJaArmazenada =
            entrada.temAjusteTolerancia &&
                    index == indiceTurnoAlmocoPrincipal

        val toleranciaAplicadaNesteTurno =
            toleranciaJaArmazenada ||
                    (
                            index == indiceTurnoComToleranciaDerivada &&
                        pausaAntes != null &&
                                    pausaAntes.elegivelParaTolerancia
                            )

        val pausaConsiderada: Int? = when {
            pausaAntes == null -> null

            toleranciaJaArmazenada -> {
                val saidaAnteriorEfetiva =
                    turnosBase.getOrNull(index - 1)
                        ?.saida
                        ?.dataHoraEfetiva

                if (saidaAnteriorEfetiva != null) {
                    Duration.between(
                        saidaAnteriorEfetiva,
                        entrada.dataHoraEfetiva
                    )
                        .toMinutes()
                        .toInt()
                        .coerceAtLeast(0)
                } else {
                    intervaloMinimoMinutos
                }
            }

            toleranciaAplicadaNesteTurno ->
                intervaloMinimoMinutos

            else ->
                pausaAntes.minutosReais
        }

        val horaEntradaConsiderada: LocalDateTime? = when {
            /*
             * O primeiro ponto do dia também pode ter hora considerada
             * validada para cálculo, por exemplo entrada real 08:05
             * considerada 08:00.
             *
             * Isso não é tolerância de almoço e não deve depender de pausa
             * anterior.
             */
            index == 0 && entrada.temAjusteTolerancia ->
                entrada.dataHoraEfetiva

            /*
             * Para retornos de pausa, só aceitamos hora considerada
             * armazenada se o retorno pertence ao almoço principal.
             */
            toleranciaJaArmazenada ->
                entrada.dataHoraEfetiva

            toleranciaAplicadaNesteTurno && pausaAntes != null ->
                pausaAntes.saidaAnteriorDataHora
                    .plusMinutes(intervaloMinimoMinutos.toLong())

            else -> null
        }

        IntervaloPonto(
            entrada = turno.entrada,
            saida = turno.saida,
            pausaAntesMinutosReal = pausaAntes?.minutosReais,
            pausaAntesMinutosConsiderada = pausaConsiderada,
            tipoPausa = pausaAntes?.tipoPausa,
            horaEntradaConsiderada = horaEntradaConsiderada
        )
    }
}

private data class TurnoBase(
    val entrada: Ponto,
    val saida: Ponto?
)

private data class PausaEntreTurnos(
    val indiceTurnoAtual: Int,
    val saidaAnteriorDataHora: LocalDateTime,
    val entradaAtualDataHora: LocalDateTime,
    val minutosReais: Int,
    val tipoPausa: TipoPausa,
    val elegivelParaTolerancia: Boolean,
    val distanciaDaSaidaIdealMinutos: Int,
    val ehAlmocoPrincipal: Boolean
)

private fun calcularPausasEntreTurnos(
    turnos: List<TurnoBase>,
    intervaloMinimoMinutos: Int,
    toleranciaVoltaIntervaloMinutos: Int,
    saidaIntervaloIdeal: LocalTime?
): Map<Int, PausaEntreTurnos> {
    if (turnos.size <= 1) return emptyMap()

    val pausasBase = mutableListOf<PausaBase>()

    for (indiceTurnoAtual in 1 until turnos.size) {
        val turnoAnterior = turnos[indiceTurnoAtual - 1]
        val turnoAtual = turnos[indiceTurnoAtual]

        val saidaAnterior = turnoAnterior.saida ?: continue
        val entradaAtual = turnoAtual.entrada

        val saidaAnteriorDataHora = saidaAnterior.dataHora
        val entradaAtualDataHora = entradaAtual.dataHora

        val minutosReais = Duration.between(
            saidaAnteriorDataHora,
            entradaAtualDataHora
        )
            .toMinutes()
            .toInt()
            .coerceAtLeast(0)

        val distanciaSaidaIdeal = calcularDistanciaSaidaIdealEmMinutos(
            saidaReal = saidaAnteriorDataHora.toLocalTime(),
            saidaIdeal = saidaIntervaloIdeal
        )

        pausasBase += PausaBase(
            indiceTurnoAtual = indiceTurnoAtual,
            saidaAnteriorDataHora = saidaAnteriorDataHora,
            entradaAtualDataHora = entradaAtualDataHora,
            minutosReais = minutosReais,
            distanciaDaSaidaIdealMinutos = distanciaSaidaIdeal
        )
    }

    val indiceAlmocoPrincipal = selecionarIndiceAlmocoPrincipal(
        pausas = pausasBase,
        intervaloMinimoMinutos = intervaloMinimoMinutos,
        saidaIntervaloIdeal = saidaIntervaloIdeal
    )

    return pausasBase.associate { pausa ->
        val ehAlmocoPrincipal =
            pausa.indiceTurnoAtual == indiceAlmocoPrincipal

        val limiteComTolerancia =
            intervaloMinimoMinutos +
                    toleranciaVoltaIntervaloMinutos.coerceAtLeast(0)

        val elegivelParaTolerancia =
            ehAlmocoPrincipal &&
                    toleranciaVoltaIntervaloMinutos > 0 &&
                    pausa.minutosReais > intervaloMinimoMinutos &&
                    pausa.minutosReais <= limiteComTolerancia

        pausa.indiceTurnoAtual to PausaEntreTurnos(
            indiceTurnoAtual = pausa.indiceTurnoAtual,
            saidaAnteriorDataHora = pausa.saidaAnteriorDataHora,
            entradaAtualDataHora = pausa.entradaAtualDataHora,
            minutosReais = pausa.minutosReais,
            tipoPausa = pausa.minutosReais.toTipoPausa(
                ehAlmocoPrincipal = ehAlmocoPrincipal
            ),
            elegivelParaTolerancia = elegivelParaTolerancia,
            distanciaDaSaidaIdealMinutos =
                pausa.distanciaDaSaidaIdealMinutos,
            ehAlmocoPrincipal = ehAlmocoPrincipal
        )
    }
}

private data class PausaBase(
    val indiceTurnoAtual: Int,
    val saidaAnteriorDataHora: LocalDateTime,
    val entradaAtualDataHora: LocalDateTime,
    val minutosReais: Int,
    val distanciaDaSaidaIdealMinutos: Int
)

private fun selecionarIndiceAlmocoPrincipal(
    pausas: List<PausaBase>,
    intervaloMinimoMinutos: Int,
    saidaIntervaloIdeal: LocalTime?
): Int? {
    if (saidaIntervaloIdeal == null) return null

    return pausas
        .filter { pausa ->
            pausa.minutosReais >= intervaloMinimoMinutos &&
                    pausa.distanciaDaSaidaIdealMinutos <=
                    JANELA_ALMOCO_MINUTOS
        }
        .minWithOrNull(
            compareBy<PausaBase> {
                it.distanciaDaSaidaIdealMinutos
            }
                .thenBy { it.saidaAnteriorDataHora }
                .thenBy { it.indiceTurnoAtual }
        )
        ?.indiceTurnoAtual
}

private fun selecionarTurnoQueRecebeTolerancia(
    pausas: Map<Int, PausaEntreTurnos>
): Int? {
    return pausas.values
        .filter {
            it.ehAlmocoPrincipal &&
                    it.elegivelParaTolerancia
        }
        .minWithOrNull(
            compareBy<PausaEntreTurnos> {
                it.distanciaDaSaidaIdealMinutos
            }
                .thenBy { it.indiceTurnoAtual }
        )
        ?.indiceTurnoAtual
}

private const val JANELA_ALMOCO_MINUTOS = 120

/**
 * Distância circular entre o horário real de saída do intervalo e o ideal.
 */
private fun calcularDistanciaSaidaIdealEmMinutos(
    saidaReal: LocalTime,
    saidaIdeal: LocalTime?
): Int {
    val ideal = saidaIdeal ?: return Int.MAX_VALUE

    val diferencaDireta = abs(
        Duration.between(saidaReal, ideal)
            .toMinutes()
            .toInt()
    )

    return minOf(
        diferencaDireta,
        24 * 60 - diferencaDireta
    )
}

private fun Int.toTipoPausa(
    ehAlmocoPrincipal: Boolean
): TipoPausa {
    return when {
        ehAlmocoPrincipal -> TipoPausa.ALMOCO
        this <= 30 -> TipoPausa.CAFE
        else -> TipoPausa.SAIDA_RAPIDA
    }
}
