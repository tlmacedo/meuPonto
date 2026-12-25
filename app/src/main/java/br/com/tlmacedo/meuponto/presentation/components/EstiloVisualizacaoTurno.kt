// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/EstiloVisualizacaoTurno.kt
package br.com.tlmacedo.meuponto.presentation.components
import br.com.tlmacedo.meuponto.R
import androidx.annotation.StringRes

/**
 * Estilo visual usado para renderizar os turnos (Entrada/Saída) na Home.
 *
 * Puramente de apresentação: não afeta nenhum cálculo de jornada/banco de horas,
 * apenas como [br.com.tlmacedo.meuponto.domain.model.IntervaloPonto] é desenhado.
 */
enum class EstiloVisualizacaoTurno(
    val key: String,
    @StringRes val titulo: Int,
    @StringRes val subtitulo: Int
) {
    TIMELINE(
        key = "timeline",
        titulo = R.string.comp_linha_do_tempo,
        subtitulo = R.string.comp_turnos_conectados_por_uma_linha_continua
    ),

    BLOCOS(
        key = "blocos",
        titulo = R.string.comp_blocos,
        subtitulo = R.string.comp_cada_turno_em_um_card_separado
    );

    companion object {
        fun fromKey(key: String?): EstiloVisualizacaoTurno =
            entries.firstOrNull { it.key == key } ?: TIMELINE
    }
}
