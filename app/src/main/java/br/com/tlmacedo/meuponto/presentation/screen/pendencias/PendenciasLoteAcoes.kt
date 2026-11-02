// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciasLoteAcoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Botão "Resolver em lote": só aparece quando há dia pendente sem justificativa no mês. */
@Composable
internal fun PendenciasLoteAcoes(visivel: Boolean, onClick: () -> Unit) {
    if (!visivel) return
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text("Resolver em lote", maxLines = 2, softWrap = true, textAlign = TextAlign.Center)
    }
}

/** Mostra a mensagem; com [comDesfazer], oferece a ação e devolve true se foi tocada. */
internal suspend fun SnackbarHostState.mostrarComDesfazer(mensagem: String, comDesfazer: Boolean): Boolean =
    showSnackbar(
        message = mensagem,
        actionLabel = if (comDesfazer) "Desfazer" else null,
        duration = if (comDesfazer) SnackbarDuration.Long else SnackbarDuration.Short
    ) == SnackbarResult.ActionPerformed
