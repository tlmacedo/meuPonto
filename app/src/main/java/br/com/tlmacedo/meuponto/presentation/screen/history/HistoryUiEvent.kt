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

    /** Pede à tela para rolar até [data] (depois de "Hoje" ou de ir para um mês). */
    data class RolarParaData(val data: java.time.LocalDate) : HistoryUiEvent
}
