// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/mapper/PontoIntervaloMapper.kt
package br.com.tlmacedo.meuponto.domain.mapper

import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CandidatoPausaTolerancia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.selecionarPausaVencedoraDaTolerancia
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
 * - nenhum outro intervalo posterior pode virar almoço.
 *
 * Regra de tolerância:
 * - se o almoço principal está dentro da tolerância, ele mesmo recebe o ajuste;
 * - se o almoço principal excede a tolerância, o abono é transferido para o
 *   primeiro par de batidas seguinte (fora da janela do almoço) que cumpra o
 *   mesmo critério de elegibilidade, uma única vez por dia;
 * - a pausa que recebe o abono transferido é rotulada pelo horário em que
 *   ocorre: antes das 16h "Saída com retorno", das 16h às 18h "Lanche", a
 *   partir das 18h "Jantar".
 *
 * Observação:
 * - a hora considerada já persistida continua sendo usada para cálculo de duração;
 * - o intervalo real exibido continua usando a hora real.
 */
fun List<Ponto>.toIntervalosPonto(
    intervaloMinimoMinutos: Int = 60,
    toleranciaVoltaIntervaloMinutos: Int = 0,
    saidaIntervaloIdeal: LocalTime? = null,
    toleranciaAplicadaPrimeiroIntervalo: Boolean = true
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
        saidaIntervaloIdeal = saidaIntervaloIdeal,
        toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo
    )

    val indiceTurnoAlmocoPrincipal =
        pausas.values
            .firstOrNull { it.ehAlmocoPrincipal }
            ?.indiceTurnoAtual

    /*
     * indiceTurnoComToleranciaTransferida é a pausa seguinte que assume o
     * abono quando o almoço principal excede a tolerância. Pode ser null
     * quando o almoço principal já recebe o ajuste normalmente, ou quando a
     * tolerância está desativada — nesses casos o par de referência para
     * tolerância armazenada continua sendo o almoço principal.
     */
    val indiceTurnoComToleranciaTransferida =
        pausas.values
            .firstOrNull { it.elegivelParaTolerancia }
            ?.indiceTurnoAtual

    val indiceTurnoComToleranciaArmazenada =
        turnosBase.indexOfFirst { turno ->
            turno.entrada.temAjusteTolerancia &&
                    (
                            turnosBase.indexOf(turno) == indiceTurnoAlmocoPrincipal ||
                                    turnosBase.indexOf(turno) == indiceTurnoComToleranciaTransferida
                            )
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
         * Tolerância armazenada só pode ser aceita se pertence ao par que
         * efetivamente recebe o ajuste hoje (almoço principal ou pausa
         * seguinte para a qual o abono foi transferido).
         */
        val toleranciaJaArmazenada =
            entrada.temAjusteTolerancia &&
                    (
                            index == indiceTurnoAlmocoPrincipal ||
                                    index == indiceTurnoComToleranciaTransferida
                            )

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
             * armazenada se o retorno pertence ao par que efetivamente
             * recebe o ajuste hoje (almoço principal ou pausa seguinte para
             * a qual o abono foi transferido).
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

/*
 * Documentação técnica: esta função transforma pares de turnos em pausas
 * analisáveis pela regra de almoço/tolerância. Ela não decide sozinha o saldo
 * do dia; sua responsabilidade é classificar o intervalo real entre a saída de
 * um turno e a próxima entrada, preservando o tempo real para auditoria visual.
 *
 * Essa separação é importante porque o mesmo conjunto de pontos alimenta:
 * - a timeline exibida ao usuário;
 * - a duração considerada para cálculo;
 * - a escolha do almoço principal;
 * - a possível transferência de tolerância para uma pausa posterior.
 */
private fun calcularPausasEntreTurnos(
    turnos: List<TurnoBase>,
    intervaloMinimoMinutos: Int,
    toleranciaVoltaIntervaloMinutos: Int,
    saidaIntervaloIdeal: LocalTime?,
    toleranciaAplicadaPrimeiroIntervalo: Boolean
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

    val limiteComTolerancia =
        intervaloMinimoMinutos +
                toleranciaVoltaIntervaloMinutos.coerceAtLeast(0)

    fun elegivel(pausa: PausaBase) =
        toleranciaVoltaIntervaloMinutos > 0 &&
                pausa.minutosReais > intervaloMinimoMinutos &&
                pausa.minutosReais <= limiteComTolerancia

    val pausaAlmocoPrincipal =
        pausasBase.firstOrNull { it.indiceTurnoAtual == indiceAlmocoPrincipal }

    /*
     * indiceTurnoComToleranciaTransferida é o par que efetivamente recebe o
     * abono no dia. O critério depende de toleranciaAplicadaPrimeiroIntervalo:
     *
     * - desativado (comportamento originalíssimo): só o almoço principal
     *   pode receber o ajuste; se não for elegível, nenhuma pausa recebe;
     * - ativado: entre TODAS as pausas do dia (sem restringir à janela do
     *   almoço), vence a elegível mais próxima do horário ideal — a mesma
     *   função usada por SelecionarIntervaloPrincipal.selecionarParaTolerancia,
     *   garantindo paridade entre UI e cálculo persistido.
     */
    val indiceTurnoComToleranciaTransferida: Int? = if (!toleranciaAplicadaPrimeiroIntervalo) {
        pausaAlmocoPrincipal?.takeIf { elegivel(it) }?.indiceTurnoAtual
    } else {
        val candidatos = pausasBase.map {
            CandidatoPausaTolerancia(
                chave = it.indiceTurnoAtual,
                saidaAnteriorDataHora = it.saidaAnteriorDataHora,
                intervaloRealMinutos = it.minutosReais
            )
        }
        selecionarPausaVencedoraDaTolerancia(
            candidatos = candidatos,
            intervaloMinimoMinutos = intervaloMinimoMinutos,
            toleranciaVoltaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
            saidaIntervaloIdeal = saidaIntervaloIdeal
        )?.chave
    }

    return pausasBase.associate { pausa ->
        val ehAlmocoPrincipal =
            pausa.indiceTurnoAtual == indiceAlmocoPrincipal

        val recebeuToleranciaTransferida =
            pausa.indiceTurnoAtual == indiceTurnoComToleranciaTransferida &&
                    !ehAlmocoPrincipal

        val elegivelParaTolerancia =
            pausa.indiceTurnoAtual == indiceTurnoComToleranciaTransferida

        pausa.indiceTurnoAtual to PausaEntreTurnos(
            indiceTurnoAtual = pausa.indiceTurnoAtual,
            saidaAnteriorDataHora = pausa.saidaAnteriorDataHora,
            entradaAtualDataHora = pausa.entradaAtualDataHora,
            minutosReais = pausa.minutosReais,
            tipoPausa = pausa.minutosReais.toTipoPausa(
                ehAlmocoPrincipal = ehAlmocoPrincipal,
                recebeuToleranciaTransferida = recebeuToleranciaTransferida,
                horaInicioPausa = pausa.saidaAnteriorDataHora.toLocalTime()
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
    /*
     * elegivelParaTolerancia já reflete o único par vencedor do dia (almoço
     * principal dentro da tolerância, ou a pausa seguinte para a qual o
     * abono foi transferido) — não é mais restrito ao almoço principal.
     */
    return pausas.values
        .firstOrNull { it.elegivelParaTolerancia }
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

private val INICIO_LANCHE: LocalTime = LocalTime.of(16, 0)
private val INICIO_JANTAR: LocalTime = LocalTime.of(18, 0)

/*
 * Documentação técnica: o rótulo visual da pausa é derivado do contexto em que
 * a pausa aparece, não apenas da duração. Quando uma tolerância de almoço é
 * transferida para uma pausa posterior, o horário da pausa define o texto mais
 * natural para o usuário: saída com retorno, lanche ou jantar.
 */
private fun Int.toTipoPausa(
    ehAlmocoPrincipal: Boolean,
    recebeuToleranciaTransferida: Boolean = false,
    horaInicioPausa: LocalTime? = null
): TipoPausa {
    return when {
        ehAlmocoPrincipal -> TipoPausa.ALMOCO

        recebeuToleranciaTransferida && horaInicioPausa != null -> when {
            horaInicioPausa < INICIO_LANCHE -> TipoPausa.SAIDA_COM_RETORNO
            horaInicioPausa < INICIO_JANTAR -> TipoPausa.LANCHE
            else -> TipoPausa.JANTAR
        }

        this <= 30 -> TipoPausa.CAFE
        else -> TipoPausa.SAIDA_RAPIDA
    }
}
