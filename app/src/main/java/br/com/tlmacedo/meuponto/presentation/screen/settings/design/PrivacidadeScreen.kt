package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight

@Composable
fun PrivacidadeScreen(
    onNavigateBack: () -> Unit,
    onContaExcluida: () -> Unit = {},
    initialSearchTarget: String? = null,
    modifier: Modifier = Modifier,
    viewModel: PrivacidadeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    androidx.compose.runtime.LaunchedEffect(initialSearchTarget) {
        val index = when (initialSearchTarget) {
            SettingsSearchTargets.PRIVACIDADE_PROTECAO -> 0
            SettingsSearchTargets.PRIVACIDADE_CONTEUDO -> 1
            SettingsSearchTargets.PRIVACIDADE_DADOS -> 2
            else -> null
        }
        index?.let { listState.animateScrollToItem(it) }
    }

    val exportarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportarDados(it) } }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Privacidade",
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        modifier = modifier
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ══════════════════════════════════════════════════════════════
            // PROTEÇÃO DO APP
            // ══════════════════════════════════════════════════════════════
            item {
                Column(
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.PRIVACIDADE_PROTECAO,
                        MaterialTheme.colorScheme.primary,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeader(
                        title = "Proteção do App",
                        icon = Icons.Outlined.Security
                    )
                    PrivacidadeSwitch(
                        title = "Bloqueio por biometria",
                        subtitle = "Solicita biometria para abrir o aplicativo",
                        icon = Icons.Outlined.Fingerprint,
                        checked = uiState.biometriaHabilitada,
                        onCheckedChange = { viewModel.toggleBiometria(it) }
                    )

                    PrivacidadeSwitch(
                        title = "Bloqueio automático",
                        subtitle = "Bloqueia o app quando ele vai para segundo plano",
                        icon = Icons.Outlined.Lock,
                        checked = uiState.bloqueioAutomatico,
                        onCheckedChange = { viewModel.toggleBloqueioAutomatico(it) },
                        enabled = uiState.biometriaHabilitada
                    )
                }
            }

            // ══════════════════════════════════════════════════════════════
            // VISIBILIDADE
            // ══════════════════════════════════════════════════════════════
            item {
                Column(
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.PRIVACIDADE_CONTEUDO,
                        MaterialTheme.colorScheme.primary,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeader(
                        title = "Visibilidade",
                        icon = Icons.Outlined.Visibility
                    )
                    PrivacidadeSwitch(
                        title = "Ocultar na tela de recentes",
                        subtitle = "Oculta o conteúdo do app na tela de aplicativos recentes",
                        icon = Icons.Outlined.VisibilityOff,
                        checked = uiState.ocultarPreview,
                        onCheckedChange = { viewModel.toggleOcultarPreview(it) }
                    )
                }
            }

            // ══════════════════════════════════════════════════════════════
            // MEUS DADOS (LGPD)
            // ══════════════════════════════════════════════════════════════
            item {
                Column(
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.PRIVACIDADE_DADOS,
                        MaterialTheme.colorScheme.primary,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeader(
                        title = "Meus Dados",
                        icon = Icons.Outlined.FolderOpen
                    )
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !uiState.isExportando, role = Role.Button) {
                                exportarLauncher.launch("meuponto_dados.json")
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            if (uiState.isExportando) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.FileDownload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Exportar meus dados",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Baixe seus dados em arquivo JSON (LGPD Art. 18)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Botão de exclusão de conta
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !uiState.isExcluindo, role = Role.Button) {
                                viewModel.abrirDialogExclusao()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            if (uiState.isExcluindo) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteForever,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Excluir minha conta",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "Apaga conta e dados de forma permanente (LGPD Art. 17)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }

            // ══════════════════════════════════════════════════════════════
            // INFORMATIVO
            // ══════════════════════════════════════════════════════════════
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "💡 Dica de segurança",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Seus dados ficam salvos no seu dispositivo. " +
                                    "Para mais segurança, ative a biometria e mantenha backups em dia.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // ══════════════════════════════════════════════════════════════
    // DIALOG DE CONFIRMAÇÃO DE EXCLUSÃO
    // ══════════════════════════════════════════════════════════════
    if (uiState.mostrarDialogExclusao) {
        ThemedAlertDialog(
            onDismissRequest = { viewModel.fecharDialogExclusao() },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "Excluir conta permanentemente",
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Esta ação é permanente. Todos os dados da conta serão apagados:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• Registros de ponto\n• Empregos e configurações\n• Comprovantes e fotos\n• Banco de horas e ausências",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Para confirmar, digite EXCLUIR:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedTextField(
                        value = uiState.textoConfirmacao,
                        onValueChange = { viewModel.atualizarTextoConfirmacao(it) },
                        label = { Text("Digite EXCLUIR") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        isError = uiState.textoConfirmacao.isNotEmpty() && !uiState.confirmacaoValida,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (uiState.erroExclusao != null) {
                        Text(
                            text = uiState.erroExclusao!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.excluirConta(onContaExcluida) },
                    enabled = uiState.confirmacaoValida && !uiState.isExcluindo,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    if (uiState.isExcluindo) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Excluir definitivamente")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.fecharDialogExclusao() }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun PrivacidadeSwitch(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                }
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    }
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    }
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    }
}
