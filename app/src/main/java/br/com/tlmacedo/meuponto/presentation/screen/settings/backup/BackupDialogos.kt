package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@Composable
internal fun ConfirmRestaurarDialog(
    backup: CloudFile?,
    provedor: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (backup == null) return
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(IconesApp.Restaurar, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Restaurar backup — $provedor") },
        text = {
            val data = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(backup.modifiedTime),
                ZoneId.systemDefault()
            )
                .format(DateFormatters.DATA_HORA)
            Text("Você vai restaurar o backup de $data.\n\nTodos os dados atuais do app serão substituídos.\n\nEssa ação não pode ser desfeita.")
        },
        confirmButton = { Button(onClick = { onConfirm(backup.id) }) { Text("Restaurar agora") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
internal fun ConfirmExcluirCloudDialog(
    backup: CloudFile?,
    provedor: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (backup == null) return
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(IconesApp.LimparTudo, null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Excluir backup — $provedor") },
        text = {
            val data = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(backup.modifiedTime),
                ZoneId.systemDefault()
            )
                .format(DateFormatters.DATA_HORA)
            Text("Você vai excluir permanentemente o backup de $data em $provedor.")
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(backup.id) },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Excluir backup") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
internal fun ConfirmExcluirTudoDialog(
    provedor: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(IconesApp.LimparTudo, null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Excluir todos os backups — $provedor") },
        text = { Text("Você vai excluir permanentemente todos os backups armazenados em $provedor.") },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Excluir todos") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
