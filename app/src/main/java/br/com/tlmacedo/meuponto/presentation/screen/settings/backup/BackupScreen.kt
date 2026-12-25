package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight

@Composable
fun BackupScreen(
    onNavigateBack: () -> Unit,
    onNavigateToImportarPontoFacil: () -> Unit = {},
    initialSearchTarget: String? = null,
    modifier: Modifier = Modifier,
    viewModel: BackupViewModel = hiltViewModel()
) {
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

    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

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
                title = stringResource(R.string.backup_backup_e_dados),
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { padding ->
        BackupCorpo(
            uiState = uiState,
            dialogos = dialogos,
            onAction = viewModel::onAction,
            onExportar = viewModel::iniciarExportacao,
            onRestaurarDeArquivo = viewModel::iniciarImportacao,
            onImportarPontoFacil = onNavigateToImportarPontoFacil,
            onEscolherPasta = { pastaBackupsLauncher.launch(pastaDownloadPublicaUriHint) },
            alvoBusca = initialSearchTarget,
            alvoDestacado = highlightedTarget,
            modifier = Modifier.padding(padding),
        )
    }
}
