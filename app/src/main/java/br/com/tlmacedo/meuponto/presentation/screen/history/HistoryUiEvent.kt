// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryUiEvent.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

/**
 * Eventos únicos emitidos pelo [HistoryViewModel] para a tela de Histórico.
 */
sealed interface HistoryUiEvent {
    /** Abre o compartilhamento do CSV gerado, salvo como [nomeArquivo]. */
    data class CompartilharCsv(val csv: String, val nomeArquivo: String) : HistoryUiEvent

    /** Mostra [texto] ao usuário (snackbar). */
    data class MostrarMensagem(val texto: String) : HistoryUiEvent
}
