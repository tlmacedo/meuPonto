package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.formatarTamanho
import br.com.tlmacedo.meuponto.util.pluralizar
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
        icon = {
            Icon(
                IconesApp.Dados,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Backups na pasta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${pluralizar(backups.size, "backup", "backups")} • ${
                        backups.sumOf { it.tamanho }.formatarTamanho()
                    } no total",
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        },
        dismissButton = {
            if (backups.size > 1) {
                TextButton(onClick = onLimparTodos) {
                    Text("Limpar todos", color = MaterialTheme.colorScheme.error)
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
    val dataFormatada = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").format(
        Instant.ofEpochMilli(backup.dataCriacao)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemedIconTile(
                icon = IconesApp.Dados,
                tint = MaterialTheme.colorScheme.primary,
                size = 38.dp,
                iconSize = 19.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = dataFormatada,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = backup.tamanho.formatarTamanho(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = backup.nome,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            BackupLocalActionsRow(
                backup = backup,
                onInfo = onInfo,
                onRestaurar = onRestaurar,
                onExcluir = onExcluir
            )
        }
    }
}

@Composable
internal fun BackupLocalActionsRow(
    backup: LocalBackupFile,
    onInfo: (LocalBackupFile) -> Unit,
    onRestaurar: (LocalBackupFile) -> Unit,
    onExcluir: (LocalBackupFile) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { onInfo(backup) },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                IconesApp.Informacao,
                contentDescription = "Verificar backup",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = { onRestaurar(backup) },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                IconesApp.Restaurar,
                contentDescription = "Restaurar backup",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = { onExcluir(backup) },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                IconesApp.LimparTudo,
                contentDescription = "Excluir backup",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
