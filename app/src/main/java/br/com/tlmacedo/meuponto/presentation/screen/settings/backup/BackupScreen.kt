package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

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

    val dialogos = remember { BackupTelaDialogos() }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { dialogos.uriBackupParaImportar = it }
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

    BackupEventosEffect(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState,
        exportLauncher = exportLauncher,
        importLauncher = importLauncher,
        definirCodeVerifierGoogleDrive = { googleDriveCodeVerifier = it },
        definirCodeVerifierDropbox = { dropboxCodeVerifier = it },
        definirCodeVerifierOneDrive = { oneDriveCodeVerifier = it }
    )

    BackupOAuthDeepLinkEffect(
        viewModel = viewModel,
        mainViewModel = mainViewModel,
        dropboxCodeVerifier = { dropboxCodeVerifier },
        oneDriveCodeVerifier = { oneDriveCodeVerifier },
        googleDriveCodeVerifier = { googleDriveCodeVerifier }
    )

    // ── Dialogs ──────────────────────────────────────────────────────────────

    dialogos.BackupDialogosTela(uiState = uiState, viewModel = viewModel)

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
                    icon = IconesApp.BackupNuvem,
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
                        onRestaurarGoogle = { dialogos.backupParaRestaurar = it },
                        onExcluirGoogle = { dialogos.backupParaExcluirNuvem = it },
                        onExcluirTudoGoogle = { dialogos.showConfirmExcluirTudoNuvem = true },
                        onRestaurarDropbox = { dialogos.backupParaRestaurarDropbox = it },
                        onExcluirDropbox = { dialogos.backupParaExcluirDropbox = it },
                        onExcluirTudoDropbox = { dialogos.showConfirmExcluirTudoDropbox = true },
                        onRestaurarOneDrive = { dialogos.backupParaRestaurarOneDrive = it },
                        onExcluirOneDrive = { dialogos.backupParaExcluirOneDrive = it },
                        onExcluirTudoOneDrive = { dialogos.showConfirmExcluirTudoOneDrive = true },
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
                    icon = IconesApp.Historico,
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
                            onAbrirLista = { dialogos.showBackupsLocaisModal = true },
                            onAbrirAjuda = { dialogos.showAjudaBackupsTooltip = true },
                            onInfoUltimo = { backup ->
                                dialogos.backupLocalParaDetalhes = backup
                            },
                            onRestaurarUltimo = { backup ->
                                dialogos.backupLocalParaRestaurar = backup
                            },
                            onExcluirUltimo = { backup ->
                                dialogos.backupLocalParaExcluir = backup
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
                    icon = IconesApp.Documento,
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
                    icon = IconesApp.TrocarEmprego,
                    expanded = showMigracaoExpandida,
                    onToggle = { showMigracaoExpandida = !showMigracaoExpandida },
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.BACKUP_MIGRACAO,
                        MaterialTheme.colorScheme.primary,
                    )
                ) {
                    BackupMigracaoConteudo(onNavigateToImportarPontoFacil)
                }
            }

            // ── MANUTENÇÃO ───────────────────────────────────────────────────
            item {
                CollapsibleBackupSectionCard(
                    title = "Manutenção",
                    summary = "Limpeza de registros antigos com backup recomendado",
                    icon = IconesApp.LimparTudo,
                    expanded = showManutencaoExpandida,
                    onToggle = { showManutencaoExpandida = !showManutencaoExpandida },
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget == SettingsSearchTargets.BACKUP_MANUTENCAO,
                        MaterialTheme.colorScheme.primary,
                    ),
                    accentColor = MaterialTheme.colorScheme.error
                ) {
                    BackupManutencaoConteudo(
                        uiState = uiState,
                        onAction = { viewModel.onAction(it) },
                        onLimparAgora = { dialogos.showConfirmLimpeza = true }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
