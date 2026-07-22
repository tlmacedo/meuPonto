package br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias

import br.com.tlmacedo.meuponto.domain.usecase.feriado.VerificarDiaEspecialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

/**
 * Contagem regressiva até o horário normal de saída do último dia útil
 * anterior ao início de um período de férias.
 */
data class ContagemRegressivaPreFerias(
    val instanteAlvo: LocalDateTime,
    val diasRestantes: Long,
    val segundosRestantesNoDia: Long
)

/**
 * Reutilizável em qualquer tela do app (não é exclusivo de widget): calcula
 * quanto falta até o horário normal de saída do último dia útil antes do
 * início de um período de férias.
 */
class CalcularContagemRegressivaPreFeriasUseCase @Inject constructor(
    private val verificarDiaEspecialUseCase: VerificarDiaEspecialUseCase,
    private val obterContextoJornadaDiaUseCase: ObterContextoJornadaDiaUseCase
) {
    companion object {
        private const val LIMITE_DIAS_BUSCA = 30
    }

    suspend operator fun invoke(
        empregoId: Long,
        dataInicioFerias: LocalDate,
        agora: LocalDateTime = LocalDateTime.now()
    ): ContagemRegressivaPreFerias? {
        var candidata = dataInicioFerias.minusDays(1)
        var tentativas = 0
        var primeiroDiaUtil: LocalDate? = null

        while (tentativas < LIMITE_DIAS_BUSCA) {
            val diaEspecial = try {
                verificarDiaEspecialUseCase(candidata, empregoId)
            } catch (e: Exception) {
                null
            }

            if (diaEspecial?.isDiaUtil == true) {
                if (primeiroDiaUtil == null) primeiroDiaUtil = candidata

                val saidaIdeal = try {
                    (obterContextoJornadaDiaUseCase(empregoId, candidata)
                            as? ObterContextoJornadaDiaUseCase.Resultado.Sucesso)
                        ?.contexto?.saidaIdeal
                } catch (e: Exception) {
                    null
                }

                if (saidaIdeal != null) {
                    return montarResultado(LocalDateTime.of(candidata, saidaIdeal), agora)
                }
            }

            candidata = candidata.minusDays(1)
            tentativas++
        }

        val diaFallback = primeiroDiaUtil ?: dataInicioFerias.minusDays(1)
        return montarResultado(LocalDateTime.of(diaFallback, LocalTime.MAX), agora)
    }

    private fun montarResultado(
        instanteAlvo: LocalDateTime,
        agora: LocalDateTime
    ): ContagemRegressivaPreFerias? {
        val restante = Duration.between(agora, instanteAlvo)
        if (restante.isNegative || restante.isZero) return null

        val dias = restante.toDays()
        val segundosRestantesNoDia = restante.seconds - dias * 86_400L
        return ContagemRegressivaPreFerias(
            instanteAlvo = instanteAlvo,
            diasRestantes = dias,
            segundosRestantesNoDia = segundosRestantesNoDia
        )
    }
}
