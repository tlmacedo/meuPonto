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

    private companion object {
        /**
         * O Meu Ponto suporta no máximo oito turnos no mesmo dia.
         *
         * Cada turno completo possui uma entrada e uma saída. Portanto, oito
         * turnos correspondem a dezesseis registros. Quinze registros
         * representam sete turnos completos e o oitavo turno em andamento.
         */
        const val MAX_TURNOS_POR_DIA = 8
        const val MAX_REGISTROS_POR_DIA = MAX_TURNOS_POR_DIA * 2
    }

    operator fun invoke(
        pontosRegistrados: List<Ponto>,
        contextoJornadaDia: ContextoJornadaDia
    ): PrevisaoPontos {
        if (pontosRegistrados.isEmpty()) return PrevisaoPontos()

        if (contextoJornadaDia.jornadaDoDiaMinutos <= 0) {
            return PrevisaoPontos()
        }

        /*
         * Não é seguro calcular uma previsão parcial quando o dia ultrapassa
         * o limite funcional de oito turnos. Nenhum ponto é descartado ou
         * ignorado silenciosamente.
         */
        if (pontosRegistrados.size > MAX_REGISTROS_POR_DIA) {
            return PrevisaoPontos()
        }

        val pontosOrdenados =
            pontosRegistrados.sortedBy { it.dataHora }

        /*
         * horaEfetiva apenas consulta o horário já calculado no ponto.
         *
         * Quando existe tolerância aplicada, ela fornece a hora considerada.
         * Este use case não cria, altera ou recalcula tolerância.
         */
        val horariosEfetivos =
            pontosOrdenados.map { it.horaEfetiva }

        val minutosTrabalhadosConcluidos =
            calcularMinutosTrabalhadosConcluidos(
                horariosEfetivos
            )

        val minutosRestantes = maxOf(
            0L,
            contextoJornadaDia.jornadaDoDiaMinutos.toLong() -
                    minutosTrabalhadosConcluidos
        )

        if (minutosRestantes == 0L) {
            return PrevisaoPontos()
        }

        val intervaloPrincipalCumprido =
            intervaloPrincipalFoiCumprido(
                horariosEfetivos = horariosEfetivos,
                intervaloMinimoMinutos =
                    contextoJornadaDia.intervaloMinimoMinutos
            )

        return if (horariosEfetivos.size % 2 == 0) {
            calcularPrevisaoDuranteIntervalo(
                horariosEfetivos = horariosEfetivos,
                minutosRestantes = minutosRestantes,
                intervaloPrincipalCumprido =
                    intervaloPrincipalCumprido,
                contexto = contextoJornadaDia
            )
        } else {
            calcularPrevisaoDuranteTurno(
                horariosEfetivos = horariosEfetivos,
                minutosRestantes = minutosRestantes,
                intervaloPrincipalCumprido =
                    intervaloPrincipalCumprido,
                contexto = contextoJornadaDia
            )
        }
    }

    /**
     * Calcula a previsão quando existe um turno aberto.
     *
     * Se o intervalo principal já foi realizado, o trabalho restante começa
     * na hora efetiva da última entrada. Isso permite que uma hora considerada
     * por tolerância seja respeitada sem modificar a regra de tolerância.
     */
    private fun calcularPrevisaoDuranteTurno(
        horariosEfetivos: List<LocalTime>,
        minutosRestantes: Long,
        intervaloPrincipalCumprido: Boolean,
        contexto: ContextoJornadaDia
    ): PrevisaoPontos {
        val entradaTurnoAtual = horariosEfetivos.last()

        if (
            intervaloPrincipalCumprido ||
            contexto.intervaloMinimoMinutos <= 0
        ) {
            return PrevisaoPontos(
                saidaShiftAtual =
                    entradaTurnoAtual.plusMinutes(minutosRestantes)
            )
        }

        /*
         * O intervalo mínimo é indivisível.
         *
         * Pausas curtas anteriores não diminuem sua duração. Enquanto nenhum
         * intervalo contínuo atingir o mínimo configurado, a previsão final
         * reserva o intervalo mínimo completo.
         */
        val intervaloMinimo =
            contexto.intervaloMinimoMinutos.toLong()

        val saidaFinalComIntervaloPendente =
            entradaTurnoAtual.plusMinutes(
                minutosRestantes + intervaloMinimo
            )

        val saidaAlmocoPrevista =
            calcularSaidaAlmocoPrevista(
                primeiraEntrada = horariosEfetivos.first(),
                entradaTurnoAtual = entradaTurnoAtual,
                contexto = contexto
            )

        /*
         * Quando a saída planejada para o intervalo principal ainda está à
         * frente, a previsão pode informar tanto o próximo horário de almoço
         * quanto o turno posterior.
         */
        if (saidaAlmocoPrevista != null) {
            val minutosAteAlmoco = maxOf(
                0L,
                ChronoUnit.MINUTES.between(
                    entradaTurnoAtual,
                    saidaAlmocoPrevista
                )
            )

            val trabalhoDepoisAlmoco = maxOf(
                0L,
                minutosRestantes - minutosAteAlmoco
            )

            val voltaAlmocoPrevista =
                saidaAlmocoPrevista.plusMinutes(intervaloMinimo)

            val saidaFinalPrevista =
                voltaAlmocoPrevista.plusMinutes(
                    trabalhoDepoisAlmoco
                )

            return PrevisaoPontos(
                saidaShiftAtual = saidaAlmocoPrevista,
                proximosShifts = listOf(
                    PrevisaoShift(
                        horaEntrada = voltaAlmocoPrevista,
                        horaSaida = saidaFinalPrevista
                    )
                )
            )
        }

        return PrevisaoPontos(
            saidaShiftAtual = saidaFinalComIntervaloPendente
        )
    }

    /**
     * Calcula a previsão quando o usuário está fora de um turno.
     *
     * Quando ainda não existe um intervalo principal válido, o intervalo
     * atualmente aberto é projetado com a duração mínima completa.
     */
    private fun calcularPrevisaoDuranteIntervalo(
        horariosEfetivos: List<LocalTime>,
        minutosRestantes: Long,
        intervaloPrincipalCumprido: Boolean,
        contexto: ContextoJornadaDia
    ): PrevisaoPontos {
        if (
            intervaloPrincipalCumprido ||
            contexto.intervaloMinimoMinutos <= 0
        ) {
            return PrevisaoPontos()
        }

        val saidaIntervaloAtual = horariosEfetivos.last()

        val voltaPrevista =
            saidaIntervaloAtual.plusMinutes(
                contexto.intervaloMinimoMinutos.toLong()
            )

        return PrevisaoPontos(
            saidaShiftAtual = null,
            proximosShifts = listOf(
                PrevisaoShift(
                    horaEntrada = voltaPrevista,
                    horaSaida =
                        voltaPrevista.plusMinutes(minutosRestantes)
                )
            )
        )
    }

    /**
     * Soma somente os turnos completos:
     *
     * registros 1 e 2
     * registros 3 e 4
     * registros 5 e 6
     *
     * O mesmo pareamento continua até os registros 15 e 16.
     * Um turno aberto não é somado porque sua duração ainda é uma previsão.
     */
    private fun calcularMinutosTrabalhadosConcluidos(
        horariosEfetivos: List<LocalTime>
    ): Long {
        var total = 0L
        var indiceEntrada = 0

        while (indiceEntrada + 1 < horariosEfetivos.size) {
            total += duracaoNaoNegativa(
                inicio = horariosEfetivos[indiceEntrada],
                fim = horariosEfetivos[indiceEntrada + 1]
            )

            indiceEntrada += 2
        }

        return total
    }

    /**
     * Verifica cada intervalo contínuo individualmente:
     *
     * registro 2 até registro 3
     * registro 4 até registro 5
     * registro 6 até registro 7
     *
     * Pausas diferentes nunca são somadas. O intervalo principal somente é
     * considerado cumprido quando um único período contínuo atinge o mínimo.
     */
    private fun intervaloPrincipalFoiCumprido(
        horariosEfetivos: List<LocalTime>,
        intervaloMinimoMinutos: Int
    ): Boolean {
        if (intervaloMinimoMinutos <= 0) return true

        var indiceSaida = 1

        while (indiceSaida + 1 < horariosEfetivos.size) {
            val duracaoIntervalo =
                duracaoNaoNegativa(
                    inicio = horariosEfetivos[indiceSaida],
                    fim = horariosEfetivos[indiceSaida + 1]
                )

            if (duracaoIntervalo >= intervaloMinimoMinutos) {
                return true
            }

            indiceSaida += 2
        }

        return false
    }

    /**
     * Mantém a previsão planejada de almoço quando ela ainda é futura em
     * relação ao turno atualmente aberto.
     */
    private fun calcularSaidaAlmocoPrevista(
        primeiraEntrada: LocalTime,
        entradaTurnoAtual: LocalTime,
        contexto: ContextoJornadaDia
    ): LocalTime? {
        val entradaIdeal =
            contexto.entradaIdeal ?: return null

        val saidaIntervaloIdeal =
            contexto.saidaIntervaloIdeal ?: return null

        val deslocamentoEntrada =
            ChronoUnit.MINUTES.between(
                entradaIdeal,
                primeiraEntrada
            )

        val saidaPrevista =
            saidaIntervaloIdeal.plusMinutes(
                deslocamentoEntrada
            )

        return saidaPrevista.takeIf {
            it.isAfter(entradaTurnoAtual)
        }
    }

    private fun duracaoNaoNegativa(
        inicio: LocalTime,
        fim: LocalTime
    ): Long = maxOf(
        0L,
        ChronoUnit.MINUTES.between(inicio, fim)
    )
}
