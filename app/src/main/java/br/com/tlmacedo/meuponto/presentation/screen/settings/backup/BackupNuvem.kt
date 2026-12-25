package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.formatarTamanho
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

// ── NuvemTabSection ──────────────────────────────────────────────────────────

@Composable
internal fun NuvemTabSection(
    uiState: BackupUiState,
    tabSelecionado: Int,
    onTabSelecionado: (Int) -> Unit,
    onRestaurarGoogle: (CloudFile) -> Unit,
    onExcluirGoogle: (CloudFile) -> Unit,
    onExcluirTudoGoogle: () -> Unit,
    onAutenticarGoogle: () -> Unit,
    onDeslogarGoogle: () -> Unit,
    onBackupAgoraGoogle: () -> Unit,
    onToggleGoogle: (Boolean) -> Unit,
    onRestaurarDropbox: (CloudFile) -> Unit,
    onExcluirDropbox: (CloudFile) -> Unit,
    onExcluirTudoDropbox: () -> Unit,
    onAutenticarDropbox: () -> Unit,
    onDeslogarDropbox: () -> Unit,
    onBackupAgoraDropbox: () -> Unit,
    onToggleDropbox: (Boolean) -> Unit,
    onRestaurarOneDrive: (CloudFile) -> Unit,
    onExcluirOneDrive: (CloudFile) -> Unit,
    onExcluirTudoOneDrive: () -> Unit,
    onAutenticarOneDrive: () -> Unit,
    onDeslogarOneDrive: () -> Unit,
    onBackupAgoraOneDrive: () -> Unit,
    onToggleOneDrive: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true
) {
    val agendamentoResumo = "${uiState.backupPeriodo.descricao} às %02d:%02d (%s)".format(
        uiState.backupHora,
        uiState.backupMinuto,
        if (uiState.backupApenasWifi) "Wi-Fi" else "Qualquer rede"
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showHeader) {
            SectionHeader("Backup em Nuvem", IconesApp.BackupNuvem)
        }
        ThemedOutlinedSurface(modifier = Modifier.fillMaxWidth()) {
            Column {
                TabRow(selectedTabIndex = tabSelecionado) {
                    Tab(
                        selected = tabSelecionado == 0,
                        onClick = { onTabSelecionado(0) },
                        text = {
                            BadgedBox(
                                badge = {
                                    if (uiState.isGoogleAutenticado) {
                                        Badge(containerColor = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            ) {
                                Text(
                                    "Google Drive",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(end = if (uiState.isGoogleAutenticado) 6.dp else 0.dp)
                                )
                            }
                        }
                    )
                    Tab(
                        selected = tabSelecionado == 1,
                        onClick = { onTabSelecionado(1) },
                        text = {
                            BadgedBox(
                                badge = {
                                    if (uiState.isDropboxAutenticado) {
                                        Badge(containerColor = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            ) {
                                Text(
                                    "Dropbox",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(end = if (uiState.isDropboxAutenticado) 6.dp else 0.dp)
                                )
                            }
                        }
                    )
                    Tab(
                        selected = tabSelecionado == 2,
                        onClick = { onTabSelecionado(2) },
                        text = {
                            BadgedBox(
                                badge = {
                                    if (uiState.isOneDriveAutenticado) {
                                        Badge(containerColor = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            ) {
                                Text(
                                    "OneDrive",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(end = if (uiState.isOneDriveAutenticado) 6.dp else 0.dp)
                                )
                            }
                        }
                    )
                }

                AnimatedContent(
                    targetState = tabSelecionado,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "cloudTabContent"
                ) { tab ->
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (tab) {
                            0 -> {
                                CloudProviderCard(
                                    isAutenticado = uiState.isGoogleAutenticado,
                                    verificando = uiState.verificandoGoogle,
                                    conta = uiState.contaGoogle,
                                    ultimoBackup = uiState.ultimoBackupNuvem,
                                    backupAtivo = uiState.backupNuvemAtivo,
                                    isProcessando = uiState.isProcessando,
                                    operacaoAtual = uiState.operacaoAtual,
                                    operacaoBackup = "backup_nuvem",
                                    operacaoAutenticar = "autenticar_google",
                                    labelConectar = "Conectar com Google",
                                    descricaoServico = "Armazene seu banco de dados de forma privada no seu Google Drive.",
                                    agendamentoResumo = agendamentoResumo,
                                    onAutenticar = onAutenticarGoogle,
                                    onDeslogar = onDeslogarGoogle,
                                    onBackupAgora = onBackupAgoraGoogle,
                                    onToggleAutomatico = onToggleGoogle
                                )
                                if (uiState.isGoogleAutenticado && uiState.backupsNuvem.isNotEmpty()) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    HistoricoCloudSection(
                                        titulo = "Histórico Google Drive",
                                        backups = uiState.backupsNuvem,
                                        onRestaurar = onRestaurarGoogle,
                                        onExcluir = onExcluirGoogle,
                                        onExcluirTodos = onExcluirTudoGoogle
                                    )
                                }
                            }

                            1 -> {
                                CloudProviderCard(
                                    isAutenticado = uiState.isDropboxAutenticado,
                                    verificando = uiState.verificandoDropbox,
                                    conta = uiState.contaDropbox,
                                    ultimoBackup = uiState.ultimoBackupDropbox,
                                    backupAtivo = uiState.backupDropboxAtivo,
                                    isProcessando = uiState.isProcessando,
                                    operacaoAtual = uiState.operacaoAtual,
                                    operacaoBackup = "backup_dropbox",
                                    operacaoAutenticar = "autenticar_dropbox",
                                    labelConectar = "Conectar com Dropbox",
                                    descricaoServico = "Armazene seu banco de dados e fotos na sua conta Dropbox.",
                                    agendamentoResumo = agendamentoResumo,
                                    onAutenticar = onAutenticarDropbox,
                                    onDeslogar = onDeslogarDropbox,
                                    onBackupAgora = onBackupAgoraDropbox,
                                    onToggleAutomatico = onToggleDropbox
                                )
                                if (uiState.isDropboxAutenticado && uiState.backupsDropbox.isNotEmpty()) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    HistoricoCloudSection(
                                        titulo = "Histórico Dropbox",
                                        backups = uiState.backupsDropbox,
                                        onRestaurar = onRestaurarDropbox,
                                        onExcluir = onExcluirDropbox,
                                        onExcluirTodos = onExcluirTudoDropbox
                                    )
                                }
                            }

                            else -> {
                                CloudProviderCard(
                                    isAutenticado = uiState.isOneDriveAutenticado,
                                    verificando = uiState.verificandoOneDrive,
                                    conta = uiState.contaOneDrive,
                                    ultimoBackup = uiState.ultimoBackupOneDrive,
                                    backupAtivo = uiState.backupOneDriveAtivo,
                                    isProcessando = uiState.isProcessando,
                                    operacaoAtual = uiState.operacaoAtual,
                                    operacaoBackup = "backup_onedrive",
                                    operacaoAutenticar = "autenticar_onedrive",
                                    labelConectar = "Conectar com Microsoft",
                                    descricaoServico = "Armazene seu banco de dados e fotos no OneDrive.",
                                    agendamentoResumo = agendamentoResumo,
                                    onAutenticar = onAutenticarOneDrive,
                                    onDeslogar = onDeslogarOneDrive,
                                    onBackupAgora = onBackupAgoraOneDrive,
                                    onToggleAutomatico = onToggleOneDrive
                                )
                                if (uiState.isOneDriveAutenticado && uiState.backupsOneDrive.isNotEmpty()) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    HistoricoCloudSection(
                                        titulo = "Histórico OneDrive",
                                        backups = uiState.backupsOneDrive,
                                        onRestaurar = onRestaurarOneDrive,
                                        onExcluir = onExcluirOneDrive,
                                        onExcluirTodos = onExcluirTudoOneDrive
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HistoricoCloudSection(
    titulo: String,
    backups: List<CloudFile>,
    onRestaurar: (CloudFile) -> Unit,
    onExcluir: (CloudFile) -> Unit,
    onExcluirTodos: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(titulo, IconesApp.Historico)
        ThemedOutlinedSurface(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onExcluirTodos,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Limpar Todos", style = MaterialTheme.typography.labelSmall)
                    }
                }
                backups.take(5).forEachIndexed { index, backup ->
                    val data = LocalDateTime.ofInstant(
                        Instant.ofEpochMilli(backup.modifiedTime),
                        ZoneId.systemDefault()
                    )
                        .format(DateFormatters.DATA_HORA)
                    ListItem(
                        headlineContent = { Text(data) },
                        supportingContent = { Text("Tamanho: ${backup.size.formatarTamanho()}") },
                        leadingContent = {
                            Icon(
                                IconesApp.NuvemBaixar,
                                null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            )
                        },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { onRestaurar(backup) }) {
                                    Icon(
                                        IconesApp.Restaurar,
                                        "Restaurar",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onExcluir(backup) }) {
                                    Icon(
                                        IconesApp.LimparTudo,
                                        "Excluir",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    if (index < backups.size - 1 && index < 4) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}
