// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/MensagemErroAnunciada.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/**
 * Mensagem de erro/validação em linha, anunciada pelo leitor de tela (região ao vivo).
 * Não desenha nada quando [texto] é nulo.
 */
@Composable
fun MensagemErroAnunciada(texto: String?) {
    if (texto == null) return
    Text(
        text = texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}
