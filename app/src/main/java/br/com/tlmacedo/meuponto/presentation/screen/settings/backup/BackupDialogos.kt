package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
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
        title = { Text(stringResource(R.string.backup_restaurar_backup, provedor)) },
        text = {
            val data = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(backup.modifiedTime),
                ZoneId.systemDefault()
            )
                .format(DateFormatters.DATA_HORA)
            Text(stringResource(R.string.backup_voce_vai_restaurar_o_backup, data))
        },
        confirmButton = { Button(onClick = { onConfirm(backup.id) }) { Text(stringResource(R.string.backup_restaurar_agora)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.backup_cancelar)) } }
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
        title = { Text(stringResource(R.string.backup_excluir_backup_2, provedor)) },
        text = {
            val data = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(backup.modifiedTime),
                ZoneId.systemDefault()
            )
                .format(DateFormatters.DATA_HORA)
            Text(stringResource(R.string.backup_voce_vai_excluir_permanentemente_o, data, provedor))
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(backup.id) },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(stringResource(R.string.backup_excluir_backup)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.backup_cancelar)) } }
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
        title = { Text(stringResource(R.string.backup_excluir_todos_os_backups, provedor)) },
        text = { Text(stringResource(R.string.backup_voce_vai_excluir_permanentemente_todos, provedor)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(stringResource(R.string.backup_excluir_todos)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.backup_cancelar)) } }
    )
}
