package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.formatarTamanho

@Composable
internal fun BackupsLocaisModal(
    backups: List<LocalBackupFile>,
    onDismiss: () -> Unit,
    onInfo: (LocalBackupFile) -> Unit,
    onRestaurar: (LocalBackupFile) -> Unit,
    onExcluir: (LocalBackupFile) -> Unit,
    onLimparTodos: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        corpoRola = false, // o corpo tem uma LazyColumn
        icon = {
            Icon(
                IconesApp.Dados,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(stringResource(R.string.backup_backups_na_pasta)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(
                        R.string.backup_no_total,
                        pluralStringResource(R.plurals.backup_backups, formaPlural(backups.size), backups.size),
                        backups.sumOf { it.tamanho }.formatarTamanho(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ThemedOutlinedSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(backups.size) { index ->
                            val backup = backups[index]
                            // A chave prende o menu ⋮ ao arquivo: se a lista atualizar, ele não passa a agir sobre outro.
                            key(backup) {
                                BackupLocalModalRow(
                                    backup = backup,
                                    onInfo = onInfo,
                                    onRestaurar = onRestaurar,
                                    onExcluir = onExcluir
                                )

                                if (index < backups.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        thickness = 0.8.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.backup_fechar))
            }
        },
        dismissButton = {
            if (backups.size > 1) {
                TextButton(onClick = onLimparTodos) {
                    Text(stringResource(R.string.backup_limpar_todos), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}

@Composable
internal fun BackupLocalModalRow(
    backup: LocalBackupFile,
    onInfo: (LocalBackupFile) -> Unit,
    onRestaurar: (LocalBackupFile) -> Unit,
    onExcluir: (LocalBackupFile) -> Unit
) {
    val dataFormatada = formatarInstanteBackup(backup.dataCriacao, DateFormatters.DATA_HORA)
    LinhaBackupComMenu(
        titulo = dataFormatada,
        detalhes = listOf(backup.tamanho.formatarTamanho(), backup.nome),
        nomeDoMenu = stringResource(R.string.backup_backup_de, dataFormatada),
    ) { fechar ->
        ItensMenuBackupLocal(backup, fechar, onInfo, onRestaurar, onExcluir)
    }
}
