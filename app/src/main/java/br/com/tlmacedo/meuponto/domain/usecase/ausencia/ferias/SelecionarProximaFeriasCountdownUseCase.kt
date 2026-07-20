package br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Estado derivado para o contador de férias.
 */
data class FeriasCountdown(
    val ausencia: Ausencia,
    val diasRestantes: Long,
    val titulo: String,
    val periodo: String,
    val detalhe: String?
)

/**
 * Seleciona a próxima férias válida para contador.
 *
 * Regra do chamado:
 * - mesmo emprego ativo;
 * - ausência ativa;
 * - tipo Férias;
 * - opt-in habilitado;
 * - início futuro, ou seja, o card some quando o dia de referência chega no início das férias;
 * - empate estável por data inicial e ID.
 */
fun selecionarProximaFeriasCountdown(
    ausencias: List<Ausencia>,
    empregoId: Long,
    hoje: LocalDate = LocalDate.now()
): FeriasCountdown? {
    val ausencia = ausencias
        .asSequence()
        .filter { it.empregoId == empregoId }
        .filter { it.ativo }
        .filter { it.tipo == TipoAusencia.Ferias }
        .filter { it.exibirContadorFerias }
        .filter { it.dataInicio.isAfter(hoje) }
        .sortedWith(compareBy<Ausencia> { it.dataInicio }.thenBy { it.id })
        .firstOrNull()
        ?: return null

    val dias = ChronoUnit.DAYS.between(hoje, ausencia.dataInicio)
    val titulo = if (dias == 1L) "Férias começam amanhã" else "Férias em $dias dias"
    val periodo = "${ausencia.dataInicio.format(DateFormatters.DATA)} até ${
        ausencia.dataFim.format(DateFormatters.DATA)
    }"
    val detalhe = ausencia.periodoAquisitivo
        ?: ausencia.dataInicioPeriodoAquisitivo?.let { inicio ->
            ausencia.dataFimPeriodoAquisitivo?.let { fim ->
                "PA ${inicio.format(DateFormatters.DATA)} a ${fim.format(DateFormatters.DATA)}"
            }
        }

    return FeriasCountdown(
        ausencia = ausencia,
        diasRestantes = dias,
        titulo = titulo,
        periodo = periodo,
        detalhe = detalhe
    )
}
