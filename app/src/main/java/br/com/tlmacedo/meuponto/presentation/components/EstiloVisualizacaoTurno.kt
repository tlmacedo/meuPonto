// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/EstiloVisualizacaoTurno.kt
package br.com.tlmacedo.meuponto.presentation.components

/**
 * Estilo visual usado para renderizar os turnos (Entrada/Saída) na Home.
 *
 * Puramente de apresentação: não afeta nenhum cálculo de jornada/banco de horas,
 * apenas como [br.com.tlmacedo.meuponto.domain.model.IntervaloPonto] é desenhado.
 */
enum class EstiloVisualizacaoTurno(
    val key: String,
    val titulo: String,
    val subtitulo: String
) {
    TIMELINE(
        key = "timeline",
        titulo = "Linha do tempo",
        subtitulo = "Turnos conectados por uma linha contínua"
    ),

    BLOCOS(
        key = "blocos",
        titulo = "Blocos",
        subtitulo = "Cada turno em um card separado, entrada acima e saída abaixo"
    );

    companion object {
        fun fromKey(key: String?): EstiloVisualizacaoTurno =
            entries.firstOrNull { it.key == key } ?: TIMELINE
    }
}
