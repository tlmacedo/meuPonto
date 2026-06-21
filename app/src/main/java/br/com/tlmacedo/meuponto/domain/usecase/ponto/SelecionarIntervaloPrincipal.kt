package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs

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
            compareBy<Ponto> { it.data }
                .thenBy { it.hora }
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
     * Calcula distância de relógio considerando a virada do dia.
     *
     * Exemplo: 23:30 e 00:30 possuem distância de 60 minutos, e não 1380.
     */
    private fun distanciaCircularMinutos(
        primeiro: LocalTime,
        segundo: LocalTime
    ): Int {
        val diferencaDireta = abs(
            Duration.between(primeiro, segundo)
                .toMinutes()
                .toInt()
        )

        return minOf(
            diferencaDireta,
            24 * 60 - diferencaDireta
        )
    }

    private fun Ponto.dataHoraReal(): LocalDateTime {
        return LocalDateTime.of(data, hora)
    }
}
