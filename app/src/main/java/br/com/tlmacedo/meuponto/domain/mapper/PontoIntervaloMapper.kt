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
 * Regra:
 * - ponto[0] + ponto[1] = turno 1
 * - ponto[2] + ponto[3] = turno 2
 * - ponto[4] + ponto[5] = turno 3
 *
 * O intervalo é sempre:
 * - saída do turno anterior -> entrada do próximo turno
 *
 * A tolerância de volta do intervalo:
 * - só pode ser aplicada uma vez por dia
 * - só aplica em intervalo real > intervalo mínimo
 * - só aplica se intervalo real <= intervalo mínimo + tolerância
 * - se houver mais de um intervalo elegível, aplica no intervalo cuja entrada (volta)
 *   esteja mais próxima de voltaIntervaloIdeal configurado na jornada
 *
 * Detecção de tolerância já armazenada:
 * - Se Ponto.temAjusteTolerancia for true (horaConsiderada ≠ hora), a tolerância
 *   foi aplicada e armazenada por RecalcularHoraConsideradaPontosDiaUseCase.
 *   O mapper lê o valor salvo em vez de re-derivar.
 */
fun List<Ponto>.toIntervalosPonto(
    intervaloMinimoMinutos: Int = 60,
    toleranciaVoltaIntervaloMinutos: Int = 0,
    saidaIntervaloIdeal: LocalTime? = null
): List<IntervaloPonto> {
    val pontosOrdenados = sortedBy { it.dataHoraEfetiva }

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

    val indiceTurnoComToleranciaArmazenada =
        turnosBase.indexOfFirst { it.entrada.temAjusteTolerancia }
            .takeIf { it >= 0 }
    val indiceTurnoComToleranciaDerivada = if (indiceTurnoComToleranciaArmazenada == null) {
        selecionarTurnoQueRecebeTolerancia(pausas)
    } else {
        null
    }

    return turnosBase.mapIndexed { index, turno ->
        val pausaAntes = pausas[index]
        val entrada = turno.entrada

        // Detecta se a tolerância já foi computada e armazenada no banco.
        // Nesse caso, lemos diretamente de horaConsiderada em vez de re-derivar.
        val toleranciaJaArmazenada = entrada.temAjusteTolerancia

        val toleranciaAplicadaNesteTurno = toleranciaJaArmazenada ||
                (index == indiceTurnoComToleranciaDerivada &&
                        pausaAntes != null &&
                        pausaAntes.elegivelParaTolerancia)

        val pausaConsiderada: Int? = when {
            pausaAntes == null -> null
            toleranciaJaArmazenada -> {
                // Lê o intervalo considerado dos valores já armazenados.
                val saidaAnteriorEfetiva = turnosBase.getOrNull(index - 1)?.saida?.dataHoraEfetiva
                if (saidaAnteriorEfetiva != null) {
                    Duration.between(saidaAnteriorEfetiva, entrada.dataHoraEfetiva)
                        .toMinutes().toInt().coerceAtLeast(0)
                } else {
                    intervaloMinimoMinutos
                }
            }

            toleranciaAplicadaNesteTurno -> intervaloMinimoMinutos
            else -> pausaAntes.minutosReais
        }

        val horaEntradaConsiderada: LocalDateTime? = when {
            toleranciaJaArmazenada -> entrada.dataHoraEfetiva
            toleranciaAplicadaNesteTurno && pausaAntes != null ->
                pausaAntes.saidaAnteriorDataHora.plusMinutes(intervaloMinimoMinutos.toLong())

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
    val distanciaDaSaidaIdealMinutos: Int
)

private fun calcularPausasEntreTurnos(
    turnos: List<TurnoBase>,
    intervaloMinimoMinutos: Int,
    toleranciaVoltaIntervaloMinutos: Int,
    saidaIntervaloIdeal: LocalTime?
): Map<Int, PausaEntreTurnos> {
    if (turnos.size <= 1) return emptyMap()

    val pausas = mutableMapOf<Int, PausaEntreTurnos>()

    for (indiceTurnoAtual in 1 until turnos.size) {
        val turnoAnterior = turnos[indiceTurnoAtual - 1]
        val turnoAtual = turnos[indiceTurnoAtual]

        val saidaAnterior = turnoAnterior.saida ?: continue
        val entradaAtual = turnoAtual.entrada

        // Usa hora bruta (dataHora) para o intervalo real, independentemente
        // do horaConsiderada já armazenado, garantindo o valor correto de "real".
        val saidaAnteriorDataHora = saidaAnterior.dataHora
        val entradaAtualDataHora = entradaAtual.dataHora

        val minutosReais = Duration.between(
            saidaAnteriorDataHora,
            entradaAtualDataHora
        )
            .toMinutes()
            .toInt()
            .coerceAtLeast(0)

        val limiteComTolerancia = intervaloMinimoMinutos + toleranciaVoltaIntervaloMinutos

        val elegivel = minutosReais > intervaloMinimoMinutos &&
                minutosReais <= limiteComTolerancia &&
                toleranciaVoltaIntervaloMinutos > 0

        // Seleciona pelo horário de SAÍDA para o almoço mais próximo do
        // saidaIntervaloIdeal configurado na versão do dia da semana.
        val distanciaVoltaIdeal = calcularDistanciaSaidaIdealEmMinutos(
            saidaReal = saidaAnteriorDataHora.toLocalTime(),
            saidaIdeal = saidaIntervaloIdeal
        )

        pausas[indiceTurnoAtual] = PausaEntreTurnos(
            indiceTurnoAtual = indiceTurnoAtual,
            saidaAnteriorDataHora = saidaAnteriorDataHora,
            entradaAtualDataHora = entradaAtualDataHora,
            minutosReais = minutosReais,
            tipoPausa = minutosReais.toTipoPausa(intervaloMinimoMinutos),
            elegivelParaTolerancia = elegivel,
            distanciaDaSaidaIdealMinutos = distanciaVoltaIdeal
        )
    }

    return pausas
}

private fun selecionarTurnoQueRecebeTolerancia(
    pausas: Map<Int, PausaEntreTurnos>
): Int? {
    return pausas.values
        .filter { it.elegivelParaTolerancia }
        .minWithOrNull(
            compareBy<PausaEntreTurnos> { it.distanciaDaSaidaIdealMinutos }
                .thenBy { it.indiceTurnoAtual }
        )
        ?.indiceTurnoAtual
}

/**
 * Distância em minutos entre o horário real de saída para o almoço e o ideal configurado
 * na versão da jornada do dia da semana.
 * Quando não há ideal configurado, todas as pausas recebem distância 0 e o desempate
 * fica pelo primeiro intervalo elegível do dia.
 */
private fun calcularDistanciaSaidaIdealEmMinutos(
    saidaReal: LocalTime,
    saidaIdeal: LocalTime?
): Int {
    if (saidaIdeal == null) return 0

    return abs(Duration.between(saidaIdeal, saidaReal).toMinutes().toInt())
}

private fun Int.toTipoPausa(
    intervaloMinimoMinutos: Int
): TipoPausa {
    return when {
        this >= intervaloMinimoMinutos -> TipoPausa.ALMOCO
        this <= 30 -> TipoPausa.CAFE
        else -> TipoPausa.SAIDA_RAPIDA
    }
}
