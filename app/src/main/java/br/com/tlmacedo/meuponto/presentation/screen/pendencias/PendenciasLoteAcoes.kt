// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciasLoteAcoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario

/** Botão "Resolver em lote": só aparece quando há dia pendente sem justificativa no mês. */
@Composable
internal fun PendenciasLoteAcoes(visivel: Boolean, onClick: () -> Unit) {
    if (!visivel) return
    BotaoSecundario(
        texto = "Resolver em lote",
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Mostra a mensagem; com [comDesfazer], oferece a ação e devolve true se foi tocada. */
internal suspend fun SnackbarHostState.mostrarComDesfazer(mensagem: String, comDesfazer: Boolean): Boolean =
    showSnackbar(
        message = mensagem,
        actionLabel = if (comDesfazer) "Desfazer" else null,
        duration = if (comDesfazer) SnackbarDuration.Long else SnackbarDuration.Short
    ) == SnackbarResult.ActionPerformed
