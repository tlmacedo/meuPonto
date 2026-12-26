package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.util.compartilharPacoteChamado
import java.time.LocalDateTime

private val TIPOS_ZIP_RETORNO_CHAMADO = arrayOf(
    "application/zip",
    "application/octet-stream",
    "application/x-zip-compressed"
)


@Composable
fun ChamadoDetailScreen(
    onNavigateBack: () -> Unit,
    onAbrirChamadoRelacionado: (Long) -> Unit = {},
    viewModel: ChamadoDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val importState by viewModel.importState.collectAsState()
    val exportState by viewModel.exportState.collectAsState()
    val sincronizando by viewModel.sincronizando.collectAsState()
    val sincronizarErro by viewModel.sincronizarErro.collectAsState()
    val pendenciasSync by viewModel.pendenciasSync.collectAsState()
    val context = LocalContext.current
    var anexosResposta by remember { mutableStateOf<List<Uri>>(emptyList()) }

    // Launcher de seleção de arquivo ZIP (importação de resposta)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.onArquivoRespostaSelecionado(uri)
        }
    }

    val anexosRespostaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        anexosResposta = (anexosResposta + uris).distinct().take(10)
    }

    // Feedback de erro ao forçar sincronização manual ("Sincronizar agora").
    LaunchedEffect(sincronizarErro) {
        sincronizarErro?.let { mensagem ->
            android.widget.Toast.makeText(context, mensagem, android.widget.Toast.LENGTH_LONG)
                .show()
            viewModel.onSincronizarErroLido()
        }
    }

    // Compartilhar ZIP de resposta do usuário quando gerado
    LaunchedEffect(exportState.pendingSharePackage) {
        exportState.pendingSharePackage?.let { pacote ->
            compartilharPacoteChamado(context, pacote.uri, pacote.fileName)
            viewModel.onExportacaoMensagemLida()
        }
    }

    ChamadoDetailContent(
        uiState = uiState,
        importState = importState,
        exportState = exportState,
        onBackClick = onNavigateBack,
        onImportarResposta = { importLauncher.launch(TIPOS_ZIP_RETORNO_CHAMADO) },
        onConfirmarImportacao = viewModel::onConfirmarImportacao,
        onCancelarImportacao = viewModel::onCancelarImportacao,
        onImportacaoMensagemLida = viewModel::onImportacaoMensagemLida,
        anexosResposta = anexosResposta,
        onAdicionarAnexosResposta = {
            anexosRespostaLauncher.launch(
                arrayOf(
                    "image/*",
                    "video/*",
                    "application/pdf",
                    "text/plain"
                )
            )
        },
        onRemoverAnexoResposta = { uri ->
            anexosResposta = anexosResposta.filter { it != uri }
        },
        onExportarResposta = { descricao ->
            viewModel.onExportarResposta(descricao, anexosResposta)
            anexosResposta = emptyList()
        },
        onGerarPacoteAtual = { viewModel.onGerarPacoteAtual() },
        sincronizando = sincronizando,
        pendenciasSync = pendenciasSync,
        onSincronizarAgora = viewModel::onSincronizarAgora,
        onCompartilharPacoteAtual = viewModel::onCompartilharPacoteAtual,
        onCompartilharUltimaResposta = viewModel::onCompartilharUltimaRespostaUsuario,
        onMarcarComoEnviadoParaEquipe = viewModel::onMarcarComoEnviadoParaEquipe,
        onFecharChamadoResolvido = viewModel::onFecharChamadoResolvido,
        onMarcarNaoResolveu = viewModel::onMarcarNaoResolveu,
        onAbrirChamadoRelacionado = onAbrirChamadoRelacionado,
        onExportacaoMensagemLida = viewModel::onExportacaoMensagemLida
    )
}

@Composable
fun ChamadoDetailContent(
    uiState: ChamadoDetailUiState,
    importState: ChamadoImportState = ChamadoImportState(),
    exportState: ChamadoExportState = ChamadoExportState(),
    sincronizando: Boolean = false,
    pendenciasSync: Int = 0,
    onBackClick: () -> Unit,
    onImportarResposta: () -> Unit = {},
    onConfirmarImportacao: () -> Unit = {},
    onCancelarImportacao: () -> Unit = {},
    onImportacaoMensagemLida: () -> Unit = {},
    anexosResposta: List<Uri> = emptyList(),
    onAdicionarAnexosResposta: () -> Unit = {},
    onRemoverAnexoResposta: (Uri) -> Unit = {},
    onExportarResposta: (String) -> Unit = {},
    onGerarPacoteAtual: () -> Unit = {},
    onSincronizarAgora: () -> Unit = {},
    onCompartilharPacoteAtual: () -> Unit = {},
    onCompartilharUltimaResposta: () -> Unit = {},
    onMarcarComoEnviadoParaEquipe: () -> Unit = {},
    onFecharChamadoResolvido: () -> Unit = {},
    onMarcarNaoResolveu: () -> Unit = {},
    onAbrirChamadoRelacionado: (Long) -> Unit = {},
    onExportacaoMensagemLida: () -> Unit = {}
) {
    val topBarState = rememberEmpregoTopBarState()

    // Dialog de confirmação antes de importar
    importState.previa?.let { previa ->
        ImportacaoConfirmacaoDialog(
            previa = previa,
            avisoDivergenciaNome = importState.avisoDivergenciaNome,
            onConfirmar = onConfirmarImportacao,
            onCancelar = onCancelarImportacao
        )
    }

    // Dialog de exportação de resposta (AGUARDANDO_USUARIO)
    var mostrarDialogExportacao by rememberSaveable { mutableStateOf(false) }
    if (mostrarDialogExportacao) {
        ExportacaoRespostaDialog(
            anexos = anexosResposta,
            onAdicionarAnexos = onAdicionarAnexosResposta,
            onRemoverAnexo = onRemoverAnexoResposta,
            onConfirmar = { descricao ->
                mostrarDialogExportacao = false
                onExportarResposta(descricao)
            },
            onCancelar = { mostrarDialogExportacao = false }
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.chamado_detalhes),
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onBackClick
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (uiState) {
                ChamadoDetailUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                is ChamadoDetailUiState.Error -> {
                    Text(
                        text = uiState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                    )
                }

                is ChamadoDetailUiState.Success -> {
                    ChamadoDetailSuccessContent(
                        chamado = uiState.chamado,
                        historico = uiState.historico,
                        importState = importState,
                        exportState = exportState,
                        onImportarResposta = onImportarResposta,
                        onExportarResposta = { mostrarDialogExportacao = true },
                        onGerarPacoteAtual = onGerarPacoteAtual,
                        sincronizando = sincronizando,
                        pendenciasSync = pendenciasSync,
                        onSincronizarAgora = onSincronizarAgora,
                        onCompartilharPacoteAtual = onCompartilharPacoteAtual,
                        onCompartilharUltimaResposta = onCompartilharUltimaResposta,
                        onMarcarComoEnviadoParaEquipe = onMarcarComoEnviadoParaEquipe,
                        onFecharChamadoResolvido = onFecharChamadoResolvido,
                        onMarcarNaoResolveu = onMarcarNaoResolveu,
                        onAbrirChamadoRelacionado = onAbrirChamadoRelacionado,
                        onImportacaoMensagemLida = onImportacaoMensagemLida,
                        onExportacaoMensagemLida = onExportacaoMensagemLida
                    )
                }
            }
        }
    }
}

// ── Preview ───────────────────────────────────────────────────────────────────

//@Preview(showBackground = true)
@Composable
fun ChamadoDetailContentPreview() {
    val chamado = Chamado(
        id = 1,
        identificador = "CHM-20260523-A1B2C3D4",
        titulo = "Erro no backup",
        descricao = "O backup em nuvem não está funcionando desde a última atualização.",
        categoria = CategoriaChamado.SUPORTE_TECNICO,
        prioridade = PrioridadeChamado.ALTA,
        status = StatusChamado.AGUARDANDO_USUARIO,
        usuarioEmail = "user@test.com",
        usuarioNome = "User Test",
        resposta = "Estamos analisando os logs do sistema.\n\n📋 Comentários:\n• Por favor, envie o arquivo de log completo.",
        anexos = arrayListOf("log_backup.txt", "print_erro.png"),
        criadoEm = LocalDateTime.now(),
        atualizadoEm = LocalDateTime.now(),
        empregoId = null,
        tokenSync = "token_exemplo"
    )
    val historico = listOf(
        HistoricoChamado(
            id = 1,
            chamadoId = 1,
            statusAnterior = null,
            statusNovo = StatusChamado.ABERTO,
            mensagem = "Chamado aberto pelo usuário.",
            autor = "User Test",
            criadoEm = LocalDateTime.now().minusHours(2)
        ),
        HistoricoChamado(
            id = 2,
            chamadoId = 1,
            statusAnterior = StatusChamado.ABERTO,
            statusNovo = StatusChamado.AGUARDANDO_USUARIO,
            mensagem = "[Equipe MeuPonto] Precisamos de mais informações.",
            autor = "Equipe MeuPonto",
            criadoEm = LocalDateTime.now().minusHours(1)
        )
    )
    MeuPontoTheme {
        ChamadoDetailContent(
            uiState = ChamadoDetailUiState.Success(chamado, historico),
            onBackClick = {}
        )
    }
}
