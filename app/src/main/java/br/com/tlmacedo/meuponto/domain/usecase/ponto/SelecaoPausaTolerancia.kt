package br.com.tlmacedo.meuponto.domain.usecase.ponto

import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs

/**
 * Descreve uma pausa candidata a receber a tolerância de retorno de
 * intervalo, de forma agnóstica ao tipo de origem (Ponto/PausaBase).
 *
 * @property chave identificador estável do candidato na lista de origem
 *   (ex.: índice do turno seguinte), devolvido ao chamador para identificar
 *   qual pausa venceu.
 */
data class CandidatoPausaTolerancia<T>(
    val chave: T,
    val saidaAnteriorDataHora: LocalDateTime,
    val intervaloRealMinutos: Int
)

/**
 * Seleciona, entre pausas elegíveis, a que deve receber a tolerância de
 * retorno de intervalo, segundo o algoritmo unificado usado tanto no
 * cálculo persistido (RecalcularPontosDiaUseCase/SelecionarIntervaloPrincipal)
 * quanto no cálculo de exibição (PontoIntervaloMapper) — a mesma função é
 * reaproveitada nos dois lugares para impedir que UI e cálculo persistido
 * divirjam sobre qual pausa recebeu o ajuste.
 *
 * Regras (chamador já decide o pool de [candidatos] conforme o toggle
 * toleranciaAplicadaPrimeiroIntervalo: restrito ao almoço principal quando
 * desativado, ou todas as pausas do dia quando ativado):
 * 1. Filtra candidatos com intervaloRealMinutos > intervaloMinimoMinutos e
 *    <= intervaloMinimoMinutos + toleranciaVoltaIntervaloMinutos.
 * 2. Se houver saidaIntervaloIdeal: escolhe o de menor distância circular
 *    entre a hora de saída anterior e o horário ideal; empate por horário
 *    mais cedo, depois pela ordem de chegada em [candidatos].
 * 3. Se não houver saidaIntervaloIdeal: escolhe o primeiro elegível na
 *    ordem em que aparece em [candidatos] (assume-se ordem cronológica).
 *
 * Retorna null se toleranciaVoltaIntervaloMinutos <= 0 ou não houver
 * nenhum candidato elegível.
 */
fun <T> selecionarPausaVencedoraDaTolerancia(
    candidatos: List<CandidatoPausaTolerancia<T>>,
    intervaloMinimoMinutos: Int,
    toleranciaVoltaIntervaloMinutos: Int,
    saidaIntervaloIdeal: LocalTime?
): CandidatoPausaTolerancia<T>? {
    if (toleranciaVoltaIntervaloMinutos <= 0) return null

    val limite = intervaloMinimoMinutos + toleranciaVoltaIntervaloMinutos

    val elegiveis = candidatos.filter {
        it.intervaloRealMinutos > intervaloMinimoMinutos &&
                it.intervaloRealMinutos <= limite
    }

    if (elegiveis.isEmpty()) return null

    if (saidaIntervaloIdeal == null) {
        return elegiveis.first()
    }

    return elegiveis
        .withIndex()
        .minWithOrNull(
            compareBy<IndexedValue<CandidatoPausaTolerancia<T>>> {
                distanciaCircularMinutos(
                    it.value.saidaAnteriorDataHora.toLocalTime(),
                    saidaIntervaloIdeal
                )
            }
                .thenBy { it.value.saidaAnteriorDataHora }
                .thenBy { it.index }
        )
        ?.value
}

/**
 * Distância circular entre dois horários, considerando a virada do dia.
 * Ex.: 23:30 e 00:30 possuem distância de 60 minutos, e não 1380.
 */
fun distanciaCircularMinutos(a: LocalTime, b: LocalTime): Int {
    val diferencaDireta = abs(Duration.between(a, b).toMinutes().toInt())
    return minOf(diferencaDireta, 24 * 60 - diferencaDireta)
}
