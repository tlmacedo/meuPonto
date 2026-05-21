// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/foto/DeleteConfirmationDialog.kt
package br.com.tlmacedo.meuponto.presentation.components.foto

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog

/**
 * Diálogo de confirmação para exclusão de foto.
 *
 * @author Thiago
 * @since 10.0.0
 */
@Composable
fun DeleteConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text("Excluir Comprovante?")
        },
        text = {
            Text(
                "Esta ação não pode ser desfeita. " +
                        "A foto do comprovante será permanentemente excluída."
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Excluir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
