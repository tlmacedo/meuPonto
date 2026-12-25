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
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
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
            title = { Text(stringResource(R.string.backup_limpar_dados_antigos)) },
            text = {
                Text(stringResource(R.string.backup_esta_acao_removera_registros_de, uiState.mesesParaLimpeza))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmLimpeza =
                            false; viewModel.onAction(BackupAction.LimparDadosAntigos)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.backup_limpar)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConfirmLimpeza = false
                }) { Text(stringResource(R.string.backup_cancelar)) }
            }
        )
    }

    ConfirmRestaurarDialog(
        backup = backupParaRestaurar, provedor = stringResource(R.string.backup_google_drive),
        onConfirm = {
            viewModel.onAction(BackupAction.RestaurarBackupNuvem(it)); backupParaRestaurar = null
        },
        onDismiss = { backupParaRestaurar = null })

    ConfirmExcluirCloudDialog(
        backup = backupParaExcluirNuvem, provedor = stringResource(R.string.backup_google_drive),
        onConfirm = {
            viewModel.onAction(BackupAction.ExcluirBackupNuvem(it)); backupParaExcluirNuvem = null
        },
        onDismiss = { backupParaExcluirNuvem = null })

    if (showConfirmExcluirTudoNuvem) {
        ConfirmExcluirTudoDialog(
            provedor = stringResource(R.string.backup_google_drive),
            onConfirm = {
                showConfirmExcluirTudoNuvem =
                    false; viewModel.onAction(BackupAction.ExcluirTodosBackupsNuvem)
            },
            onDismiss = { showConfirmExcluirTudoNuvem = false })
    }

    ConfirmRestaurarDialog(
        backup = backupParaRestaurarDropbox, provedor = stringResource(R.string.backup_dropbox),
        onConfirm = {
            viewModel.onAction(BackupAction.RestaurarBackupDropbox(it)); backupParaRestaurarDropbox =
            null
        },
        onDismiss = { backupParaRestaurarDropbox = null })

    ConfirmExcluirCloudDialog(
        backup = backupParaExcluirDropbox, provedor = stringResource(R.string.backup_dropbox),
        onConfirm = {
            viewModel.onAction(BackupAction.ExcluirBackupDropbox(it)); backupParaExcluirDropbox =
            null
        },
        onDismiss = { backupParaExcluirDropbox = null })

    if (showConfirmExcluirTudoDropbox) {
        ConfirmExcluirTudoDialog(
            provedor = stringResource(R.string.backup_dropbox),
            onConfirm = {
                showConfirmExcluirTudoDropbox =
                    false; viewModel.onAction(BackupAction.ExcluirTodosBackupsDropbox)
            },
            onDismiss = { showConfirmExcluirTudoDropbox = false })
    }

    ConfirmRestaurarDialog(
        backup = backupParaRestaurarOneDrive, provedor = stringResource(R.string.backup_onedrive),
        onConfirm = {
            viewModel.onAction(BackupAction.RestaurarBackupOneDrive(it)); backupParaRestaurarOneDrive =
            null
        },
        onDismiss = { backupParaRestaurarOneDrive = null })

    ConfirmExcluirCloudDialog(
        backup = backupParaExcluirOneDrive, provedor = stringResource(R.string.backup_onedrive),
        onConfirm = {
            viewModel.onAction(BackupAction.ExcluirBackupOneDrive(it)); backupParaExcluirOneDrive =
            null
        },
        onDismiss = { backupParaExcluirOneDrive = null })

    if (showConfirmExcluirTudoOneDrive) {
        ConfirmExcluirTudoDialog(
            provedor = stringResource(R.string.backup_onedrive),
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
            title = { Text(stringResource(R.string.backup_importar_backup_de_arquivo)) },
            text = {
                Text(stringResource(R.string.backup_deseja_importar_este_arquivo_de))
            },
            confirmButton = {
                Button(onClick = {
                    val uri = uriBackupParaImportar!!
                    uriBackupParaImportar = null
                    context.contentResolver.openInputStream(uri)?.let { inputStream ->
                        viewModel.onAction(BackupAction.ImportarBackup(inputStream))
                    }
                }) { Text(stringResource(R.string.backup_botao_importar)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    uriBackupParaImportar = null
                }) { Text(stringResource(R.string.backup_cancelar)) }
            }
        )
    }

    if (backupLocalParaRestaurar != null) {
        ThemedAlertDialog(
            onDismissRequest = { backupLocalParaRestaurar = null },
            icon = { Icon(IconesApp.Restaurar, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(stringResource(R.string.backup_restaurar_backup_local)) },
            text = {
                val data = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(backupLocalParaRestaurar!!.dataCriacao),
                    ZoneId.systemDefault()
                )
                    .format(DateFormatters.DATA_HORA)
                Text(stringResource(R.string.backup_deseja_restaurar_o_pacote_interno, data))
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.onAction(
                        BackupAction.RestaurarBackupLocal(
                            backupLocalParaRestaurar!!.nome
                        )
                    ); backupLocalParaRestaurar = null
                }) { Text(stringResource(R.string.backup_restaurar)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    backupLocalParaRestaurar = null
                }) { Text(stringResource(R.string.backup_cancelar)) }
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
            title = { Text(stringResource(R.string.backup_excluir_todos_os_backups_2)) },
            text = { Text(stringResource(R.string.backup_deseja_excluir_permanentemente_todos_os)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmExcluirTudo =
                            false; viewModel.onAction(BackupAction.ExcluirTodosBackupsLocais)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.backup_excluir_tudo)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConfirmExcluirTudo = false
                }) { Text(stringResource(R.string.backup_cancelar)) }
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
            title = { Text(stringResource(R.string.backup_excluir_backup_3)) },
            text = { Text(stringResource(R.string.backup_deseja_excluir_o_arquivo, backupLocalParaExcluir!!.nome)) },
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
                ) { Text(stringResource(R.string.backup_excluir)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    backupLocalParaExcluir = null
                }) { Text(stringResource(R.string.backup_cancelar)) }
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
