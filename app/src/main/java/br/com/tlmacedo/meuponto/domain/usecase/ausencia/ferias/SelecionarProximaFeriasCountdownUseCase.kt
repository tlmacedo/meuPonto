package br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Estado derivado para o contador de férias.
 *
 * Os textos saem por chave (C-88); quem mostra resolve com `tituloTexto`, `periodoTexto` e `detalheTexto`
 * (`core/texto/rotulos/RotulosAusencia.kt`).
 *
 * @property periodoAquisitivoGravado texto do período aquisitivo como está gravado na ausência (não muda de idioma)
 * @property periodoAquisitivoCalculado "PA início a fim", usado só quando não há texto gravado
 */
data class FeriasCountdown(
    val ausencia: Ausencia,
    val diasRestantes: Long,
    val titulo: TextoDominio,
    val periodo: TextoDominio,
    val periodoAquisitivoGravado: String? = null,
    val periodoAquisitivoCalculado: TextoDominio? = null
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
    val titulo = if (dias == 1L) TextoAusencia.FERIAS_COMECAM_AMANHA.texto() else TextoAusencia.FERIAS_EM_DIAS.texto(dias)
    val periodo = TextoAusencia.FERIAS_PERIODO.texto(
        ausencia.dataInicio.format(DateFormatters.DATA),
        ausencia.dataFim.format(DateFormatters.DATA)
    )
    val periodoAquisitivoCalculado = ausencia.dataInicioPeriodoAquisitivo?.let { inicio ->
        ausencia.dataFimPeriodoAquisitivo?.let { fim ->
            TextoAusencia.FERIAS_PERIODO_AQUISITIVO.texto(inicio.format(DateFormatters.DATA), fim.format(DateFormatters.DATA))
        }
    }

    return FeriasCountdown(
        ausencia = ausencia,
        diasRestantes = dias,
        titulo = titulo,
        periodo = periodo,
        periodoAquisitivoGravado = ausencia.periodoAquisitivo,
        periodoAquisitivoCalculado = periodoAquisitivoCalculado
    )
}
