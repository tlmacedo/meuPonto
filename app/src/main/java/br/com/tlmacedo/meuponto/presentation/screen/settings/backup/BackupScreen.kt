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
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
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
        contract = ActivityResultContracts.CreateDocument("application/x-sqlite3")
    ) { uri ->
        uri?.let {
            context.contentResolver.openOutputStream(it)?.let { outputStream ->
                viewModel.onAction(BackupAction.ExportarBackup(outputStream))
            }
        }
    }

    val exportImagensLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let {
            context.contentResolver.openOutputStream(it)?.let { outputStream ->
                viewModel.onAction(BackupAction.ExportarImagens(outputStream))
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

    val importImagensLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.let { inputStream ->
                viewModel.onAction(BackupAction.ImportarImagens(inputStream))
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
                    interstitialManagerAtual?.tentarExibir(motivo = "backup_concluido", podeExibirAnuncios = podeExibirAtual)
                    snackbarHostState.showSnackbar("Backup exportado com sucesso. Guarde o arquivo em local seguro.")
                }

                is BackupEvent.ImportacaoConcluida -> snackbarHostState.showSnackbar("Backup importado com sucesso. O app será reiniciado para aplicar os dados.")
                is BackupEvent.ReiniciarApp -> {
                    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                    intent?.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    android.os.Process.killProcess(android.os.Process.myPid())
                }
                is BackupEvent.ImportacaoImagensConcluida -> snackbarHostState.showSnackbar("${evento.total} imagem(ns) importada(s) com sucesso.")
                is BackupEvent.SolicitarOrigemImportacaoImagens -> importImagensLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                is BackupEvent.LimpezaConcluida -> snackbarHostState.showSnackbar("${evento.registrosRemovidos} registros removidos com sucesso.")
                is BackupEvent.ExportacaoImagensConcluida -> snackbarHostState.showSnackbar("${evento.total} imagem(ns) exportada(s) com sucesso.")
                is BackupEvent.SolicitarDestinoExportacao -> {
                    val fileName =
                        "meuponto_backup_${LocalDateTime.now().format(DateFormatters.ARQUIVO)}.db"
                    exportLauncher.launch(fileName)
                }
                is BackupEvent.SolicitarDestinoExportacaoImagens -> {
                    val fileName =
                        "meuponto_imagens_${LocalDateTime.now().format(DateFormatters.ARQUIVO)}.zip"
                    exportImagensLauncher.launch(fileName)
                }
                is BackupEvent.SolicitarOrigemImportacao -> importLauncher.launch(arrayOf("*/*"))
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
            icon = { Icon(Icons.Outlined.DeleteSweep, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Limpar Dados Antigos") },
            text = {
                Text("Esta ação removerá registros de ponto anteriores a ${uiState.mesesParaLimpeza} meses atrás.\n\nRecomendamos fazer um backup antes de prosseguir.\n\nEsta ação NÃO pode ser desfeita.")
            },
            confirmButton = {
                TextButton(onClick = { showConfirmLimpeza = false; viewModel.onAction(BackupAction.LimparDadosAntigos) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Limpar") }
            },
            dismissButton = { TextButton(onClick = { showConfirmLimpeza = false }) { Text("Cancelar") } }
        )
    }

    ConfirmRestaurarDialog(backup = backupParaRestaurar, provedor = "Google Drive",
        onConfirm = { viewModel.onAction(BackupAction.RestaurarBackupNuvem(it)); backupParaRestaurar = null },
        onDismiss = { backupParaRestaurar = null })

    ConfirmExcluirCloudDialog(backup = backupParaExcluirNuvem, provedor = "Google Drive",
        onConfirm = { viewModel.onAction(BackupAction.ExcluirBackupNuvem(it)); backupParaExcluirNuvem = null },
        onDismiss = { backupParaExcluirNuvem = null })

    if (showConfirmExcluirTudoNuvem) {
        ConfirmExcluirTudoDialog(provedor = "Google Drive",
            onConfirm = { showConfirmExcluirTudoNuvem = false; viewModel.onAction(BackupAction.ExcluirTodosBackupsNuvem) },
            onDismiss = { showConfirmExcluirTudoNuvem = false })
    }

    ConfirmRestaurarDialog(backup = backupParaRestaurarDropbox, provedor = "Dropbox",
        onConfirm = { viewModel.onAction(BackupAction.RestaurarBackupDropbox(it)); backupParaRestaurarDropbox = null },
        onDismiss = { backupParaRestaurarDropbox = null })

    ConfirmExcluirCloudDialog(backup = backupParaExcluirDropbox, provedor = "Dropbox",
        onConfirm = { viewModel.onAction(BackupAction.ExcluirBackupDropbox(it)); backupParaExcluirDropbox = null },
        onDismiss = { backupParaExcluirDropbox = null })

    if (showConfirmExcluirTudoDropbox) {
        ConfirmExcluirTudoDialog(provedor = "Dropbox",
            onConfirm = { showConfirmExcluirTudoDropbox = false; viewModel.onAction(BackupAction.ExcluirTodosBackupsDropbox) },
            onDismiss = { showConfirmExcluirTudoDropbox = false })
    }

    ConfirmRestaurarDialog(backup = backupParaRestaurarOneDrive, provedor = "OneDrive",
        onConfirm = { viewModel.onAction(BackupAction.RestaurarBackupOneDrive(it)); backupParaRestaurarOneDrive = null },
        onDismiss = { backupParaRestaurarOneDrive = null })

    ConfirmExcluirCloudDialog(backup = backupParaExcluirOneDrive, provedor = "OneDrive",
        onConfirm = { viewModel.onAction(BackupAction.ExcluirBackupOneDrive(it)); backupParaExcluirOneDrive = null },
        onDismiss = { backupParaExcluirOneDrive = null })

    if (showConfirmExcluirTudoOneDrive) {
        ConfirmExcluirTudoDialog(provedor = "OneDrive",
            onConfirm = { showConfirmExcluirTudoOneDrive = false; viewModel.onAction(BackupAction.ExcluirTodosBackupsOneDrive) },
            onDismiss = { showConfirmExcluirTudoOneDrive = false })
    }

    if (backupLocalParaRestaurar != null) {
        ThemedAlertDialog(
            onDismissRequest = { backupLocalParaRestaurar = null },
            icon = { Icon(Icons.Outlined.Restore, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Restaurar Backup Local") },
            text = {
                val data = LocalDateTime.ofInstant(Instant.ofEpochMilli(backupLocalParaRestaurar!!.dataCriacao), ZoneId.systemDefault())
                    .format(DateFormatters.DATA_HORA)
                Text("Deseja restaurar o backup interno de $data?\n\nIsso substituirá todos os dados atuais do aplicativo.\n\nEsta ação NÃO pode ser desfeita.")
            },
            confirmButton = {
                Button(onClick = { viewModel.onAction(BackupAction.RestaurarBackupLocal(backupLocalParaRestaurar!!.nome)); backupLocalParaRestaurar = null }) { Text("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { backupLocalParaRestaurar = null }) { Text("Cancelar") } }
        )
    }

    if (showConfirmExcluirTudo) {
        ThemedAlertDialog(
            onDismissRequest = { showConfirmExcluirTudo = false },
            icon = { Icon(Icons.Outlined.DeleteSweep, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Excluir Todos os Backups") },
            text = { Text("Deseja excluir permanentemente todos os arquivos de backup local deste emprego?\n\nEsta ação não pode ser desfeita.") },
            confirmButton = {
                TextButton(onClick = { showConfirmExcluirTudo = false; viewModel.onAction(BackupAction.ExcluirTodosBackupsLocais) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Excluir Tudo") }
            },
            dismissButton = { TextButton(onClick = { showConfirmExcluirTudo = false }) { Text("Cancelar") } }
        )
    }

    if (backupLocalParaExcluir != null) {
        ThemedAlertDialog(
            onDismissRequest = { backupLocalParaExcluir = null },
            icon = { Icon(Icons.Outlined.DeleteSweep, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Excluir Backup") },
            text = { Text("Deseja excluir o arquivo '${backupLocalParaExcluir!!.nome}'?") },
            confirmButton = {
                TextButton(onClick = { viewModel.onAction(BackupAction.ExcluirBackupLocal(backupLocalParaExcluir!!.nome)); backupLocalParaExcluir = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { backupLocalParaExcluir = null }) { Text("Cancelar") } }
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
                        Instant.ofEpochMilli(uiState.ultimoBackupQualquerNuvem!!), ZoneId.systemDefault()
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
                                Text("Último backup em nuvem", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("$data • $provedorNome", style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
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
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                Row(modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { showConfirmExcluirTudo = true },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        contentPadding = PaddingValues(0.dp)) {
                                        Text("Limpar Todos", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                uiState.backupsLocais.take(5).forEachIndexed { index, backup ->
                                    val data = LocalDateTime.ofInstant(Instant.ofEpochMilli(backup.dataCriacao), ZoneId.systemDefault())
                                        .format(DateFormatters.DATA_HORA)
                                    ListItem(
                                        headlineContent = { Text(data) },
                                        supportingContent = { Text(backup.tamanho.formatarTamanho()) },
                                        leadingContent = { Icon(Icons.Outlined.Storage, null, tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)) },
                                        trailingContent = {
                                            Row {
                                                IconButton(onClick = { viewModel.onAction(BackupAction.TestarIntegridadeLocal(backup.nome)) }) {
                                                    Icon(Icons.Outlined.Info, "Verificar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                IconButton(onClick = { backupLocalParaRestaurar = backup }) {
                                                    Icon(Icons.Outlined.Restore, "Restaurar", tint = MaterialTheme.colorScheme.primary)
                                                }
                                                IconButton(onClick = { backupLocalParaExcluir = backup }) {
                                                    Icon(Icons.Outlined.DeleteSweep, "Excluir", tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        },
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                                    )
                                    if (index < uiState.backupsLocais.size - 1 && index < 4) {
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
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
                    onExportarImagens = { viewModel.iniciarExportacaoImagens() },
                    onImportarBanco = { viewModel.iniciarImportacao() },
                    onImportarImagens = { viewModel.iniciarImportacaoImagens() }
                )
            }

            // ── MIGRAÇÃO ─────────────────────────────────────────────────────
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader("Migração de Dados", Icons.Outlined.SwapHoriz)
                    ThemedOutlinedSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Importe seus pontos e ausências de outro app diretamente para o MeuPonto.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = onNavigateToImportarPontoFacil, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Outlined.FileOpen, null); Spacer(Modifier.width(8.dp)); Text("Importar do Ponto Fácil (.xlsx)")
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
                                Icon(Icons.Outlined.DeleteSweep, null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Limpar Dados Antigos", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error)
                                    Text("Remover registros de ponto anteriores a uma data específica", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                            style = MaterialTheme.typography.titleMedium,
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
                                    IconButton(onClick = { if (uiState.mesesParaLimpeza > 1) viewModel.onAction(BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza - 1)) }, enabled = uiState.mesesParaLimpeza > 1) {
                                        Text("-", style = MaterialTheme.typography.headlineSmall)
                                    }
                                    Text("${uiState.mesesParaLimpeza} meses", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                                    IconButton(onClick = { viewModel.onAction(BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza + 1)) }) {
                                        Text("+", style = MaterialTheme.typography.headlineSmall)
                                    }
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { showConfirmLimpeza = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.DeleteSweep, null); Spacer(Modifier.width(8.dp)); Text("Limpar Dados Agora")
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
                                    style = MaterialTheme.typography.labelMedium,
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
                                    style = MaterialTheme.typography.labelMedium,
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
                                    style = MaterialTheme.typography.labelMedium,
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
    onExportarImagens: () -> Unit,
    onImportarBanco: () -> Unit,
    onImportarImagens: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader("Arquivo Local", Icons.Outlined.Storage)
        ThemedOutlinedSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(adaptive.cardPadding)) {

                // ── Exportar ─────────────────────────────────────────────────
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CloudUpload, null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                Text("Salve uma cópia de segurança fora da pasta do aplicativo.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onExportarBanco, enabled = !isProcessando, modifier = Modifier.fillMaxWidth()) {
                    if (isProcessando && operacaoAtual == "exportar") {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(Icons.Outlined.CloudUpload, null); Spacer(Modifier.width(8.dp)); Text("Exportar Banco de Dados")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onExportarImagens, enabled = !isProcessando, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Storage, null); Spacer(Modifier.width(8.dp)); Text("Exportar Imagens")
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                // ── Importar ─────────────────────────────────────────────────
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CloudDownload, null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Importar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                Text("Restaure seus dados a partir de um arquivo local.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onImportarBanco, enabled = !isProcessando, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.CloudDownload, null); Spacer(Modifier.width(8.dp)); Text("Importar Banco de Arquivo")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onImportarImagens, enabled = !isProcessando, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Storage, null); Spacer(Modifier.width(8.dp)); Text("Importar Imagens de Arquivo")
                }
                Spacer(Modifier.height(8.dp))
                ThemedOutlinedSurface(
                    accentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("A importação substitui todos os dados atuais.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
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
                Text(descricaoServico, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAutenticar,
                    enabled = !isProcessando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isProcessando && operacaoAtual == operacaoAutenticar) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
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
                    Icon(Icons.Outlined.AccountCircle, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Conectado como", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    TextButton(onClick = onDeslogar) { Text("Sair", color = MaterialTheme.colorScheme.error) }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Backup Automático", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text("Diário (Wi-Fi + Carregando)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = backupAtivo, onCheckedChange = onToggleAutomatico)
                }

                ultimoBackup?.let { ts ->
                    Spacer(Modifier.height(8.dp))
                    val data = LocalDateTime.ofInstant(Instant.ofEpochMilli(ts), ZoneId.systemDefault())
                        .format(DateFormatters.DATA_HORA)
                    Text("Último backup: $data", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                }

                Spacer(Modifier.height(16.dp))

                Button(onClick = onBackupAgora, enabled = !isProcessando, modifier = Modifier.fillMaxWidth()) {
                    if (isProcessando && operacaoAtual == operacaoBackup) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(Icons.Outlined.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Fazer Backup Agora")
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
                Row(modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onExcluirTodos,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(0.dp)) {
                        Text("Limpar Todos", style = MaterialTheme.typography.labelSmall)
                    }
                }
                backups.take(5).forEachIndexed { index, backup ->
                    val data = LocalDateTime.ofInstant(Instant.ofEpochMilli(backup.modifiedTime), ZoneId.systemDefault())
                        .format(DateFormatters.DATA_HORA)
                    ListItem(
                        headlineContent = { Text(data) },
                        supportingContent = { Text("Tamanho: ${backup.size.formatarTamanho()}") },
                        leadingContent = { Icon(Icons.Outlined.CloudDownload, null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)) },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { onRestaurar(backup) }) {
                                    Icon(Icons.Outlined.Restore, "Restaurar", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onExcluir(backup) }) {
                                    Icon(Icons.Outlined.DeleteSweep, "Excluir", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    if (index < backups.size - 1 && index < 4) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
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
            val data = LocalDateTime.ofInstant(Instant.ofEpochMilli(backup.modifiedTime), ZoneId.systemDefault())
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
            val data = LocalDateTime.ofInstant(Instant.ofEpochMilli(backup.modifiedTime), ZoneId.systemDefault())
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
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp)) {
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
                    thickness = 0.7.dp,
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
