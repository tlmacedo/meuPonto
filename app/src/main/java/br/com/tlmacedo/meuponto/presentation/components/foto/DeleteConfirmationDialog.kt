// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/foto/DeleteConfirmationDialog.kt
package br.com.tlmacedo.meuponto.presentation.components.foto

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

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
                imageVector = IconesApp.Alerta,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(stringResource(R.string.comp_excluir_comprovante))
        },
        text = {
            Text(
                stringResource(R.string.comp_esta_acao_nao_pode_ser_desfeita)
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
                Text(stringResource(R.string.comp_excluir_2))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.comp_cancelar))
            }
        }
    )
}
