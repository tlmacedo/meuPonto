package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import java.time.Duration
import java.time.LocalTime
import javax.inject.Inject

/**
 * Aplica a tolerância somente ao retorno do intervalo principal selecionado.
 *
 * A seleção do intervalo principal é compartilhada com o recálculo oficial,
 * evitando que fluxos diferentes escolham almoços diferentes.
 */
class AplicarToleranciaIntervaloUseCase @Inject constructor(
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository
) {
    data class ResultadoTolerancia(
        val pontoOriginal: Ponto,
        val horaConsiderada: LocalTime?,
        val foiAjustado: Boolean,
        val intervaloRealMinutos: Long,
        val intervaloConsideradoMinutos: Long,
        val motivoAjuste: String?
    ) {
        fun pontoAtualizado(): Ponto {
            /*
             * Todo ponto que não pertence ao intervalo principal volta à hora
             * real. Isso remove uma tolerância antiga quando um novo intervalo
             * mais próximo do almoço passa a ser selecionado.
             */
            return pontoOriginal.copy(
                horaConsiderada = if (
                    foiAjustado &&
                    horaConsiderada != null
                ) {
                    horaConsiderada
                } else {
                    pontoOriginal.hora
                }
            )
        }
    }

    suspend operator fun invoke(
        pontos: List<Ponto>,
        empregoId: Long
    ): List<Ponto> {
        if (pontos.isEmpty()) return emptyList()

        val pontosOrdenados = pontos.sortedWith(
            compareBy<Ponto> { it.data }
                .thenBy { it.hora }
                .thenBy { it.id }
        )

        val data = pontosOrdenados.first().data
        val diaSemana =
            DiaSemana.fromJavaDayOfWeek(data.dayOfWeek)

        val versaoJornada =
            versaoJornadaRepository.buscarPorEmpregoEData(
                empregoId,
                data
            )

        val configDia = versaoJornada?.let {
            horarioDiaSemanaRepository.buscarPorVersaoEDia(
                it.id,
                diaSemana
            )
        } ?: horarioDiaSemanaRepository.buscarPorEmpregoEDia(
            empregoId,
            diaSemana
        )

        val intervaloMinimoMinutos =
            versaoJornada?.intervaloMinimoAlmocoMinutos
                ?: configDia?.intervaloMinimoMinutos
                ?: 60

        val toleranciaMinutos =
            versaoJornada?.toleranciaRetornoIntervaloMinutos
                ?: 0

        return aplicarTolerancia(
            pontosOrdenados = pontosOrdenados,
            intervaloMinimoMinutos =
                intervaloMinimoMinutos,
            toleranciaMinutos = toleranciaMinutos,
            saidaIntervaloIdeal =
                configDia?.saidaIntervaloIdeal
        )
    }

    fun invokeComConfiguracao(
        pontos: List<Ponto>,
        intervaloMinimoMinutos: Int,
        toleranciaMinutos: Int,
        saidaIntervaloIdeal: LocalTime? = null
    ): List<Ponto> {
        val pontosOrdenados = pontos.sortedWith(
            compareBy<Ponto> { it.data }
                .thenBy { it.hora }
                .thenBy { it.id }
        )

        return aplicarTolerancia(
            pontosOrdenados = pontosOrdenados,
            intervaloMinimoMinutos =
                intervaloMinimoMinutos,
            toleranciaMinutos = toleranciaMinutos,
            saidaIntervaloIdeal =
                saidaIntervaloIdeal
        )
    }

    suspend fun calcularDetalhado(
        pontos: List<Ponto>,
        empregoId: Long
    ): List<ResultadoTolerancia> {
        val pontosOrdenados = pontos.sortedWith(
            compareBy<Ponto> { it.data }
                .thenBy { it.hora }
                .thenBy { it.id }
        )

        if (pontosOrdenados.isEmpty()) {
            return emptyList()
        }

        val data = pontosOrdenados.first().data
        val diaSemana =
            DiaSemana.fromJavaDayOfWeek(data.dayOfWeek)

        val versaoJornada =
            versaoJornadaRepository.buscarPorEmpregoEData(
                empregoId,
                data
            )

        val configDia = versaoJornada?.let {
            horarioDiaSemanaRepository.buscarPorVersaoEDia(
                it.id,
                diaSemana
            )
        } ?: horarioDiaSemanaRepository.buscarPorEmpregoEDia(
            empregoId,
            diaSemana
        )

        val intervaloMinimoMinutos =
            versaoJornada?.intervaloMinimoAlmocoMinutos
                ?: configDia?.intervaloMinimoMinutos
                ?: 60

        val toleranciaMinutos =
            versaoJornada?.toleranciaRetornoIntervaloMinutos
                ?: 0

        return calcularResultados(
            pontosOrdenados = pontosOrdenados,
            intervaloMinimoMinutos =
                intervaloMinimoMinutos,
            toleranciaMinutos = toleranciaMinutos,
            saidaIntervaloIdeal =
                configDia?.saidaIntervaloIdeal
        )
    }

    private fun aplicarTolerancia(
        pontosOrdenados: List<Ponto>,
        intervaloMinimoMinutos: Int,
        toleranciaMinutos: Int,
        saidaIntervaloIdeal: LocalTime?
    ): List<Ponto> {
        return calcularResultados(
            pontosOrdenados = pontosOrdenados,
            intervaloMinimoMinutos =
                intervaloMinimoMinutos,
            toleranciaMinutos = toleranciaMinutos,
            saidaIntervaloIdeal =
                saidaIntervaloIdeal
        ).map { it.pontoAtualizado() }
    }

    private fun calcularResultados(
        pontosOrdenados: List<Ponto>,
        intervaloMinimoMinutos: Int,
        toleranciaMinutos: Int,
        saidaIntervaloIdeal: LocalTime?
    ): List<ResultadoTolerancia> {
        val intervaloPrincipal =
            SelecionarIntervaloPrincipal.selecionar(
                pontos = pontosOrdenados,
                intervaloMinimoMinutos =
                    intervaloMinimoMinutos,
                saidaIntervaloIdeal =
                    saidaIntervaloIdeal
            )

        return pontosOrdenados.mapIndexed { indice, ponto ->
            if (
                intervaloPrincipal == null ||
                indice != intervaloPrincipal.indiceRetorno
            ) {
                ResultadoTolerancia(
                    pontoOriginal = ponto,
                    horaConsiderada = null,
                    foiAjustado = false,
                    intervaloRealMinutos = 0,
                    intervaloConsideradoMinutos = 0,
                    motivoAjuste = null
                )
            } else {
                calcularParaIntervaloPrincipal(
                    ponto = ponto,
                    intervaloPrincipal =
                        intervaloPrincipal,
                    intervaloMinimoMinutos =
                        intervaloMinimoMinutos,
                    toleranciaMinutos =
                        toleranciaMinutos
                )
            }
        }
    }

    private fun calcularParaIntervaloPrincipal(
        ponto: Ponto,
        intervaloPrincipal:
        SelecionarIntervaloPrincipal.Resultado,
        intervaloMinimoMinutos: Int,
        toleranciaMinutos: Int
    ): ResultadoTolerancia {
        val intervaloReal =
            intervaloPrincipal.intervaloRealMinutos

        val limiteMaximo =
            intervaloMinimoMinutos +
                    toleranciaMinutos.coerceAtLeast(0)

        val deveAjustar =
            toleranciaMinutos > 0 &&
                    intervaloReal >
                    intervaloMinimoMinutos &&
                    intervaloReal <= limiteMaximo

        if (!deveAjustar) {
            return ResultadoTolerancia(
                pontoOriginal = ponto,
                horaConsiderada = null,
                foiAjustado = false,
                intervaloRealMinutos =
                    intervaloReal.toLong(),
                intervaloConsideradoMinutos =
                    intervaloReal.toLong(),
                motivoAjuste = when {
                    intervaloReal ==
                            intervaloMinimoMinutos ->
                        "Intervalo mínimo cumprido sem necessidade de ajuste"

                    toleranciaMinutos <= 0 ->
                        "Tolerância desativada"

                    intervaloReal > limiteMaximo ->
                        "Intervalo principal excedeu a tolerância"

                    else -> null
                }
            )
        }

        val horaConsiderada =
            intervaloPrincipal.saida.dataHora
                .plusMinutes(
                    intervaloMinimoMinutos.toLong()
                )
                .toLocalTime()

        return ResultadoTolerancia(
            pontoOriginal = ponto,
            horaConsiderada = horaConsiderada,
            foiAjustado = true,
            intervaloRealMinutos =
                intervaloReal.toLong(),
            intervaloConsideradoMinutos =
                intervaloMinimoMinutos.toLong(),
            motivoAjuste =
                "Intervalo principal de ${intervaloReal}min " +
                        "ajustado para ${intervaloMinimoMinutos}min"
        )
    }

    /**
     * Cálculo isolado de um par.
     *
     * Este método não escolhe o intervalo principal do dia. Ele deve ser
     * usado apenas quando o chamador já sabe que o par é o intervalo
     * principal.
     */
    fun calcularParaPonto(
        saidaIntervalo: Ponto,
        voltaIntervalo: Ponto,
        intervaloMinimoMinutos: Int,
        toleranciaMinutos: Int
    ): ResultadoTolerancia {
        val intervaloRealMinutos =
            Duration.between(
                saidaIntervalo.dataHora,
                voltaIntervalo.dataHora
            )
                .toMinutes()

        val limiteMaximoMinutos =
            intervaloMinimoMinutos +
                    toleranciaMinutos.coerceAtLeast(0)

        val deveAjustar =
            toleranciaMinutos > 0 &&
                    intervaloRealMinutos >
                    intervaloMinimoMinutos &&
                    intervaloRealMinutos <=
                    limiteMaximoMinutos

        return if (deveAjustar) {
            val horaConsiderada =
                saidaIntervalo.dataHora
                    .plusMinutes(
                        intervaloMinimoMinutos.toLong()
                    )
                    .toLocalTime()

            ResultadoTolerancia(
                pontoOriginal = voltaIntervalo,
                horaConsiderada = horaConsiderada,
                foiAjustado = true,
                intervaloRealMinutos =
                    intervaloRealMinutos,
                intervaloConsideradoMinutos =
                    intervaloMinimoMinutos.toLong(),
                motivoAjuste =
                    "Intervalo ajustado de " +
                            "${intervaloRealMinutos}min para " +
                            "${intervaloMinimoMinutos}min"
            )
        } else {
            ResultadoTolerancia(
                pontoOriginal = voltaIntervalo,
                horaConsiderada = null,
                foiAjustado = false,
                intervaloRealMinutos =
                    intervaloRealMinutos,
                intervaloConsideradoMinutos =
                    intervaloRealMinutos,
                motivoAjuste = if (
                    intervaloRealMinutos >
                    limiteMaximoMinutos
                ) {
                    "Intervalo excedeu tolerância"
                } else {
                    null
                }
            )
        }
    }
}
