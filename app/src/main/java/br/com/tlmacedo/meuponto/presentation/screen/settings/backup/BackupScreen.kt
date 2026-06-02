package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.FilePresent
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.ads.rememberAdsInterstitialManager
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionHeader
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveMetricGrid
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.LocalPremiumTokens
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.formatarTamanho
import br.com.tlmacedo.meuponto.util.google.googleDriveAuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.flow.collectLatest
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupScreen(
    onNavigateBack: () -> Unit,
    onNavigateToImportarPontoFacil: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: BackupViewModel = hiltViewModel()
) {
    val adaptive = LocalAdaptiveInfo.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val mainViewModel: MainViewModel = hiltViewModel(context as FragmentActivity)
    val (interstitialManager, podeExibirInterstitial) = rememberAdsInterstitialManager()
    val interstitialManagerAtual by rememberUpdatedState(interstitialManager)
    val podeExibirAtual by rememberUpdatedState(podeExibirInterstitial)

    var dropboxCodeVerifier by remember { mutableStateOf("") }
    var oneDriveCodeVerifier by remember { mutableStateOf("") }
    val googleAuthorizationClient = remember(context) { Identity.getAuthorizationClient(context) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let {
            context.contentResolver.openOutputStream(it)?.let { outputStream ->
                viewModel.onAction(BackupAction.ExportarBackup(outputStream))
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.let { inputStream ->
                viewModel.onAction(BackupAction.ImportarBackup(inputStream))
            }
        }
    }

    val googleAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            runCatching {
                googleAuthorizationClient.getAuthorizationResultFromIntent(result.data)
            }.onSuccess(viewModel::onGoogleAuthResult)
                .onFailure(viewModel::onGoogleAuthFailure)
        } else {
            viewModel.onGoogleAuthFailure(IllegalStateException("Autorização Google cancelada"))
        }
    }

    // Dialogs
    var showConfirmLimpeza by remember { mutableStateOf(false) }
    var backupParaRestaurar by remember { mutableStateOf<CloudFile?>(null) }
    var backupParaExcluirNuvem by remember { mutableStateOf<CloudFile?>(null) }
    var showConfirmExcluirTudoNuvem by remember { mutableStateOf(false) }
    var backupParaRestaurarDropbox by remember { mutableStateOf<CloudFile?>(null) }
    var backupParaExcluirDropbox by remember { mutableStateOf<CloudFile?>(null) }
    var showConfirmExcluirTudoDropbox by remember { mutableStateOf(false) }
    var backupParaRestaurarOneDrive by remember { mutableStateOf<CloudFile?>(null) }
    var backupParaExcluirOneDrive by remember { mutableStateOf<CloudFile?>(null) }
    var showConfirmExcluirTudoOneDrive by remember { mutableStateOf(false) }
    var backupLocalParaRestaurar by remember { mutableStateOf<LocalBackupFile?>(null) }
    var showConfirmExcluirTudo by remember { mutableStateOf(false) }
    var backupLocalParaExcluir by remember { mutableStateOf<LocalBackupFile?>(null) }

    var tabNuvemSelecionado by remember(
        uiState.isGoogleAutenticado,
        uiState.isDropboxAutenticado,
        uiState.isOneDriveAutenticado
    ) {
        mutableIntStateOf(
            when {
                uiState.isGoogleAutenticado -> 0
                uiState.isDropboxAutenticado -> 1
                uiState.isOneDriveAutenticado -> 2
                else -> 0
            }
        )
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is BackupEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                is BackupEvent.ExportacaoConcluida -> {
                    interstitialManagerAtual?.tentarExibir(
                        motivo = "backup_concluido",
                        podeExibirAnuncios = podeExibirAtual
                    )
                    snackbarHostState.showSnackbar("Pacote completo exportado com sucesso. Guarde o arquivo ZIP em local seguro.")
                }

                is BackupEvent.ImportacaoConcluida -> snackbarHostState.showSnackbar("Pacote completo importado com sucesso. O app será reiniciado para aplicar os dados.")
                is BackupEvent.ReiniciarApp -> {
                    val intent =
                        context.packageManager.getLaunchIntentForPackage(context.packageName)
                    intent?.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    android.os.Process.killProcess(android.os.Process.myPid())
                }

                is BackupEvent.LimpezaConcluida -> snackbarHostState.showSnackbar("${evento.registrosRemovidos} registros removidos com sucesso.")
                is BackupEvent.SolicitarDestinoExportacao -> {
                    val fileName =
                        "meuponto_back_${LocalDateTime.now().format(DateFormatters.ARQUIVO)}.zip"
                    exportLauncher.launch(fileName)
                }

                is BackupEvent.SolicitarOrigemImportacao -> importLauncher.launch(
                    arrayOf(
                        "application/zip",
                        "application/octet-stream",
                        "*/*"
                    )
                )

                is BackupEvent.SolicitarAutenticacaoGoogle -> {
                    googleAuthorizationClient.authorize(googleDriveAuthorizationRequest())
                        .addOnSuccessListener { authResult ->
                            if (authResult.hasResolution()) {
                                val pendingIntent = authResult.pendingIntent
                                if (pendingIntent != null) {
                                    googleAuthLauncher.launch(
                                        IntentSenderRequest.Builder(pendingIntent.intentSender)
                                            .build()
                                    )
                                } else {
                                    viewModel.onGoogleAuthFailure(
                                        IllegalStateException("Autorização Google sem resolução disponível")
                                    )
                                }
                            } else {
                                viewModel.onGoogleAuthResult(authResult)
                            }
                        }
                        .addOnFailureListener(viewModel::onGoogleAuthFailure)
                }

                is BackupEvent.SolicitarAutenticacaoDropbox -> {
                    dropboxCodeVerifier = evento.codeVerifier
                    val intent = CustomTabsIntent.Builder().build()
                    intent.launchUrl(context, Uri.parse(evento.authUrl))
                }

                is BackupEvent.SolicitarAutenticacaoOneDrive -> {
                    oneDriveCodeVerifier = evento.codeVerifier
                    val intent = CustomTabsIntent.Builder().build()
                    intent.launchUrl(context, Uri.parse(evento.authUrl))
                }
            }
        }
    }

    LaunchedEffect(mainViewModel) {
        mainViewModel.oauthDeepLink.collectLatest { uri ->
            val code = uri.getQueryParameter("code")
            when (uri.host) {
                "dropbox-auth" -> viewModel.onDropboxAuthResult(code, dropboxCodeVerifier)
                "onedrive-auth" -> viewModel.onOneDriveAuthResult(code, oneDriveCodeVerifier)
            }
        }
    }

    // ── Dialogs ──────────────────────────────────────────────────────────────

    if (showConfirmLimpeza) {
        ThemedAlertDialog(
            onDismissRequest = { showConfirmLimpeza = false },
            icon = {
                Icon(
                    Icons.Outlined.DeleteSweep,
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

    if (backupLocalParaRestaurar != null) {
        ThemedAlertDialog(
            onDismissRequest = { backupLocalParaRestaurar = null },
            icon = { Icon(Icons.Outlined.Restore, null, tint = MaterialTheme.colorScheme.primary) },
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
                    Icons.Outlined.DeleteSweep,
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
                    Icons.Outlined.DeleteSweep,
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

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Backup e Dados",
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                horizontal = adaptive.screenHorizontalPadding,
                vertical = adaptive.screenVerticalPadding
            ),
            verticalArrangement = Arrangement.spacedBy(adaptive.cardSpacing),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ── ESTATÍSTICAS ────────────────────────────────────────────────
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader("Estatísticas", Icons.Outlined.Storage)
                    EstatisticasCard(
                        totalEmpregos = uiState.totalEmpregos,
                        totalPontos = uiState.totalPontos,
                        totalFeriados = uiState.totalFeriados,
                        tamanhoEstimado = uiState.tamanhoEstimado,
                        tamanhoBanco = uiState.tamanhoBanco,
                        tamanhoImagens = uiState.tamanhoImagens,
                        isLoading = uiState.isLoading
                    )
                }
            }

            // ── RESUMO GLOBAL DO ÚLTIMO BACKUP ──────────────────────────────
            if (uiState.ultimoBackupQualquerNuvem != null) {
                item {
                    val data = LocalDateTime.ofInstant(
                        Instant.ofEpochMilli(uiState.ultimoBackupQualquerNuvem!!),
                        ZoneId.systemDefault()
                    ).format(DateFormatters.DATA_HORA)
                    val provedorNome = when (uiState.ultimoBackupProvedor) {
                        "dropbox" -> "Dropbox"
                        "onedrive" -> "OneDrive"
                        else -> "Google Drive"
                    }
                    ThemedOutlinedSurface(
                        accentColor = MaterialTheme.colorScheme.primary,
                        selected = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(adaptive.cardPadding),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThemedIconTile(
                                icon = Icons.Outlined.Cloud,
                                tint = MaterialTheme.colorScheme.primary,
                                size = 44.dp,
                                iconSize = 22.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Último backup em nuvem",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "$data • $provedorNome",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = if (adaptive.isLargeFont) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // ── BACKUP EM NUVEM (abas) ───────────────────────────────────────
            item {
                NuvemTabSection(
                    uiState = uiState,
                    tabSelecionado = tabNuvemSelecionado,
                    onTabSelecionado = { tabNuvemSelecionado = it },
                    onRestaurarGoogle = { backupParaRestaurar = it },
                    onExcluirGoogle = { backupParaExcluirNuvem = it },
                    onExcluirTudoGoogle = { showConfirmExcluirTudoNuvem = true },
                    onRestaurarDropbox = { backupParaRestaurarDropbox = it },
                    onExcluirDropbox = { backupParaExcluirDropbox = it },
                    onExcluirTudoDropbox = { showConfirmExcluirTudoDropbox = true },
                    onRestaurarOneDrive = { backupParaRestaurarOneDrive = it },
                    onExcluirOneDrive = { backupParaExcluirOneDrive = it },
                    onExcluirTudoOneDrive = { showConfirmExcluirTudoOneDrive = true },
                    onAutenticarGoogle = { viewModel.onAction(BackupAction.AutenticarGoogle) },
                    onDeslogarGoogle = { viewModel.onAction(BackupAction.DeslogarGoogle) },
                    onBackupAgoraGoogle = { viewModel.onAction(BackupAction.BackupNuvemAgora) },
                    onToggleGoogle = { viewModel.onAction(BackupAction.ToggleBackupNuvem(it)) },
                    onAutenticarDropbox = { viewModel.onAction(BackupAction.AutenticarDropbox) },
                    onDeslogarDropbox = { viewModel.onAction(BackupAction.DeslogarDropbox) },
                    onBackupAgoraDropbox = { viewModel.onAction(BackupAction.BackupDropboxAgora) },
                    onToggleDropbox = { viewModel.onAction(BackupAction.ToggleBackupDropbox(it)) },
                    onAutenticarOneDrive = { viewModel.onAction(BackupAction.AutenticarOneDrive) },
                    onDeslogarOneDrive = { viewModel.onAction(BackupAction.DeslogarOneDrive) },
                    onBackupAgoraOneDrive = { viewModel.onAction(BackupAction.BackupOneDriveAgora) },
                    onToggleOneDrive = { viewModel.onAction(BackupAction.ToggleBackupOneDrive(it)) }
                )
            }

            // ── BACKUPS INTERNOS ─────────────────────────────────────────────
            if (uiState.backupsLocais.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Backups Internos", Icons.Outlined.History)

                        ThemedOutlinedSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Backups salvos neste aparelho",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Restaure, valide ou remova os pacotes internos disponíveis.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (uiState.backupsLocais.size > 1) {
                                        TextButton(
                                            onClick = { showConfirmExcluirTudo = true }
                                        ) {
                                            Text(
                                                "Limpar Todos",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.88f)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    thickness = 0.8.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )

                                uiState.backupsLocais.take(5).forEachIndexed { index, backup ->
                                    val dataFormatada =
                                        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").format(
                                            Instant.ofEpochMilli(backup.dataCriacao)
                                                .atZone(ZoneId.systemDefault())
                                                .toLocalDateTime()
                                        )

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(12.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Storage,
                                                        null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = dataFormatada,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = backup.tamanho.formatarTamanho(),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            AssistChip(
                                                onClick = { },
                                                enabled = false,
                                                label = {
                                                    Text(
                                                        "Local",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                },
                                                colors = AssistChipDefaults.assistChipColors(
                                                    disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(
                                                        alpha = 0.42f
                                                    ),
                                                    disabledLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                ),
                                                border = AssistChipDefaults.assistChipBorder(
                                                    enabled = false,
                                                    borderColor = MaterialTheme.colorScheme.outlineVariant.copy(
                                                        alpha = 0.65f
                                                    )
                                                )
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                onClick = {
                                                    viewModel.onAction(
                                                        BackupAction.TestarIntegridadeLocal(backup.nome)
                                                    )
                                                },
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                                    alpha = 0.42f
                                                )
                                            ) {
                                                Box(modifier = Modifier.padding(9.dp)) {
                                                    Icon(
                                                        Icons.Outlined.Info,
                                                        contentDescription = "Verificar",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.width(8.dp))

                                            Surface(
                                                onClick = { backupLocalParaRestaurar = backup },
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            ) {
                                                Box(modifier = Modifier.padding(9.dp)) {
                                                    Icon(
                                                        Icons.Outlined.Restore,
                                                        contentDescription = "Restaurar",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.width(8.dp))

                                            Surface(
                                                onClick = { backupLocalParaExcluir = backup },
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                            ) {
                                                Box(modifier = Modifier.padding(9.dp)) {
                                                    Icon(
                                                        Icons.Outlined.DeleteSweep,
                                                        contentDescription = "Excluir",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (index < uiState.backupsLocais.size - 1 && index < 4) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 0.8.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(
                                                alpha = 0.35f
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── ARQUIVO LOCAL (exportar + importar) ─────────────────────────
            item {
                ArquivoLocalSection(
                    isProcessando = uiState.isProcessando,
                    operacaoAtual = uiState.operacaoAtual,
                    onExportarBanco = { viewModel.iniciarExportacao() },
                    onImportarBanco = { viewModel.iniciarImportacao() }
                )

                ValidacaoGuiadaBackupSection()
            }

            // ── MIGRAÇÃO ─────────────────────────────────────────────────────
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader("Migração de Dados", Icons.Outlined.SwapHoriz)
                    ThemedOutlinedSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Importe seus pontos e ausências de outro app diretamente para o MeuPonto.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onNavigateToImportarPontoFacil,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Outlined.FileOpen,
                                    null
                                ); Spacer(Modifier.width(8.dp)); Text("Importar do Ponto Fácil (.xlsx)")
                            }
                        }
                    }
                }
            }

            // ── MANUTENÇÃO ───────────────────────────────────────────────────
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader("Manutenção", Icons.Outlined.DeleteSweep)
                    ThemedOutlinedSurface(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = MaterialTheme.colorScheme.error
                    ) {
                        Column(modifier = Modifier.padding(adaptive.cardPadding)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.DeleteSweep,
                                    null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Limpar Dados Antigos",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        "Remover registros de ponto anteriores a uma data específica",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            if (adaptive.isStackedLayout) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "Manter últimos",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            if (uiState.mesesParaLimpeza > 1) viewModel.onAction(
                                                BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza - 1)
                                            )
                                        }, enabled = uiState.mesesParaLimpeza > 1) {
                                            Text(
                                                "-",
                                                style = MaterialTheme.typography.headlineSmall
                                            )
                                        }
                                        Text(
                                            "${uiState.mesesParaLimpeza} meses",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        IconButton(onClick = {
                                            viewModel.onAction(
                                                BackupAction.AlterarMesesLimpeza(
                                                    uiState.mesesParaLimpeza + 1
                                                )
                                            )
                                        }) {
                                            Text(
                                                "+",
                                                style = MaterialTheme.typography.headlineSmall
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Manter últimos",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        IconButton(onClick = {
                                            if (uiState.mesesParaLimpeza > 1) viewModel.onAction(
                                                BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza - 1)
                                            )
                                        }, enabled = uiState.mesesParaLimpeza > 1) {
                                            Text(
                                                "-",
                                                style = MaterialTheme.typography.headlineSmall
                                            )
                                        }
                                        Text(
                                            "${uiState.mesesParaLimpeza} meses",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        IconButton(onClick = {
                                            viewModel.onAction(
                                                BackupAction.AlterarMesesLimpeza(
                                                    uiState.mesesParaLimpeza + 1
                                                )
                                            )
                                        }) {
                                            Text(
                                                "+",
                                                style = MaterialTheme.typography.headlineSmall
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { showConfirmLimpeza = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteSweep,
                                    null
                                ); Spacer(Modifier.width(8.dp)); Text("Limpar Dados Agora")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

// ── NuvemTabSection ──────────────────────────────────────────────────────────

@Composable
private fun NuvemTabSection(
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
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader("Backup em Nuvem", Icons.Outlined.Cloud)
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
                                    conta = uiState.contaGoogle,
                                    ultimoBackup = uiState.ultimoBackupNuvem,
                                    backupAtivo = uiState.backupNuvemAtivo,
                                    isProcessando = uiState.isProcessando,
                                    operacaoAtual = uiState.operacaoAtual,
                                    operacaoBackup = "backup_nuvem",
                                    operacaoAutenticar = "autenticar_google",
                                    labelConectar = "Conectar com Google",
                                    descricaoServico = "Armazene seu banco de dados de forma privada no seu Google Drive.",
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
                                    conta = uiState.contaDropbox,
                                    ultimoBackup = uiState.ultimoBackupDropbox,
                                    backupAtivo = uiState.backupDropboxAtivo,
                                    isProcessando = uiState.isProcessando,
                                    operacaoAtual = uiState.operacaoAtual,
                                    operacaoBackup = "backup_dropbox",
                                    operacaoAutenticar = "autenticar_dropbox",
                                    labelConectar = "Conectar com Dropbox",
                                    descricaoServico = "Armazene seu banco de dados e fotos na sua conta Dropbox.",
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
                                    conta = uiState.contaOneDrive,
                                    ultimoBackup = uiState.ultimoBackupOneDrive,
                                    backupAtivo = uiState.backupOneDriveAtivo,
                                    isProcessando = uiState.isProcessando,
                                    operacaoAtual = uiState.operacaoAtual,
                                    operacaoBackup = "backup_onedrive",
                                    operacaoAutenticar = "autenticar_onedrive",
                                    labelConectar = "Conectar com Microsoft",
                                    descricaoServico = "Armazene seu banco de dados e fotos no OneDrive.",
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

// ── ArquivoLocalSection ──────────────────────────────────────────────────────

@Composable
private fun ArquivoLocalSection(
    isProcessando: Boolean,
    operacaoAtual: String?,
    onExportarBanco: () -> Unit,
    onImportarBanco: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )

                Text(
                    text = "A importação substitui banco, imagens, logos e preferências restauráveis.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Exporte ou importe manualmente um arquivo ZIP com banco, imagens, logos e preferências restauráveis do app.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Nome esperado do arquivo: meuponto_back_yyyymmdd_hhmmss.zip",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onExportarBanco,
                    enabled = !isProcessando,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    if (isProcessando && operacaoAtual == "exportar") {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Exportar Pacote Completo")
                }

                OutlinedButton(
                    onClick = onImportarBanco,
                    enabled = !isProcessando,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    if (isProcessando && operacaoAtual == "importar") {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Importar Pacote Completo")
                }
            }
        }
    }
}

@Composable
private fun ValidacaoGuiadaBackupSection(
    modifier: Modifier = Modifier
) {
    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.TaskAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Validação guiada do backup",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = "Antes de confiar no backup para troca de aparelho, valide o fluxo completo abaixo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            BackupCheckItem(
                icon = Icons.Outlined.FilePresent,
                text = "1. Exporte o pacote e confirme que o arquivo foi criado como ZIP."
            )

            BackupCheckItem(
                icon = Icons.Outlined.CheckCircle,
                text = "2. Verifique se o nome segue o padrão meuponto_back_yyyymmdd_hhmmss.zip."
            )

            BackupCheckItem(
                icon = Icons.Outlined.CheckCircle,
                text = "3. Importe o mesmo arquivo e valide pontos, imagens, logos, onboarding e notificações."
            )

            BackupCheckItem(
                icon = Icons.Outlined.CheckCircle,
                text = "4. Após importar em outro aparelho, reconecte apenas serviços externos que exigirem novo login."
            )
        }
    }
}

@Composable
private fun BackupCheckItem(
    icon: ImageVector,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(999.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }

        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}


// ── Componentes reutilizáveis ────────────────────────────────────────────────

@Composable
private fun CloudProviderCard(
    isAutenticado: Boolean,
    conta: String?,
    ultimoBackup: Long?,
    backupAtivo: Boolean,
    isProcessando: Boolean,
    operacaoAtual: String?,
    operacaoBackup: String,
    operacaoAutenticar: String,
    labelConectar: String,
    descricaoServico: String,
    onAutenticar: () -> Unit,
    onDeslogar: () -> Unit,
    onBackupAgora: () -> Unit,
    onToggleAutomatico: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    if (!isAutenticado) {
        ThemedOutlinedSurface(
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(adaptive.cardPadding)) {
                Text(
                    descricaoServico,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAutenticar,
                    enabled = !isProcessando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isProcessando && operacaoAtual == operacaoAutenticar) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(Icons.Outlined.AccountCircle, null)
                    Spacer(Modifier.width(8.dp))
                    Text(labelConectar)
                }
            }
        }
    } else {
        ThemedOutlinedSurface(modifier = modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(adaptive.cardPadding)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.AccountCircle,
                        null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Conectado como",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            conta ?: "Usuário conectado",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = if (adaptive.isLargeFont) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!adaptive.isVeryLargeFont) {
                        TextButton(onClick = onDeslogar) {
                            Text(
                                "Sair",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                if (adaptive.isVeryLargeFont) {
                    TextButton(onClick = onDeslogar) {
                        Text(
                            "Sair",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Backup Automático",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Diário (Wi-Fi + Carregando)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = backupAtivo, onCheckedChange = onToggleAutomatico)
                }

                ultimoBackup?.let { ts ->
                    Spacer(Modifier.height(8.dp))
                    val data =
                        LocalDateTime.ofInstant(Instant.ofEpochMilli(ts), ZoneId.systemDefault())
                            .format(DateFormatters.DATA_HORA)
                    Text(
                        "Último backup: $data",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = onBackupAgora,
                    enabled = !isProcessando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isProcessando && operacaoAtual == operacaoBackup) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(
                        Icons.Outlined.Refresh,
                        null
                    ); Spacer(Modifier.width(8.dp)); Text("Fazer Backup Agora")
                }
            }
        }
    }
}

@Composable
private fun HistoricoCloudSection(
    titulo: String,
    backups: List<CloudFile>,
    onRestaurar: (CloudFile) -> Unit,
    onExcluir: (CloudFile) -> Unit,
    onExcluirTodos: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(titulo, Icons.Outlined.History)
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
                                Icons.Outlined.CloudDownload,
                                null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            )
                        },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { onRestaurar(backup) }) {
                                    Icon(
                                        Icons.Outlined.Restore,
                                        "Restaurar",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onExcluir(backup) }) {
                                    Icon(
                                        Icons.Outlined.DeleteSweep,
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

@Composable
private fun ConfirmRestaurarDialog(
    backup: CloudFile?,
    provedor: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (backup == null) return
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Restore, null, tint = MaterialTheme.colorScheme.primary) },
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
private fun ConfirmExcluirCloudDialog(
    backup: CloudFile?,
    provedor: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (backup == null) return
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.DeleteSweep, null, tint = MaterialTheme.colorScheme.error) },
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
private fun ConfirmExcluirTudoDialog(
    provedor: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.DeleteSweep, null, tint = MaterialTheme.colorScheme.error) },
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

@Composable
private fun SectionHeader(title: String, icon: ImageVector, modifier: Modifier = Modifier) {
    ThemedSectionHeader(title = title, icon = icon, modifier = modifier)
}

@Composable
private fun EstatisticasCard(
    totalEmpregos: Int, totalPontos: Int, totalFeriados: Int,
    tamanhoEstimado: String, tamanhoBanco: String, tamanhoImagens: String,
    isLoading: Boolean, modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    ThemedOutlinedSurface(modifier = modifier.fillMaxWidth()) {
        if (isLoading) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
            }
        } else {
            Column(modifier = Modifier.padding(adaptive.cardPadding)) {
                AdaptiveMetricGrid(
                    modifier = Modifier.fillMaxWidth(),
                    preferRowInCompact = true,
                    minRowWidth = 300.dp,
                    itemSpacing = 10.dp,
                    content = {
                        EstatisticaItem(totalEmpregos.toString(), "Empregos", Modifier.weight(1f))
                        EstatisticaItem(totalPontos.toString(), "Registros", Modifier.weight(1f))
                        EstatisticaItem(totalFeriados.toString(), "Feriados", Modifier.weight(1f))
                    },
                    stackedContent = {
                        EstatisticaItem(
                            totalEmpregos.toString(),
                            "Empregos",
                            Modifier.fillMaxWidth()
                        )
                        EstatisticaItem(
                            totalPontos.toString(),
                            "Registros",
                            Modifier.fillMaxWidth()
                        )
                        EstatisticaItem(
                            totalFeriados.toString(),
                            "Feriados",
                            Modifier.fillMaxWidth()
                        )
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                AdaptiveMetricGrid(
                    modifier = Modifier.fillMaxWidth(),
                    preferRowInCompact = true,
                    minRowWidth = 300.dp,
                    itemSpacing = 10.dp,
                    content = {
                        EstatisticaItem(tamanhoBanco, "Banco DB", Modifier.weight(1f))
                        EstatisticaItem(tamanhoImagens, "Imagens", Modifier.weight(1f))
                        EstatisticaItem(tamanhoEstimado, "Total", Modifier.weight(1f))
                    },
                    stackedContent = {
                        EstatisticaItem(tamanhoBanco, "Banco DB", Modifier.fillMaxWidth())
                        EstatisticaItem(tamanhoImagens, "Imagens", Modifier.fillMaxWidth())
                        EstatisticaItem(tamanhoEstimado, "Total", Modifier.fillMaxWidth())
                    }
                )
            }
        }
    }
}

@Composable
private fun EstatisticaItem(valor: String, label: String, modifier: Modifier = Modifier) {
    val adaptive = LocalAdaptiveInfo.current
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val isLightPremium = theme.themeKey == "light_premium"
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (isLightPremium) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isLightPremium) premium.cardBorder.copy(alpha = 0.78f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (adaptive.isCompactWidth) 0.62f else 0.48f)
        ),
        shadowElevation = if (isLightPremium) 2.dp else 0.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Text(
                valor,
                style = if (adaptive.isLargeFont) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
