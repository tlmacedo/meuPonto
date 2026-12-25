package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import android.net.Uri
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Estado dos diálogos e modais da tela de backup (o que está aberto e qual item está
 * selecionado). Concentrado aqui para a tela principal e o host dos diálogos
 * compartilharem o mesmo estado.
 */
@Stable
internal class BackupTelaDialogos {
    var uriBackupParaImportar by mutableStateOf<Uri?>(null)
    var showConfirmLimpeza by mutableStateOf(false)
    var backupParaRestaurar by mutableStateOf<CloudFile?>(null)
    var backupParaExcluirNuvem by mutableStateOf<CloudFile?>(null)
    var showConfirmExcluirTudoNuvem by mutableStateOf(false)
    var backupParaRestaurarDropbox by mutableStateOf<CloudFile?>(null)
    var backupParaExcluirDropbox by mutableStateOf<CloudFile?>(null)
    var showConfirmExcluirTudoDropbox by mutableStateOf(false)
    var backupParaRestaurarOneDrive by mutableStateOf<CloudFile?>(null)
    var backupParaExcluirOneDrive by mutableStateOf<CloudFile?>(null)
    var showConfirmExcluirTudoOneDrive by mutableStateOf(false)
    var backupLocalParaRestaurar by mutableStateOf<LocalBackupFile?>(null)
    var showConfirmExcluirTudo by mutableStateOf(false)
    var backupLocalParaExcluir by mutableStateOf<LocalBackupFile?>(null)
    var showBackupsLocaisModal by mutableStateOf(false)
    var showAjudaBackupsTooltip by mutableStateOf(false)
    var backupLocalParaDetalhes by mutableStateOf<LocalBackupFile?>(null)
}

/** Renderiza todos os diálogos e modais controlados por [BackupTelaDialogos]. */
@Composable
internal fun BackupTelaDialogos.BackupDialogosTela(
    uiState: BackupUiState,
    viewModel: BackupViewModel
) {
    val context = LocalContext.current
    // ── Dialogs ──────────────────────────────────────────────────────────────

    if (showConfirmLimpeza) {
        ThemedAlertDialog(
            onDismissRequest = { showConfirmLimpeza = false },
            icon = {
                Icon(
                    IconesApp.LimparTudo,
                    null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Limpar Dados Antigos") },
            text = {
                Text("Esta ação removerá registros de ponto anteriores a ${uiState.mesesParaLimpeza} meses atrás.\n\nRecomendamos fazer um backup antes de prosseguir.\n\nEsta ação NÃO pode ser desfeita.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmLimpeza =
                            false; viewModel.onAction(BackupAction.LimparDadosAntigos)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Limpar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConfirmLimpeza = false
                }) { Text("Cancelar") }
            }
        )
    }

    ConfirmRestaurarDialog(
        backup = backupParaRestaurar, provedor = "Google Drive",
        onConfirm = {
            viewModel.onAction(BackupAction.RestaurarBackupNuvem(it)); backupParaRestaurar = null
        },
        onDismiss = { backupParaRestaurar = null })

    ConfirmExcluirCloudDialog(
        backup = backupParaExcluirNuvem, provedor = "Google Drive",
        onConfirm = {
            viewModel.onAction(BackupAction.ExcluirBackupNuvem(it)); backupParaExcluirNuvem = null
        },
        onDismiss = { backupParaExcluirNuvem = null })

    if (showConfirmExcluirTudoNuvem) {
        ConfirmExcluirTudoDialog(
            provedor = "Google Drive",
            onConfirm = {
                showConfirmExcluirTudoNuvem =
                    false; viewModel.onAction(BackupAction.ExcluirTodosBackupsNuvem)
            },
            onDismiss = { showConfirmExcluirTudoNuvem = false })
    }

    ConfirmRestaurarDialog(
        backup = backupParaRestaurarDropbox, provedor = "Dropbox",
        onConfirm = {
            viewModel.onAction(BackupAction.RestaurarBackupDropbox(it)); backupParaRestaurarDropbox =
            null
        },
        onDismiss = { backupParaRestaurarDropbox = null })

    ConfirmExcluirCloudDialog(
        backup = backupParaExcluirDropbox, provedor = "Dropbox",
        onConfirm = {
            viewModel.onAction(BackupAction.ExcluirBackupDropbox(it)); backupParaExcluirDropbox =
            null
        },
        onDismiss = { backupParaExcluirDropbox = null })

    if (showConfirmExcluirTudoDropbox) {
        ConfirmExcluirTudoDialog(
            provedor = "Dropbox",
            onConfirm = {
                showConfirmExcluirTudoDropbox =
                    false; viewModel.onAction(BackupAction.ExcluirTodosBackupsDropbox)
            },
            onDismiss = { showConfirmExcluirTudoDropbox = false })
    }

    ConfirmRestaurarDialog(
        backup = backupParaRestaurarOneDrive, provedor = "OneDrive",
        onConfirm = {
            viewModel.onAction(BackupAction.RestaurarBackupOneDrive(it)); backupParaRestaurarOneDrive =
            null
        },
        onDismiss = { backupParaRestaurarOneDrive = null })

    ConfirmExcluirCloudDialog(
        backup = backupParaExcluirOneDrive, provedor = "OneDrive",
        onConfirm = {
            viewModel.onAction(BackupAction.ExcluirBackupOneDrive(it)); backupParaExcluirOneDrive =
            null
        },
        onDismiss = { backupParaExcluirOneDrive = null })

    if (showConfirmExcluirTudoOneDrive) {
        ConfirmExcluirTudoDialog(
            provedor = "OneDrive",
            onConfirm = {
                showConfirmExcluirTudoOneDrive =
                    false; viewModel.onAction(BackupAction.ExcluirTodosBackupsOneDrive)
            },
            onDismiss = { showConfirmExcluirTudoOneDrive = false })
    }

    if (uriBackupParaImportar != null) {
        ThemedAlertDialog(
            onDismissRequest = { uriBackupParaImportar = null },
            icon = { Icon(IconesApp.Restaurar, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Importar Backup de Arquivo") },
            text = {
                Text("Deseja importar este arquivo de backup?\n\nIsso substituirá banco, imagens, logos e preferências restauráveis do aplicativo.\n\nEsta ação NÃO pode ser desfeita.")
            },
            confirmButton = {
                Button(onClick = {
                    val uri = uriBackupParaImportar!!
                    uriBackupParaImportar = null
                    context.contentResolver.openInputStream(uri)?.let { inputStream ->
                        viewModel.onAction(BackupAction.ImportarBackup(inputStream))
                    }
                }) { Text("Importar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    uriBackupParaImportar = null
                }) { Text("Cancelar") }
            }
        )
    }

    if (backupLocalParaRestaurar != null) {
        ThemedAlertDialog(
            onDismissRequest = { backupLocalParaRestaurar = null },
            icon = { Icon(IconesApp.Restaurar, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Restaurar Backup Local") },
            text = {
                val data = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(backupLocalParaRestaurar!!.dataCriacao),
                    ZoneId.systemDefault()
                )
                    .format(DateFormatters.DATA_HORA)
                Text("Deseja restaurar o pacote interno de $data?\n\nIsso substituirá banco, imagens, logos e preferências restauráveis do aplicativo.\n\nEsta ação NÃO pode ser desfeita.")
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.onAction(
                        BackupAction.RestaurarBackupLocal(
                            backupLocalParaRestaurar!!.nome
                        )
                    ); backupLocalParaRestaurar = null
                }) { Text("Restaurar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    backupLocalParaRestaurar = null
                }) { Text("Cancelar") }
            }
        )
    }

    if (showConfirmExcluirTudo) {
        ThemedAlertDialog(
            onDismissRequest = { showConfirmExcluirTudo = false },
            icon = {
                Icon(
                    IconesApp.LimparTudo,
                    null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Excluir Todos os Backups") },
            text = { Text("Deseja excluir permanentemente todos os arquivos de backup local deste emprego?\n\nEsta ação não pode ser desfeita.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmExcluirTudo =
                            false; viewModel.onAction(BackupAction.ExcluirTodosBackupsLocais)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Excluir Tudo") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConfirmExcluirTudo = false
                }) { Text("Cancelar") }
            }
        )
    }

    if (backupLocalParaExcluir != null) {
        ThemedAlertDialog(
            onDismissRequest = { backupLocalParaExcluir = null },
            icon = {
                Icon(
                    IconesApp.LimparTudo,
                    null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Excluir Backup") },
            text = { Text("Deseja excluir o arquivo '${backupLocalParaExcluir!!.nome}'?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onAction(
                            BackupAction.ExcluirBackupLocal(
                                backupLocalParaExcluir!!.nome
                            )
                        ); backupLocalParaExcluir = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = {
                    backupLocalParaExcluir = null
                }) { Text("Cancelar") }
            }
        )
    }

    // ── Scaffold ─────────────────────────────────────────────────────────────

    if (showBackupsLocaisModal) {
        BackupsLocaisModal(
            backups = uiState.backupsLocais,
            onDismiss = { showBackupsLocaisModal = false },
            onInfo = { backup ->
                showBackupsLocaisModal = false
                backupLocalParaDetalhes = backup
            },
            onRestaurar = { backup ->
                showBackupsLocaisModal = false
                backupLocalParaRestaurar = backup
            },
            onExcluir = { backup ->
                showBackupsLocaisModal = false
                backupLocalParaExcluir = backup
            },
            onLimparTodos = {
                showBackupsLocaisModal = false
                showConfirmExcluirTudo = true
            }
        )
    }

    if (backupLocalParaDetalhes != null) {
        BackupLocalDetalhesDialog(
            backup = backupLocalParaDetalhes!!,
            totalBackups = uiState.backupsLocais.size,
            tamanhoTotalBackups = uiState.backupsLocais.sumOf { it.tamanho },
            onDismiss = { backupLocalParaDetalhes = null },
            onValidar = { backup ->
                viewModel.onAction(BackupAction.TestarIntegridadeLocal(backup.nome))
            },
            onRestaurar = { backup ->
                backupLocalParaDetalhes = null
                backupLocalParaRestaurar = backup
            },
            onExcluir = { backup ->
                backupLocalParaDetalhes = null
                backupLocalParaExcluir = backup
            }
        )
    }

    if (showAjudaBackupsTooltip) {
        BackupsValidacaoTooltipDialog(
            onDismiss = { showAjudaBackupsTooltip = false }
        )
    }
}
