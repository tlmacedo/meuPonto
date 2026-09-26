package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import br.com.tlmacedo.meuponto.util.pluralizar
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDownload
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.BackupPeriodo
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.ads.rememberAdsInterstitialManager
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionHeader
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.util.reiniciarAplicativoAposRestauracao
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.formatarTamanho
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipFile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupScreen(
    onNavigateBack: () -> Unit,
    onNavigateToImportarPontoFacil: () -> Unit = {},
    initialSearchTarget: String? = null,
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

    // rememberSaveable (não remember): o Custom Tabs abre fora do processo do app e o
    // Android pode matar o processo do MeuPonto em segundo plano por pressão de memória
    // enquanto o usuário está logando na nuvem. Com remember simples, isso zerava o
    // code_verifier ao voltar (processo recriado do zero), fazendo a troca do código
    // OAuth falhar silenciosamente — sintoma relatado: login trava/falha sem mensagem
    // de erro. rememberSaveable sobrevive à recriação do processo via savedInstanceState.
    var dropboxCodeVerifier by rememberSaveable { mutableStateOf("") }
    var oneDriveCodeVerifier by rememberSaveable { mutableStateOf("") }
    var googleDriveCodeVerifier by rememberSaveable { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let {
            context.contentResolver.openOutputStream(it)?.let { outputStream ->
                viewModel.onAction(BackupAction.ExportarBackup(outputStream))
            }
        }
    }

    var uriBackupParaImportar by remember { mutableStateOf<Uri?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { uriBackupParaImportar = it }
    }

    // Seletor da pasta pública de backups internos (ex.: Download/MeuPonto).
    // A permissão é persistida no ViewModel; depois disso a lista passa a exibir
    // os arquivos dessa pasta, que sobrevivem à desinstalação do app.
    val pastaBackupsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { viewModel.onAction(BackupAction.DefinirPastaPublica(it)) }
    }
    // Hint para o seletor ABRIR dentro da pasta pública Download — mas o usuário
    // não pode SELECIONAR a raiz de Download nem uma pasta em Android/data/...:
    // o Android bloqueia essas duas diretamente via SAF desde o Android 11
    // (botão "Usar esta pasta" fica desabilitado / mensagem "Para proteger sua
    // privacidade, escolha outra pasta" — CHM-20260811-99D8F123). O usuário
    // precisa criar/entrar na subpasta "MeuPonto" dentro de Download e
    // selecionar essa subpasta, nunca o Download em si.
    val pastaDownloadPublicaUriHint = remember {
        DocumentsContract.buildTreeDocumentUri(
            "com.android.externalstorage.documents",
            "primary:Download"
        )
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
    var showBackupsLocaisModal by remember { mutableStateOf(false) }
    var showAjudaBackupsTooltip by remember { mutableStateOf(false) }
    var backupLocalParaDetalhes by remember { mutableStateOf<LocalBackupFile?>(null) }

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

    var showBackupNuvemExpandido by remember { mutableStateOf(false) }
    var showAgendamentoExpandido by remember { mutableStateOf(false) }
    var showExportarPacoteExpandido by remember { mutableStateOf(false) }
    var showMigracaoExpandida by remember { mutableStateOf(false) }
    var showManutencaoExpandida by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    LaunchedEffect(initialSearchTarget) {
        val index = when (initialSearchTarget) {
            SettingsSearchTargets.BACKUP_NUVEM -> 1
            SettingsSearchTargets.BACKUP_AGENDAMENTO -> 2
            SettingsSearchTargets.BACKUP_LOCAL -> 3
            SettingsSearchTargets.BACKUP_EXPORTAR -> 4
            SettingsSearchTargets.BACKUP_MIGRACAO -> 5
            SettingsSearchTargets.BACKUP_MANUTENCAO -> 6
            else -> null
        }
        when (initialSearchTarget) {
            SettingsSearchTargets.BACKUP_NUVEM -> showBackupNuvemExpandido = true
            SettingsSearchTargets.BACKUP_AGENDAMENTO -> showAgendamentoExpandido = true
            SettingsSearchTargets.BACKUP_EXPORTAR -> showExportarPacoteExpandido = true
            SettingsSearchTargets.BACKUP_MIGRACAO -> showMigracaoExpandida = true
            SettingsSearchTargets.BACKUP_MANUTENCAO -> showManutencaoExpandida = true
        }
        index?.let { listState.animateScrollToItem(it) }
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
                    context.reiniciarAplicativoAposRestauracao()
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

                is BackupEvent.SolicitarAutenticacaoGoogleDrive -> {
                    googleDriveCodeVerifier = evento.codeVerifier
                    val intent = CustomTabsIntent.Builder().build()
                    intent.launchUrl(context, Uri.parse(evento.authUrl))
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
            val erroOAuth = uri.getQueryParameter("error")
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_deeplink_recebido host=%s path=%s codePresente=%s erro=%s",
                uri.host, uri.path, (!code.isNullOrBlank()).toString(), erroOAuth
            )
            when {
                uri.host == "dropbox-auth" -> {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                        "evento=backup_nuvem_deeplink_match provider=DROPBOX codeVerifierPresente=%s",
                        dropboxCodeVerifier.isNotBlank().toString()
                    )
                    viewModel.onDropboxAuthResult(code, dropboxCodeVerifier)
                }

                uri.host == "onedrive-auth" -> {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                        "evento=backup_nuvem_deeplink_match provider=ONEDRIVE codeVerifierPresente=%s",
                        oneDriveCodeVerifier.isNotBlank().toString()
                    )
                    viewModel.onOneDriveAuthResult(code, oneDriveCodeVerifier)
                }

                uri.path == "/oauth2redirect" -> {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                        "evento=backup_nuvem_deeplink_match provider=GOOGLE_DRIVE codeVerifierPresente=%s",
                        googleDriveCodeVerifier.isNotBlank().toString()
                    )
                    viewModel.onGoogleDriveAuthResult(code, googleDriveCodeVerifier)
                }

                else -> Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                    "evento=backup_nuvem_deeplink_sem_match host=%s path=%s", uri.host, uri.path
                )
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

    if (uriBackupParaImportar != null) {
        ThemedAlertDialog(
            onDismissRequest = { uriBackupParaImportar = null },
            icon = { Icon(Icons.Outlined.Restore, null, tint = MaterialTheme.colorScheme.primary) },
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
            state = listState,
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

            }

            // ── BACKUP EM NUVEM (colapsável) ──────────────────────────────────
            item {
                val provedoresConectados = listOfNotNull(
                    if (uiState.isGoogleAutenticado) "Google" else null,
                    if (uiState.isDropboxAutenticado) "Dropbox" else null,
                    if (uiState.isOneDriveAutenticado) "OneDrive" else null
                )

                CollapsibleBackupSectionCard(
                    title = "Backup em Nuvem",
                    summary = if (provedoresConectados.isEmpty()) {
                        "Nenhum serviço conectado"
                    } else {
                        "Conectado: ${provedoresConectados.joinToString()}"
                    },
                    icon = Icons.Outlined.Cloud,
                    expanded = showBackupNuvemExpandido,
                    onToggle = { showBackupNuvemExpandido = !showBackupNuvemExpandido },
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.BACKUP_NUVEM,
                        MaterialTheme.colorScheme.primary,
                    )
                ) {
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
                        onToggleOneDrive = { viewModel.onAction(BackupAction.ToggleBackupOneDrive(it)) },
                        showHeader = false
                    )
                }
            }

            // ── AGENDAMENTO DO BACKUP AUTOMÁTICO (local + nuvem) ──────────────
            item {
                CollapsibleBackupSectionCard(
                    title = "Agendamento do Backup Automático",
                    summary = "${uiState.backupPeriodo.descricao} às %02d:%02d".format(
                        uiState.backupHora, uiState.backupMinuto
                    ),
                    icon = Icons.Outlined.History,
                    expanded = showAgendamentoExpandido,
                    onToggle = { showAgendamentoExpandido = !showAgendamentoExpandido },
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.BACKUP_AGENDAMENTO,
                        MaterialTheme.colorScheme.primary,
                    )
                ) {
                    AgendamentoBackupSection(
                        backupAutomaticoLocalAtivo = uiState.backupAutomaticoLocalAtivo,
                        backupPeriodo = uiState.backupPeriodo,
                        backupHora = uiState.backupHora,
                        backupMinuto = uiState.backupMinuto,
                        onToggleBackupLocal = {
                            viewModel.onAction(BackupAction.ToggleBackupAutomaticoLocal(it))
                        },
                        onAlterarAgendamento = { periodo, hora, minuto ->
                            viewModel.onAction(
                                BackupAction.AlterarAgendamentoBackup(periodo, hora, minuto)
                            )
                        }
                    )
                }
            }

            // ── BACKUPS INTERNOS ─────────────────────────────────────────────
            // A seção aparece sempre: com a lista quando há backups; com um convite
            // para escolher a pasta pública (Download/MeuPonto) quando ainda não há
            // acesso — senão o usuário não tem como descobrir por que a lista sumiu.
            item {
                Column(
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.BACKUP_LOCAL,
                        MaterialTheme.colorScheme.primary,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {

                    if (uiState.backupsLocais.isNotEmpty()) {
                        BackupsLocaisResumoSection(
                            backups = uiState.backupsLocais,
                            onAbrirLista = { showBackupsLocaisModal = true },
                            onAbrirAjuda = { showAjudaBackupsTooltip = true },
                            onInfoUltimo = { backup ->
                                backupLocalParaDetalhes = backup
                            },
                            onRestaurarUltimo = { backup ->
                                backupLocalParaRestaurar = backup
                            },
                            onExcluirUltimo = { backup ->
                                backupLocalParaExcluir = backup
                            }
                        )
                    } else {
                        EscolherPastaBackupsCard(
                            pastaConfigurada = uiState.pastaPublicaConfigurada,
                            onEscolherPasta = {
                                pastaBackupsLauncher.launch(
                                    pastaDownloadPublicaUriHint
                                )
                            }
                        )
                    }

                    if (uiState.backupsLocais.isNotEmpty() && !uiState.pastaPublicaConfigurada) {
                        TextButton(onClick = {
                            pastaBackupsLauncher.launch(
                                pastaDownloadPublicaUriHint
                            )
                        }) {
                            Text(
                                "Usar a pasta Download/MeuPonto para os backups",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // ── ARQUIVO LOCAL (exportar) ─────────────────────────────────────
            item {
                CollapsibleBackupSectionCard(
                    title = "Exportar Pacote Completo",
                    summary = "ZIP completo com banco, comprovantes, logos e preferências",
                    icon = Icons.Outlined.FilePresent,
                    expanded = showExportarPacoteExpandido,
                    onToggle = { showExportarPacoteExpandido = !showExportarPacoteExpandido },
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.BACKUP_EXPORTAR,
                        MaterialTheme.colorScheme.primary,
                    )
                ) {
                    ArquivoLocalSection(
                        isProcessando = uiState.isProcessando,
                        operacaoAtual = uiState.operacaoAtual,
                        onExportarBanco = { viewModel.iniciarExportacao() },
                        onImportarArquivo = { viewModel.iniciarImportacao() }
                    )
                }
            }

            // ── MIGRAÇÃO ─────────────────────────────────────────────────────
            item {
                CollapsibleBackupSectionCard(
                    title = "Migração de Dados",
                    summary = "Importar pontos e ausências do Ponto Fácil",
                    icon = Icons.Outlined.SwapHoriz,
                    expanded = showMigracaoExpandida,
                    onToggle = { showMigracaoExpandida = !showMigracaoExpandida },
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.BACKUP_MIGRACAO,
                        MaterialTheme.colorScheme.primary,
                    )
                ) {
                    ThemedOutlinedSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        accentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                "Importe pontos e ausências de outro app diretamente para o MeuPonto.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onNavigateToImportarPontoFacil,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(28.dp)
                            ) {
                                Icon(Icons.Outlined.FileOpen, null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Importar do Ponto Fácil (.xlsx)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // ── MANUTENÇÃO ───────────────────────────────────────────────────
            item {
                CollapsibleBackupSectionCard(
                    title = "Manutenção",
                    summary = "Limpeza de registros antigos com backup recomendado",
                    icon = Icons.Outlined.DeleteSweep,
                    expanded = showManutencaoExpandida,
                    onToggle = { showManutencaoExpandida = !showManutencaoExpandida },
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.BACKUP_MANUTENCAO,
                        MaterialTheme.colorScheme.primary,
                    ),
                    accentColor = MaterialTheme.colorScheme.error
                ) {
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
                                        IconButton(
                                            onClick = {
                                                if (uiState.mesesParaLimpeza > 1) {
                                                    viewModel.onAction(
                                                        BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza - 1)
                                                    )
                                                }
                                            },
                                            enabled = uiState.mesesParaLimpeza > 1
                                        ) {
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
                                        IconButton(
                                            onClick = {
                                                viewModel.onAction(
                                                    BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza + 1)
                                                )
                                            }
                                        ) {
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
                                        IconButton(
                                            onClick = {
                                                if (uiState.mesesParaLimpeza > 1) {
                                                    viewModel.onAction(
                                                        BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza - 1)
                                                    )
                                                }
                                            },
                                            enabled = uiState.mesesParaLimpeza > 1
                                        ) {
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
                                        IconButton(
                                            onClick = {
                                                viewModel.onAction(
                                                    BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza + 1)
                                                )
                                            }
                                        ) {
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
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(28.dp)
                            ) {
                                Icon(Icons.Outlined.DeleteSweep, null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Limpar Dados Agora",
                                    fontWeight = FontWeight.Bold
                                )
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
            SectionHeader("Backup em Nuvem", Icons.Outlined.Cloud)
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

/**
 * Configuração global do agendamento do backup automático (período + horário), aplicada
 * a todos os destinos automáticos ativos (local e/ou nuvem). O toggle de backup local é
 * independente dos toggles de nuvem (cada card de provedor tem o seu próprio).
 */
@Composable
private fun AgendamentoBackupSection(
    backupAutomaticoLocalAtivo: Boolean,
    backupPeriodo: BackupPeriodo,
    backupHora: Int,
    backupMinuto: Int,
    onToggleBackupLocal: (Boolean) -> Unit,
    onAlterarAgendamento: (periodo: BackupPeriodo, hora: Int, minuto: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTimePicker by remember { mutableStateOf(false) }

    if (showTimePicker) {
        TimePickerDialog(
            titulo = "Horário do backup automático",
            horaInicial = LocalTime.of(backupHora, backupMinuto),
            onConfirm = { hora ->
                onAlterarAgendamento(backupPeriodo, hora.hour, hora.minute)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    ThemedOutlinedSurface(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Backup local automático",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Salva um pacote no dispositivo, sem precisar de nuvem",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = backupAutomaticoLocalAtivo, onCheckedChange = onToggleBackupLocal)
            }

            HorizontalDivider()

            Text(
                "Período e horário valem para o backup local e para os provedores de nuvem com backup automático ativo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BackupPeriodo.entries.forEach { periodo ->
                    val selecionado = periodo == backupPeriodo
                    OutlinedButton(
                        onClick = { onAlterarAgendamento(periodo, backupHora, backupMinuto) },
                        modifier = Modifier.weight(1f),
                        colors = if (selecionado) {
                            ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            ButtonDefaults.outlinedButtonColors()
                        }
                    ) {
                        Text(periodo.descricao, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            OutlinedButton(
                onClick = { showTimePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.History, null)
                Spacer(Modifier.width(8.dp))
                Text("Horário: %02d:%02d".format(backupHora, backupMinuto))
            }
        }
    }
}

@Composable
private fun BackupChevronIndicator(
    expanded: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(24.dp)) {
        val strokeWidth = 3.2.dp.toPx()

        val left = Offset(
            x = size.width * 0.24f,
            y = if (expanded) size.height * 0.62f else size.height * 0.38f
        )
        val center = Offset(
            x = size.width * 0.50f,
            y = if (expanded) size.height * 0.38f else size.height * 0.62f
        )
        val right = Offset(
            x = size.width * 0.76f,
            y = if (expanded) size.height * 0.62f else size.height * 0.38f
        )

        drawLine(
            color = color,
            start = left,
            end = center,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = center,
            end = right,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}


@Composable
private fun CollapsibleBackupSectionCard(
    title: String,
    summary: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        accentColor = accentColor
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle, role = Role.Button)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.11f)
                ) {
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
                ) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BackupChevronIndicator(
                            expanded = expanded,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (expanded) {
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    content()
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
    onImportarArquivo: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Pacote restaurável completo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Exporte um ZIP com banco, imagens, logos e preferências. Depois você poderá validar e restaurar esse pacote pela própria tela.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Nome esperado: meuponto_back_yyyymmdd_hhmmss.zip",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Button(
                onClick = onExportarBanco,
                // Só desabilita enquanto a EXPORTAÇÃO em si está rodando — isProcessando
                // sozinho é uma flag compartilhada por toda a tela (qualquer nuvem, backup
                // local, restauração...), então usá-la aqui travava este botão mesmo com a
                // pasta pública já configurada e nada relacionado à exportação em andamento.
                enabled = !(isProcessando && operacaoAtual == "exportar"),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                if (isProcessando && operacaoAtual == "exportar") {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Outlined.FilePresent, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = "Exportar Pacote Completo",
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onImportarArquivo,
                enabled = !(isProcessando && operacaoAtual == "importar"),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                if (isProcessando && operacaoAtual == "importar") {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Outlined.FileOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = "Importar de um Arquivo",
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "Use esta opção para escolher diretamente um arquivo .zip de backup em qualquer pasta do aparelho, sem precisar conceder acesso a uma pasta inteira.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


@Composable
private fun BackupsLocaisResumoSection(
    backups: List<LocalBackupFile>,
    onAbrirLista: () -> Unit,
    onAbrirAjuda: () -> Unit,
    onInfoUltimo: (LocalBackupFile) -> Unit,
    onRestaurarUltimo: (LocalBackupFile) -> Unit,
    onExcluirUltimo: (LocalBackupFile) -> Unit,
    modifier: Modifier = Modifier
) {
    val ultimoBackup = backups.firstOrNull() ?: return
    val tamanhoTotal = backups.sumOf { it.tamanho }
    val dataFormatada = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").format(
        Instant.ofEpochMilli(ultimoBackup.dataCriacao)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
    )

    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
                ) {
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Backups Internos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pluralizar(backups.size, "backup", "backups")} • ${tamanhoTotal.formatarTamanho()} no total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Último backup em $dataFormatada • ${ultimoBackup.tamanho.formatarTamanho()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onAbrirLista) {
                        Text("Ver todos")
                    }
                    IconButton(
                        onClick = onAbrirAjuda,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = "Ajuda sobre validação do backup",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                    ) {
                        Box(
                            modifier = Modifier.padding(11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Pacote mais recente",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = dataFormatada,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ultimoBackup.tamanho.formatarTamanho(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    BackupLocalActionsRow(
                        backup = ultimoBackup,
                        onInfo = onInfoUltimo,
                        onRestaurar = onRestaurarUltimo,
                        onExcluir = onExcluirUltimo
                    )
                }
            }
        }
    }
}





@Composable
private fun BackupsLocaisModal(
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
                Icons.Outlined.Storage,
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
private fun BackupLocalModalRow(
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
                icon = Icons.Outlined.Storage,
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
private fun BackupLocalActionsRow(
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
                Icons.Outlined.Info,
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
                Icons.Outlined.Restore,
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
                Icons.Outlined.DeleteSweep,
                contentDescription = "Excluir backup",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private data class BackupArquivoDetalhes(
    val manifestoOk: Boolean,
    val bancoOk: Boolean,
    val entradasZip: Int,
    val tamanhoBanco: Long,
    val tamanhoImagens: Long,
    val quantidadeImagens: Int,
    val tamanhoLogos: Long,
    val quantidadeLogos: Int,
    val tamanhoComprovantes: Long,
    val quantidadeComprovantes: Int,
    val tamanhoChamados: Long,
    val quantidadeChamados: Int,
    val quantidadeDatastore: Int,
    val empregos: Int,
    val registros: Int,
    val feriados: Int,
    val ausencias: Int,
    val fotosComprovantes: Int,
    val marcadores: Int,
    val tabelasLidas: Int,
    val erro: String? = null
) {
    companion object {
        fun erro(mensagem: String): BackupArquivoDetalhes =
            BackupArquivoDetalhes(
                manifestoOk = false,
                bancoOk = false,
                entradasZip = 0,
                tamanhoBanco = 0L,
                tamanhoImagens = 0L,
                quantidadeImagens = 0,
                tamanhoLogos = 0L,
                quantidadeLogos = 0,
                tamanhoComprovantes = 0L,
                quantidadeComprovantes = 0,
                tamanhoChamados = 0L,
                quantidadeChamados = 0,
                quantidadeDatastore = 0,
                empregos = 0,
                registros = 0,
                feriados = 0,
                ausencias = 0,
                fotosComprovantes = 0,
                marcadores = 0,
                tabelasLidas = 0,
                erro = mensagem
            )
    }
}

private suspend fun carregarDetalhesReaisDoBackup(caminhoBackup: String): BackupArquivoDetalhes =
    withContext(Dispatchers.IO) {
        runCatching {
            val backupFile = File(caminhoBackup)
            require(backupFile.exists() && backupFile.isFile) {
                "Arquivo de backup não encontrado"
            }

            ZipFile(backupFile).use { zip ->
                val entries = zip.entries().asSequence().toList()
                val manifestEntry = zip.getEntry("manifest/backup_manifest.txt")
                val databaseEntry = zip.getEntry("database/meuponto.db")
                    ?: throw IllegalArgumentException("Banco database/meuponto.db não encontrado no ZIP")

                val imagemEntries = entries.filter {
                    !it.isDirectory && it.name.startsWith("files/images/")
                }
                val logoEntries = entries.filter {
                    !it.isDirectory && it.name.startsWith("files/logos/")
                }
                val comprovanteEntries = entries.filter {
                    !it.isDirectory && it.name.startsWith("files/comprovantes/")
                }
                val chamadoEntries = entries.filter {
                    !it.isDirectory && it.name.startsWith("files/chamados/")
                }
                val datastoreEntries = entries.filter {
                    !it.isDirectory && it.name.startsWith("datastore/")
                }

                val tempDir = File(
                    backupFile.parentFile ?: File(System.getProperty("java.io.tmpdir") ?: "."),
                    ".meuponto_backup_stats_${System.currentTimeMillis()}"
                ).apply { mkdirs() }

                try {
                    val tempDb = File(tempDir, "meuponto.db")

                    zip.getInputStream(databaseEntry).use { input ->
                        tempDb.outputStream().buffered().use { output ->
                            input.copyTo(output)
                        }
                    }

                    val contagens = lerContagensDoBancoBackup(tempDb)

                    BackupArquivoDetalhes(
                        manifestoOk = manifestEntry != null,
                        bancoOk = true,
                        entradasZip = entries.size,
                        tamanhoBanco = tempDb.length(),
                        tamanhoImagens = imagemEntries.sumOf { tamanhoZipEntry(it.size) },
                        quantidadeImagens = imagemEntries.size,
                        tamanhoLogos = logoEntries.sumOf { tamanhoZipEntry(it.size) },
                        quantidadeLogos = logoEntries.size,
                        tamanhoComprovantes = comprovanteEntries.sumOf { tamanhoZipEntry(it.size) },
                        quantidadeComprovantes = comprovanteEntries.size,
                        tamanhoChamados = chamadoEntries.sumOf { tamanhoZipEntry(it.size) },
                        quantidadeChamados = chamadoEntries.size,
                        quantidadeDatastore = datastoreEntries.size,
                        empregos = contagens["empregos"] ?: 0,
                        registros = contagens["pontos"] ?: 0,
                        feriados = contagens["feriados"] ?: 0,
                        ausencias = contagens["ausencias"] ?: 0,
                        fotosComprovantes = contagens["fotos_comprovante"] ?: 0,
                        marcadores = contagens["marcadores"] ?: 0,
                        tabelasLidas = contagens.size
                    )
                } finally {
                    runCatching { tempDir.deleteRecursively() }
                }
            }
        }.getOrElse { error ->
            BackupArquivoDetalhes.erro(error.message ?: error::class.java.simpleName)
        }
    }

private fun tamanhoZipEntry(size: Long): Long =
    if (size > 0L) size else 0L

private fun lerContagensDoBancoBackup(databaseFile: File): Map<String, Int> {
    val tabelas = listOf(
        "empregos",
        "pontos",
        "feriados",
        "ausencias",
        "fotos_comprovante",
        "marcadores",
        "usuarios",
        "chamados",
        "historico_chamados",
        "ajustes_saldo",
        "evento_banco_horas",
        "fechamentos_periodo"
    )

    val contagens = linkedMapOf<String, Int>()
    var sqliteDatabase: SQLiteDatabase? = null

    try {
        sqliteDatabase = SQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )

        tabelas.forEach { tabela ->
            runCatching {
                sqliteDatabase.rawQuery("SELECT COUNT(*) FROM $tabela", null).use { cursor ->
                    if (cursor.moveToFirst()) {
                        contagens[tabela] = cursor.getInt(0)
                    }
                }
            }
        }
    } finally {
        sqliteDatabase?.close()
    }

    return contagens
}

@Composable
private fun BackupLocalDetalhesDialog(
    backup: LocalBackupFile,
    totalBackups: Int,
    tamanhoTotalBackups: Long,
    onDismiss: () -> Unit,
    onValidar: (LocalBackupFile) -> Unit,
    onRestaurar: (LocalBackupFile) -> Unit,
    onExcluir: (LocalBackupFile) -> Unit
) {
    var detalhes by remember(backup.caminho, backup.dataCriacao) {
        mutableStateOf<BackupArquivoDetalhes?>(null)
    }

    LaunchedEffect(backup.caminho, backup.dataCriacao) {
        detalhes = carregarDetalhesReaisDoBackup(backup.caminho)
    }

    val dataFormatada = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").format(
        Instant.ofEpochMilli(backup.dataCriacao)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
    )

    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Outlined.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Detalhes do backup") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    ThemedOutlinedSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BackupDetalheItem("Arquivo", backup.nome)
                            BackupDetalheItem("Data", dataFormatada)
                            BackupDetalheItem("Tamanho do pacote", backup.tamanho.formatarTamanho())
                            BackupDetalheItem("Origem", "Backup interno local")
                            BackupDetalheItem("Backups na pasta", totalBackups.toString())
                            BackupDetalheItem(
                                "Tamanho total da pasta",
                                tamanhoTotalBackups.formatarTamanho()
                            )
                        }
                    }
                }

                item {
                    when {
                        detalhes == null -> {
                            ThemedOutlinedSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Lendo estatísticas reais do backup...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        detalhes?.erro != null -> {
                            ThemedOutlinedSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                accentColor = MaterialTheme.colorScheme.error
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Não foi possível ler as estatísticas internas",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = detalhes?.erro.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        else -> {
                            BackupStatsReaisSection(detalhes = detalhes!!)
                        }
                    }
                }

                item {
                    Text(
                        text = "Use 'Validar integridade' para confirmar a consistência do pacote antes de restaurar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onValidar(backup) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Validar")
                        }

                        OutlinedButton(
                            onClick = { onRestaurar(backup) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Restaurar")
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { onExcluir(backup) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(
                            Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Excluir backup",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}

@Composable
private fun BackupStatsReaisSection(
    detalhes: BackupArquivoDetalhes
) {
    ThemedOutlinedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Conteúdo real do pacote",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            BackupMetricRow(
                metrics = listOf(
                    "Empregos" to detalhes.empregos.toString(),
                    "Registros" to detalhes.registros.toString(),
                    "Feriados" to detalhes.feriados.toString()
                )
            )

            BackupMetricRow(
                metrics = listOf(
                    "Ausências" to detalhes.ausencias.toString(),
                    "Fotos" to detalhes.fotosComprovantes.toString(),
                    "Marcadores" to detalhes.marcadores.toString()
                )
            )

            BackupMetricRow(
                metrics = listOf(
                    "Banco DB" to detalhes.tamanhoBanco.formatarTamanho(),
                    "Comprovantes" to detalhes.tamanhoComprovantes.formatarTamanho(),
                    "Logos" to detalhes.tamanhoLogos.formatarTamanho()
                )
            )

            HorizontalDivider(
                thickness = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            BackupDetalheItem(
                titulo = "Manifesto",
                valor = if (detalhes.manifestoOk) "Encontrado" else "Ausente"
            )
            BackupDetalheItem(
                titulo = "Banco SQLite",
                valor = if (detalhes.bancoOk) "Encontrado e legível" else "Não validado"
            )
            BackupDetalheItem(
                titulo = "Entradas no ZIP",
                valor = detalhes.entradasZip.toString()
            )
            BackupDetalheItem(
                titulo = "Comprovantes no pacote",
                valor = "${pluralizar(detalhes.quantidadeComprovantes, "arquivo", "arquivos")} • ${detalhes.tamanhoComprovantes.formatarTamanho()}"
            )
            BackupDetalheItem(
                titulo = "Logos no pacote",
                valor = "${pluralizar(detalhes.quantidadeLogos, "arquivo", "arquivos")} • ${detalhes.tamanhoLogos.formatarTamanho()}"
            )
            BackupDetalheItem(
                titulo = "Chamados no pacote",
                valor = "${pluralizar(detalhes.quantidadeChamados, "arquivo", "arquivos")} • ${detalhes.tamanhoChamados.formatarTamanho()}"
            )
            BackupDetalheItem(
                titulo = "Preferências/DataStore",
                valor = pluralizar(detalhes.quantidadeDatastore, "arquivo", "arquivos")
            )
            BackupDetalheItem(
                titulo = "Tabelas lidas",
                valor = detalhes.tabelasLidas.toString()
            )
        }
    }
}

@Composable
private fun BackupMetricRow(
    metrics: List<Pair<String, String>>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        metrics.forEach { (label, value) ->
            ThemedOutlinedSurface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupDetalheItem(
    titulo: String,
    valor: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BackupsValidacaoTooltipDialog(
    onDismiss: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Outlined.TaskAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Validação guiada do backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Antes de confiar no backup para troca de aparelho, valide este fluxo:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                BackupCheckItem(
                    icon = Icons.Outlined.FilePresent,
                    text = "1. Exporte o pacote e confirme que o arquivo foi criado como ZIP."
                )

                BackupCheckItem(
                    icon = Icons.Outlined.Info,
                    text = "2. Use o ícone de informação para validar se o backup está íntegro."
                )

                BackupCheckItem(
                    icon = Icons.Outlined.Restore,
                    text = "3. Restaure somente após confirmar que os dados atuais podem ser substituídos."
                )

                BackupCheckItem(
                    icon = Icons.Outlined.CheckCircle,
                    text = "4. Em outro aparelho, reconecte serviços externos que exigirem novo login."
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Entendi")
            }
        }
    )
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
    verificando: Boolean,
    conta: String?,
    ultimoBackup: Long?,
    backupAtivo: Boolean,
    isProcessando: Boolean,
    operacaoAtual: String?,
    operacaoBackup: String,
    operacaoAutenticar: String,
    labelConectar: String,
    descricaoServico: String,
    agendamentoResumo: String,
    onAutenticar: () -> Unit,
    onDeslogar: () -> Unit,
    onBackupAgora: () -> Unit,
    onToggleAutomatico: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    // Quando já existe token salvo (isAutenticado vem do cache local, sem rede), mostra
    // o card "conectado" IMEDIATAMENTE em vez de esperar a validação de rede terminar —
    // a revalidação (verificando) roda em segundo plano e só aparece como um aviso
    // discreto dentro do próprio card. Isso evita o spinner de tela cheia demorado que
    // dava a falsa impressão de estar desconectado logo ao abrir a tela.
    if (verificando && !isAutenticado) {
        ThemedOutlinedSurface(
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .padding(adaptive.cardPadding)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Verificando conexão…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else if (!isAutenticado) {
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
                    // Só desabilita este botão enquanto a autenticação DESTE provedor
                    // está em andamento — isProcessando é uma flag única compartilhada
                    // pela tela toda (exportar, restaurar, autenticar em qualquer
                    // nuvem...), então usá-la sozinha aqui travava o botão de um
                    // provedor enquanto outro estava processando algo sem relação.
                    enabled = !(isProcessando && operacaoAtual == operacaoAutenticar),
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
                if (verificando) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Confirmando sessão em segundo plano…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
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
                            agendamentoResumo,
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
                    enabled = !(isProcessando && operacaoAtual == operacaoBackup),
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

/**
 * Estado vazio da seção "Backups Internos": convida o usuário a escolher a
 * pasta pública onde os backups ficam (ex.: Download/MeuPonto). Sem essa
 * concessão, o Android não permite ao app listar arquivos que ele não criou.
 */
@Composable
private fun EscolherPastaBackupsCard(
    pastaConfigurada: Boolean,
    onEscolherPasta: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedOutlinedSurface(
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (pastaConfigurada) {
                    "Nenhum backup encontrado na pasta configurada."
                } else {
                    "Seus backups podem estar na pasta Download/MeuPonto deste aparelho. " +
                            "No seletor que vai abrir, NÃO selecione a pasta Download " +
                            "diretamente — o Android bloqueia esse acesso desde a versão 11 " +
                            "(mensagem \"Para proteger sua privacidade, escolha outra " +
                            "pasta\"). Se a pasta MeuPonto já existe dentro de Download, " +
                            "apenas toque para ABRIR/ENTRAR nela e então toque em \"Usar " +
                            "esta pasta\" (não selecione pelo checkbox/seleção múltipla de " +
                            "fora — é preciso estar com ela aberta, como se fosse navegar " +
                            "para dentro). Se ainda não existir, toque em \"Criar nova " +
                            "pasta\", nomeie como \"MeuPonto\", entre nela e então toque em " +
                            "\"Usar esta pasta\"."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onEscolherPasta) {
                Icon(
                    imageVector = Icons.Outlined.FileOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (pastaConfigurada) "Alterar pasta de backups"
                    else "Escolher pasta de backups (Download/MeuPonto)"
                )
            }
        }
    }
}


@Composable
private fun EstatisticasCard(
    totalEmpregos: Int, totalPontos: Int, totalFeriados: Int,
    tamanhoEstimado: String, tamanhoBanco: String, tamanhoImagens: String,
    isLoading: Boolean, modifier: Modifier = Modifier
) {
    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
                ) {
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Estatísticas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Resumo do banco local e dos dados armazenados no app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
            )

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
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EstatisticaItem(
                            totalEmpregos.toString(),
                            "Empregos",
                            Icons.Outlined.FilePresent,
                            Modifier.weight(1f)
                        )
                        EstatisticaItem(
                            totalPontos.toString(),
                            "Registros",
                            Icons.Outlined.History,
                            Modifier.weight(1f)
                        )
                        EstatisticaItem(
                            totalFeriados.toString(),
                            "Feriados",
                            Icons.Outlined.TaskAlt,
                            Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EstatisticaItem(
                            tamanhoBanco,
                            "Banco DB",
                            Icons.Outlined.Storage,
                            Modifier.weight(1f)
                        )
                        EstatisticaItem(
                            tamanhoImagens,
                            "Imagens",
                            Icons.Outlined.FileOpen,
                            Modifier.weight(1f)
                        )
                        EstatisticaItem(
                            tamanhoEstimado,
                            "Total",
                            Icons.Outlined.CheckCircle,
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}






@Composable
private fun EstatisticaItem(
    valor: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            ) {
                Box(
                    modifier = Modifier.padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = valor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
