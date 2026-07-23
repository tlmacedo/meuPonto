package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.SelecionarIntervaloPrincipal.selecionar
import br.com.tlmacedo.meuponto.domain.usecase.ponto.SelecionarIntervaloPrincipal.selecionarParaTolerancia
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Seleciona o intervalo principal do dia usado pela tolerância do almoço.
 *
 * Regras:
 * - exige horário ideal de saída para almoço;
 * - considera somente saídas dentro da janela inclusiva de ±2 horas;
 * - exige intervalo real contínuo igual ou superior ao mínimo;
 * - escolhe a saída mais próxima do horário ideal;
 * - em empate, escolhe o intervalo cronologicamente anterior;
 * - retorna no máximo um intervalo principal.
 *
 * A seleção é recalculada sempre com o conjunto completo de pontos. Assim,
 * inclusão, edição ou exclusão pode transferir a condição de intervalo
 * principal para outro par mais próximo do horário ideal.
 */
internal object SelecionarIntervaloPrincipal {

    const val JANELA_ALMOCO_MINUTOS = 120

    data class Resultado(
        val indiceRetorno: Int,
        val saida: Ponto,
        val retorno: Ponto,
        val intervaloRealMinutos: Int,
        val distanciaSaidaIdealMinutos: Int
    )

    fun selecionar(
        pontos: List<Ponto>,
        intervaloMinimoMinutos: Int,
        saidaIntervaloIdeal: LocalTime?
    ): Resultado? {
        if (pontos.size < 3) return null
        if (intervaloMinimoMinutos <= 0) return null

        /*
         * Sem horário ideal não é seguro escolher automaticamente qual das
         * pausas representa o almoço.
         */
        val horarioIdeal = saidaIntervaloIdeal ?: return null

        val ordenados = pontos.sortedWith(
            compareBy<Ponto> { it.dataHora }
                .thenBy { it.id }
        )

        val candidatos = mutableListOf<Resultado>()

        /*
         * Pausas completas:
         *
         * índice 1 -> índice 2
         * índice 3 -> índice 4
         * índice 5 -> índice 6
         */
        var indiceRetorno = 2

        while (indiceRetorno < ordenados.size) {
            val saida = ordenados[indiceRetorno - 1]
            val retorno = ordenados[indiceRetorno]

            val intervaloRealMinutos = Duration.between(
                saida.dataHoraReal(),
                retorno.dataHoraReal()
            )
                .toMinutes()
                .toInt()

            if (intervaloRealMinutos >= intervaloMinimoMinutos) {
                val distancia = distanciaCircularMinutos(
                    saida.hora,
                    horarioIdeal
                )

                if (distancia <= JANELA_ALMOCO_MINUTOS) {
                    candidatos += Resultado(
                        indiceRetorno = indiceRetorno,
                        saida = saida,
                        retorno = retorno,
                        intervaloRealMinutos = intervaloRealMinutos,
                        distanciaSaidaIdealMinutos = distancia
                    )
                }
            }

            indiceRetorno += 2
        }

        return candidatos.minWithOrNull(
            compareBy<Resultado> {
                it.distanciaSaidaIdealMinutos
            }
                .thenBy { it.saida.dataHoraReal() }
                .thenBy { it.indiceRetorno }
        )
    }

    /**
     * Seleciona o par que deve receber o ajuste de tolerância no dia.
     *
     * Regra, conforme [toleranciaAplicadaPrimeiroIntervalo]:
     * - **desativado** (comportamento originalíssimo): só o par identificado
     *   como almoço principal via [selecionar] pode receber o ajuste; se ele
     *   não for elegível (mínimo exato ou acima do limite com tolerância),
     *   nenhum ajuste é aplicado no dia — sem busca em outras pausas.
     * - **ativado**: avalia TODOS os pares de batidas do dia (sem restringir
     *   a uma janela perto do horário ideal) e escolhe, entre os elegíveis
     *   (intervalo real > mínimo e <= mínimo + tolerância), o mais próximo do
     *   horário ideal de almoço — ou o primeiro cronologicamente elegível
     *   quando não há horário ideal configurado. Aplicado uma única vez por
     *   dia. Como o cálculo é sempre refeito do zero a partir do conjunto
     *   atual de pontos, uma pausa que antes recebia o ajuste perde
     *   automaticamente para uma pausa mais próxima do ideal que surja depois.
     */
    fun selecionarParaTolerancia(
        pontos: List<Ponto>,
        intervaloMinimoMinutos: Int,
        toleranciaVoltaIntervaloMinutos: Int,
        saidaIntervaloIdeal: LocalTime?,
        toleranciaAplicadaPrimeiroIntervalo: Boolean
    ): Resultado? {
        if (!toleranciaAplicadaPrimeiroIntervalo) {
            val principal = selecionar(pontos, intervaloMinimoMinutos, saidaIntervaloIdeal)
                ?: return null

            if (toleranciaVoltaIntervaloMinutos <= 0) return null
            if (principal.intervaloRealMinutos <= intervaloMinimoMinutos) return null

            val limiteComTolerancia = intervaloMinimoMinutos + toleranciaVoltaIntervaloMinutos
            return principal.takeIf { it.intervaloRealMinutos <= limiteComTolerancia }
        }

        val candidatos = enumerarPares(pontos, saidaIntervaloIdeal).map {
            CandidatoPausaTolerancia(
                chave = it,
                saidaAnteriorDataHora = it.saida.dataHoraReal(),
                intervaloRealMinutos = it.intervaloRealMinutos
            )
        }

        return selecionarPausaVencedoraDaTolerancia(
            candidatos = candidatos,
            intervaloMinimoMinutos = intervaloMinimoMinutos,
            toleranciaVoltaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
            saidaIntervaloIdeal = saidaIntervaloIdeal
        )?.chave
    }

    /**
     * Enumera todos os pares de batidas (pausas entre turnos) do dia, sem
     * restringir por proximidade ao horário ideal — usado pelo modo
     * ativado de [selecionarParaTolerancia], que pode escolher uma pausa
     * fora da janela do almoço (ex.: lanche, jantar, saída com retorno).
     */
    private fun enumerarPares(
        pontos: List<Ponto>,
        saidaIntervaloIdeal: LocalTime?
    ): List<Resultado> {
        if (pontos.size < 3) return emptyList()

        val ordenados = pontos.sortedWith(
            compareBy<Ponto> { it.dataHora }
                .thenBy { it.id }
        )

        val pares = mutableListOf<Resultado>()
        var indiceRetorno = 2

        while (indiceRetorno < ordenados.size) {
            val saida = ordenados[indiceRetorno - 1]
            val retorno = ordenados[indiceRetorno]

            val intervaloRealMinutos = Duration.between(
                saida.dataHoraReal(),
                retorno.dataHoraReal()
            )
                .toMinutes()
                .toInt()

            val distancia = if (saidaIntervaloIdeal != null) {
                distanciaCircularMinutos(saida.hora, saidaIntervaloIdeal)
            } else {
                Int.MAX_VALUE
            }

            pares += Resultado(
                indiceRetorno = indiceRetorno,
                saida = saida,
                retorno = retorno,
                intervaloRealMinutos = intervaloRealMinutos,
                distanciaSaidaIdealMinutos = distancia
            )

            indiceRetorno += 2
        }

        return pares
    }

    private fun Ponto.dataHoraReal(): LocalDateTime {
        return dataHora
    }
}
