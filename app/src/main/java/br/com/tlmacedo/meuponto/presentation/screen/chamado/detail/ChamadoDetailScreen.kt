package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.model.FotoFormato
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.screen.chamado.formatarDuracaoMetricaChamado
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.StatusChip
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.SyncStatusLabel
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.getStatusColor
import br.com.tlmacedo.meuponto.presentation.screen.chamado.metricasPrincipais
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.util.abrirPlayStore
import br.com.tlmacedo.meuponto.presentation.util.compartilharPacoteChamado
import br.com.tlmacedo.meuponto.util.UserDateTimeFormatter
import kotlinx.coroutines.delay
import java.io.File
import java.net.URLConnection
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TIPOS_ZIP_RETORNO_CHAMADO = arrayOf(
    "application/zip",
    "application/octet-stream",
    "application/x-zip-compressed"
)

private enum class AcaoSincronizacao(val rotulo: String) {
    GERAR_ZIP("Gerar ZIP"),
    COMPARTILHAR_ZIP("Compartilhar ZIP"),
    COMPARTILHAR_REVISAO("Compartilhar revisão"),
    REGERAR_ZIP("Regerar ZIP"),
    IMPORTAR_RETORNO("Importar retorno"),
    RESPONDER("Responder"),
    ENVIAR_REABERTURA("Enviar reabertura"),
    INFORMAR_NAO_RESOLVEU("Não resolveu"),
    MARCAR_ENVIADO("Marcar enviado"),
    ABRIR_PLAY_STORE("Abrir Play Store");

    fun icone() = when (this) {
        GERAR_ZIP -> Icons.Outlined.Share
        COMPARTILHAR_ZIP, COMPARTILHAR_REVISAO -> Icons.AutoMirrored.Outlined.Send
        REGERAR_ZIP -> Icons.Outlined.Share
        IMPORTAR_RETORNO -> Icons.Outlined.FileDownload
        RESPONDER, ENVIAR_REABERTURA, INFORMAR_NAO_RESOLVEU -> Icons.AutoMirrored.Outlined.Send
        MARCAR_ENVIADO -> Icons.Outlined.CheckCircle
        ABRIR_PLAY_STORE -> Icons.Outlined.CloudUpload
    }

    fun ehAcaoDeFluxo(): Boolean = when (this) {
        IMPORTAR_RETORNO,
        RESPONDER,
        ENVIAR_REABERTURA,
        INFORMAR_NAO_RESOLVEU,
        ABRIR_PLAY_STORE -> true

        GERAR_ZIP,
        COMPARTILHAR_ZIP,
        COMPARTILHAR_REVISAO,
        REGERAR_ZIP,
        MARCAR_ENVIADO -> false
    }
}

private data class ContextoSincronizacaoUi(
    val situacaoAtual: String,
    val proximoPasso: String,
    val acaoPrimaria: AcaoSincronizacao,
    val acaoSecundaria: AcaoSincronizacao? = null
)

private fun sincronizacaoContexto(status: StatusChamado): ContextoSincronizacaoUi = when (status) {
    StatusChamado.ABERTO -> ContextoSincronizacaoUi(
        situacaoAtual = "O chamado ainda não tem um pacote offline pronto para envio.",
        proximoPasso = "Gere o ZIP inicial para preparar o compartilhamento com a equipe técnica.",
        acaoPrimaria = AcaoSincronizacao.GERAR_ZIP
    )

    StatusChamado.PACOTE_EXPORTADO -> ContextoSincronizacaoUi(
        situacaoAtual = "O pacote inicial já foi gerado e está pronto para compartilhamento.",
        proximoPasso = "Compartilhe o ZIP com a equipe e depois confirme que o envio foi feito.",
        acaoPrimaria = AcaoSincronizacao.COMPARTILHAR_ZIP,
        acaoSecundaria = AcaoSincronizacao.MARCAR_ENVIADO
    )

    StatusChamado.ENVIADO_PARA_EQUIPE -> ContextoSincronizacaoUi(
        situacaoAtual = "O chamado já foi marcado como enviado para a equipe.",
        proximoPasso = "Aguarde o retorno e importe o pacote recebido quando ele chegar.",
        acaoPrimaria = AcaoSincronizacao.IMPORTAR_RETORNO,
        acaoSecundaria = AcaoSincronizacao.REGERAR_ZIP
    )

    StatusChamado.AGUARDANDO_USUARIO -> ContextoSincronizacaoUi(
        situacaoAtual = "A equipe solicitou mais informações para continuar a análise.",
        proximoPasso = "Monte uma resposta com texto, anexos e evidências atualizadas.",
        acaoPrimaria = AcaoSincronizacao.RESPONDER,
        acaoSecundaria = AcaoSincronizacao.IMPORTAR_RETORNO
    )

    StatusChamado.RESPONDIDO_PELO_USUARIO -> ContextoSincronizacaoUi(
        situacaoAtual = "A revisão do usuário já foi gerada e o chamado está aguardando nova análise.",
        proximoPasso = "Importe o próximo retorno da equipe ou compartilhe novamente a revisão já gerada.",
        acaoPrimaria = AcaoSincronizacao.IMPORTAR_RETORNO,
        acaoSecundaria = AcaoSincronizacao.COMPARTILHAR_REVISAO
    )

    StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO -> ContextoSincronizacaoUi(
        situacaoAtual = "A solução deste chamado está prevista para uma versão futura.",
        proximoPasso = "Atualize o aplicativo pela Play Store quando a nova versão estiver disponível.",
        acaoPrimaria = AcaoSincronizacao.ABRIR_PLAY_STORE,
        acaoSecundaria = AcaoSincronizacao.IMPORTAR_RETORNO
    )

    StatusChamado.AGUARDANDO_VALIDACAO_USUARIO -> ContextoSincronizacaoUi(
        situacaoAtual = "A versão instalada já contém a correção indicada pela equipe.",
        proximoPasso = "Teste o fluxo corrigido. Se o problema continuar, use a ação “Não resolveu”.",
        acaoPrimaria = AcaoSincronizacao.INFORMAR_NAO_RESOLVEU,
        acaoSecundaria = AcaoSincronizacao.IMPORTAR_RETORNO
    )

    else -> ContextoSincronizacaoUi(
        situacaoAtual = "O chamado está em um estado intermediário de sincronização.",
        proximoPasso = "Importe atualizações da equipe ou gere um novo ZIP quando precisar compartilhar novamente.",
        acaoPrimaria = AcaoSincronizacao.IMPORTAR_RETORNO,
        acaoSecundaria = AcaoSincronizacao.REGERAR_ZIP
    )
}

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
                title = "Detalhes",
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

@Composable
fun ChamadoDetailSuccessContent(
    chamado: Chamado,
    historico: List<HistoricoChamado>,
    importState: ChamadoImportState = ChamadoImportState(),
    exportState: ChamadoExportState = ChamadoExportState(),
    onImportarResposta: () -> Unit = {},
    onExportarResposta: () -> Unit = {},
    onGerarPacoteAtual: () -> Unit = {},
    sincronizando: Boolean = false,
    pendenciasSync: Int = 0,
    onSincronizarAgora: () -> Unit = {},
    onCompartilharPacoteAtual: () -> Unit = {},
    onCompartilharUltimaResposta: () -> Unit = {},
    onMarcarComoEnviadoParaEquipe: () -> Unit = {},
    onFecharChamadoResolvido: () -> Unit = {},
    onMarcarNaoResolveu: () -> Unit = {},
    onAbrirChamadoRelacionado: (Long) -> Unit = {},
    onImportacaoMensagemLida: () -> Unit = {},
    onExportacaoMensagemLida: () -> Unit = {}
) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
    val statusColor = getStatusColor(chamado.status)
    val context = LocalContext.current

    val versaoAtualInstalada = BuildConfig.VERSION_CODE
    val versaoMinimaSolucao = chamado.solucaoDisponivelVersionCode
    val fechamentoBloqueadoPorVersao =
        chamado.status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO &&
                versaoMinimaSolucao != null &&
                versaoAtualInstalada < versaoMinimaSolucao

    val descricaoVersaoMinimaSolucao = if (versaoMinimaSolucao != null) {
        if (!chamado.solucaoDisponivelVersionName.isNullOrBlank()) {
            "${chamado.solucaoDisponivelVersionName} (code $versaoMinimaSolucao)"
        } else {
            "code $versaoMinimaSolucao"
        }
    } else {
        null
    }

    val statusFinal = chamado.status == StatusChamado.RESOLVIDO ||
            chamado.status == StatusChamado.CANCELADO

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ── Cabeçalho ─────────────────────────────────────────────────────────
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = chamado.identificador,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChamadoMetricasIndicator(chamado = chamado)
                        StatusChip(status = chamado.status, color = statusColor)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = chamado.titulo,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Aberto em ${chamado.criadoEm.format(dateFormatter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(4.dp))

                SyncStatusLabel(
                    syncStatus = chamado.syncStatus,
                    verificadoCompletoEm = chamado.verificadoCompletoEm,
                    estadoVerificacaoIntegridade = chamado.estadoVerificacaoIntegridade,
                    detalheVerificacaoIntegridade = chamado.detalheVerificacaoIntegridade,
                )
            }
        }

        // ── Sincronização ──────────────────────────────────────────────────────
        // Chamado no fluxo online (outbox/backend): envio é automático e o ZIP
        // vira opção avançada. LOCAL_ONLY mantém o fluxo ZIP como principal.
        val fluxoOnline = chamado.syncStatus != "LOCAL_ONLY"

        if (!statusFinal && fluxoOnline) {
            item {
                EnvioAutomaticoCard(
                    chamado = chamado,
                    sincronizando = sincronizando,
                    pendenciasSync = pendenciasSync,
                    onSincronizarAgora = onSincronizarAgora
                )
            }
        }

        if (!statusFinal) {
            item {
                if (fluxoOnline) {
                    OpcoesAvancadasZip {
                        SincronizacaoZipCard(
                            chamado = chamado,
                            importState = importState,
                            exportState = exportState,
                            onImportarResposta = onImportarResposta,
                            onExportarResposta = onExportarResposta,
                            onGerarPacoteAtual = onGerarPacoteAtual,
                            onCompartilharPacoteAtual = onCompartilharPacoteAtual,
                            onCompartilharUltimaResposta = onCompartilharUltimaResposta,
                            onMarcarComoEnviadoParaEquipe = onMarcarComoEnviadoParaEquipe,
                            onImportacaoMensagemLida = onImportacaoMensagemLida,
                            onExportacaoMensagemLida = onExportacaoMensagemLida
                        )
                    }
                } else {
                    SincronizacaoZipCard(
                        chamado = chamado,
                        importState = importState,
                        exportState = exportState,
                        onImportarResposta = onImportarResposta,
                        onExportarResposta = onExportarResposta,
                        onGerarPacoteAtual = onGerarPacoteAtual,
                        onCompartilharPacoteAtual = onCompartilharPacoteAtual,
                        onCompartilharUltimaResposta = onCompartilharUltimaResposta,
                        onMarcarComoEnviadoParaEquipe = onMarcarComoEnviadoParaEquipe,
                        onImportacaoMensagemLida = onImportacaoMensagemLida,
                        onExportacaoMensagemLida = onExportacaoMensagemLida
                    )
                }
            }
        }

        if (chamado.status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (fechamentoBloqueadoPorVersao) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (fechamentoBloqueadoPorVersao) {
                                    Icons.Outlined.Warning
                                } else {
                                    Icons.Outlined.CheckCircle
                                },
                                contentDescription = null,
                                tint = if (fechamentoBloqueadoPorVersao) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )

                            Text(
                                text = if (fechamentoBloqueadoPorVersao) {
                                    "Atualização necessária para validar a correção"
                                } else {
                                    "Solução instalada"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (fechamentoBloqueadoPorVersao) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }

                        Text(
                            text = if (fechamentoBloqueadoPorVersao) {
                                "A solução deste chamado está prevista para a versão ${descricaoVersaoMinimaSolucao ?: "informada pela equipe"}. Sua versão atual ainda não contém essa correção. Atualize o aplicativo antes de testar."
                            } else {
                                "A versão atual do app já contém a correção informada pela equipe. Teste novamente. Se estiver tudo certo, feche como resolvido. Se não resolveu, use a ação “Não resolveu” para gerar uma nova revisão com logs, relato e evidências."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (fechamentoBloqueadoPorVersao) {
                                MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f)
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            }
                        )

                        if (fechamentoBloqueadoPorVersao) {
                            Text(
                                text = "Versão atual instalada: code $versaoAtualInstalada",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onFecharChamadoResolvido,
                                enabled = !importState.processando && !fechamentoBloqueadoPorVersao,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (fechamentoBloqueadoPorVersao) {
                                        "Aguarde"
                                    } else {
                                        "Resolvido"
                                    }
                                )
                            }

                            OutlinedButton(
                                onClick = onMarcarNaoResolveu,
                                enabled = !importState.processando,
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Não resolveu")
                            }
                        }
                    }
                }
            }
        }

        if (chamado.status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO || chamado.status == StatusChamado.RESOLVIDO) {
            item {
                OutlinedButton(
                    onClick = { onAbrirChamadoRelacionado(chamado.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.InsertDriveFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Abrir novo chamado relacionado")
                }
            }
        }

        // ── Informações Adicionais ─────────────────────────────────────────────
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DetailItem(
                            label = "Categoria",
                            value = chamado.categoria.label,
                            modifier = Modifier.weight(1f)
                        )
                        DetailItem(
                            label = "Prioridade",
                            value = chamado.prioridade.label,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // ── Descrição ──────────────────────────────────────────────────────────
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Descrição da solicitação",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = chamado.descricao,
                    style = MaterialTheme.typography.bodyLarge,
                    lineHeight = 22.sp
                )
            }
        }

        // ── Passos para reproduzir ─────────────────────────────────────────────
        if (!chamado.passosParaReproduzir.isNullOrBlank()) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Passos para reproduzir",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = chamado.passosParaReproduzir,
                        style = MaterialTheme.typography.bodyLarge,
                        lineHeight = 22.sp
                    )
                }
            }
        }

        // ── Resposta Técnica ───────────────────────────────────────────────────
        if (chamado.resposta != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Resposta da Equipe",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = chamado.resposta,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        // ── Anexos ────────────────────────────────────────────────────────────
        if (!chamado.anexos.isNullOrEmpty()) {
            item {
                ChamadoAttachmentsSection(
                    anexos = chamado.anexos,
                    onAbrirAnexo = { file ->
                        if (file.exists()) {
                            runCatching {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                val mimeType =
                                    if (FotoFormato.fromExtensao(file.extension) != null) {
                                        "image/*"
                                    } else {
                                        context.contentResolver.getType(uri) ?: "*/*"
                                    }

                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, mimeType)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(
                                        intent,
                                        if (mimeType.startsWith("image/")) "Ver imagem" else "Abrir com"
                                    )
                                )
                            }
                        }
                    }
                )
            }
        }

        // ── Histórico (Timeline) ───────────────────────────────────────────────
        item {
            Text(
                text = "Histórico de atualizações",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        itemsIndexed(historico) { index, item ->
            TimelineItem(
                item = item,
                isLast = index == historico.size - 1,
                dateFormatter = dateFormatter
            )
        }

        item {
            val bottomPadding =
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val keyboardPadding = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
            Spacer(
                modifier = Modifier.height(
                    maxOf(
                        32.dp,
                        bottomPadding + keyboardPadding + 16.dp
                    )
                )
            )
        }
    }
}

/**
 * Métrica de andamento mais relevante para o usuário no momento (tempo aberto,
 * tempo até resolver, tempo até a versão de correção ou tempo até fechar),
 * com um ícone de info que abre o detalhamento completo (CHM-20260721-15B78882).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChamadoMetricasIndicator(chamado: Chamado, modifier: Modifier = Modifier) {
    val metricas = chamado.metricas ?: return

    var agora by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(chamado.id) {
        while (true) {
            delay(60_000L)
            agora = System.currentTimeMillis()
        }
    }

    val criadoEmMillis = chamado.criadoEm.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val tempoAbertoMillis = if (metricas.tempoResolucaoSegundos == null) {
        (agora - criadoEmMillis).coerceAtLeast(0)
    } else {
        metricas.tempoAbertoSegundos * 1000
    }

    val metricasPrincipais = metricasPrincipais(chamado.status, metricas, tempoAbertoMillis)

    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip {
                Column(modifier = Modifier.padding(4.dp)) {
                    Text("Tempo aberto: ${formatarDuracaoMetricaChamado(tempoAbertoMillis)}")
                    Text(
                        "Tempo até resolvido: " + (metricas.tempoResolucaoSegundos?.let {
                            formatarDuracaoMetricaChamado(it * 1000)
                        } ?: "ainda não resolvido")
                    )
                    Text(
                        "Tempo até a versão de correção: " + (metricas.tempoParaVersaoSegundos?.let {
                            formatarDuracaoMetricaChamado(it * 1000)
                        } ?: "não se aplica")
                    )
                    Text(
                        "Tempo até o usuário fechar: " + (metricas.tempoParaFecharSegundos?.let {
                            formatarDuracaoMetricaChamado(it * 1000)
                        } ?: "ainda não fechado")
                    )
                }
            }
        },
        state = rememberTooltipState(),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Métricas de andamento do chamado",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            metricasPrincipais.forEach { (rotulo, valorMillis) ->
                Text(
                    text = "$rotulo ${formatarDuracaoMetricaChamado(valorMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Card principal quando o chamado está no fluxo online: o envio ao suporte é
 * automático (outbox + WorkManager). O usuário só acompanha o estado e pode
 * forçar um ciclo de sync manualmente.
 */
@Composable
fun EnvioAutomaticoCard(
    chamado: Chamado,
    sincronizando: Boolean = false,
    pendenciasSync: Int = 0,
    onSincronizarAgora: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Envio automático",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            SyncStatusLabel(
                syncStatus = chamado.syncStatus,
                verificadoCompletoEm = chamado.verificadoCompletoEm,
                estadoVerificacaoIntegridade = chamado.estadoVerificacaoIntegridade,
                detalheVerificacaoIntegridade = chamado.detalheVerificacaoIntegridade,
            )

            Text(
                text = when (chamado.syncStatus) {
                    "PENDING" -> "Seu chamado foi salvo neste aparelho e será enviado à equipe assim que houver conexão com o servidor. Você não precisa fazer nada."
                    "ERROR" -> "O último envio falhou, mas o aplicativo continuará tentando automaticamente. Você também pode tentar agora."
                    "CONFLICT" -> "O aplicativo está reconfirmando automaticamente o vínculo deste chamado com o backend."
                    else -> "Este chamado é acompanhado automaticamente: mudanças de status e respostas da equipe aparecem aqui sem necessidade de trocar arquivos."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (
                chamado.syncStatus == "SYNCED" &&
                chamado.estadoVerificacaoIntegridade == "DIVERGENTE"
            ) {
                Text(
                    text = "O suporte já recebeu o chamado. O aplicativo está reconferindo diagnóstico e anexos automaticamente.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            if (pendenciasSync > 0) {
                Text(
                    text = if (pendenciasSync == 1) {
                        "1 operação aguardando envio"
                    } else {
                        "$pendenciasSync operações aguardando envio"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            chamado.codigoPublico?.takeIf { it != chamado.identificador }?.let { codigo ->
                Text(
                    text = "Código no suporte: $codigo",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            chamado.recebidoEmRemoto?.let { recebidoEm ->
                Text(
                    text = "Recebido pelo suporte em ${formatarDataRemota(recebidoEm)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            chamado.atualizadoEmRemoto?.let { atualizadoEm ->
                Text(
                    text = "Última atualização no suporte em ${formatarDataRemota(atualizadoEm)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onSincronizarAgora,
                enabled = !sincronizando,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (sincronizando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (sincronizando) "Sincronizando..." else "Sincronizar agora")
            }
        }
    }
}

/** Formata datas do backend (Instant ISO com zona ou LocalDateTime cru) no fuso do aparelho. */
private fun formatarDataRemota(valor: String): String =
    UserDateTimeFormatter.formatRemote(valor)

/** Expansor discreto que esconde o fluxo manual de ZIP quando o envio é automático. */
@Composable
fun OpcoesAvancadasZip(content: @Composable () -> Unit) {
    var expandido by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        TextButton(
            onClick = { expandido = !expandido },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (expandido) "Ocultar opções avançadas (pacote ZIP)" else "Opções avançadas (pacote ZIP)",
                style = MaterialTheme.typography.labelMedium
            )
        }

        if (expandido) {
            content()
        }
    }
}

@Composable
fun SincronizacaoZipCard(
    chamado: Chamado,
    importState: ChamadoImportState,
    exportState: ChamadoExportState,
    onImportarResposta: () -> Unit,
    onExportarResposta: () -> Unit,
    onGerarPacoteAtual: () -> Unit,
    onCompartilharPacoteAtual: () -> Unit,
    onCompartilharUltimaResposta: () -> Unit,
    onMarcarComoEnviadoParaEquipe: () -> Unit,
    onImportacaoMensagemLida: () -> Unit,
    onExportacaoMensagemLida: () -> Unit
) {
    val context = LocalContext.current
    val contexto = remember(chamado.status) { sincronizacaoContexto(chamado.status) }

    // Toasts de feedback
    LaunchedEffect(importState.sucesso, importState.erro) {
        if (importState.sucesso) {
            android.widget.Toast.makeText(
                context,
                "Resposta importada com sucesso!",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            onImportacaoMensagemLida()
        } else if (importState.erro != null) {
            android.widget.Toast.makeText(
                context,
                importState.erro,
                android.widget.Toast.LENGTH_LONG
            ).show()
            onImportacaoMensagemLida()
        }
    }

    LaunchedEffect(exportState.erro, exportState.mensagem) {
        if (exportState.erro != null) {
            android.widget.Toast.makeText(
                context,
                exportState.erro,
                android.widget.Toast.LENGTH_LONG
            ).show()
            onExportacaoMensagemLida()
        } else if (exportState.mensagem != null) {
            android.widget.Toast.makeText(
                context,
                exportState.mensagem,
                android.widget.Toast.LENGTH_SHORT
            ).show()
            onExportacaoMensagemLida()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CloudUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Pacote do chamado",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Text(
                text = contexto.situacaoAtual,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Próximo passo",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = contexto.proximoPasso,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val isProcessing = importState.processando || exportState.processando
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        when (contexto.acaoPrimaria) {
                            AcaoSincronizacao.GERAR_ZIP -> onGerarPacoteAtual()
                            AcaoSincronizacao.COMPARTILHAR_ZIP -> onCompartilharPacoteAtual()
                            AcaoSincronizacao.COMPARTILHAR_REVISAO -> onCompartilharUltimaResposta()
                            AcaoSincronizacao.REGERAR_ZIP -> onGerarPacoteAtual()
                            AcaoSincronizacao.IMPORTAR_RETORNO -> onImportarResposta()
                            AcaoSincronizacao.RESPONDER,
                            AcaoSincronizacao.ENVIAR_REABERTURA,
                            AcaoSincronizacao.INFORMAR_NAO_RESOLVEU -> onExportarResposta()

                            AcaoSincronizacao.MARCAR_ENVIADO -> onMarcarComoEnviadoParaEquipe()
                            AcaoSincronizacao.ABRIR_PLAY_STORE -> {
                                abrirPlayStore(context)
                            }
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = if (contexto.acaoPrimaria.ehAcaoDeFluxo()) {
                        ButtonDefaults.buttonColors()
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(contexto.acaoPrimaria.icone(), null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            contexto.acaoPrimaria.rotulo,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                contexto.acaoSecundaria?.let { acaoSecundaria ->
                    OutlinedButton(
                        onClick = {
                            when (acaoSecundaria) {
                                AcaoSincronizacao.GERAR_ZIP -> onGerarPacoteAtual()
                                AcaoSincronizacao.COMPARTILHAR_ZIP -> onCompartilharPacoteAtual()
                                AcaoSincronizacao.COMPARTILHAR_REVISAO -> onCompartilharUltimaResposta()
                                AcaoSincronizacao.REGERAR_ZIP -> onGerarPacoteAtual()
                                AcaoSincronizacao.IMPORTAR_RETORNO -> onImportarResposta()
                                AcaoSincronizacao.RESPONDER,
                                AcaoSincronizacao.ENVIAR_REABERTURA,
                                AcaoSincronizacao.INFORMAR_NAO_RESOLVEU -> onExportarResposta()

                                AcaoSincronizacao.MARCAR_ENVIADO -> onMarcarComoEnviadoParaEquipe()
                                AcaoSincronizacao.ABRIR_PLAY_STORE -> {
                                    abrirPlayStore(context)
                                }
                            }
                        },
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(acaoSecundaria.icone(), null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(acaoSecundaria.rotulo, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun ImportacaoConfirmacaoDialog(
    previa: RespostaChamado,
    avisoDivergenciaNome: String?,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    var documentoExpandido by rememberSaveable(previa.identificador, previa.sequencia) {
        mutableStateOf(false)
    }

    ThemedAlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Text(
                text = "Confirmar importação do pacote atualizado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                previa.tituloMensagemUsuario?.takeIf { it.isNotBlank() }?.let { titulo ->
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Você vai aplicar um pacote atualizado enviado por ${previa.respondidoPor}.",
                    style = MaterialTheme.typography.bodyMedium
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Novo Status: ${previa.novoStatus.label}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = getStatusColor(previa.novoStatus)
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Revisão do pacote: ${previa.sequencia}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                previa.supportRevision?.let {
                                    Text(
                                        text = "Revisão da equipe: $it",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = previa.mensagem,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        previa.proximaAcao?.takeIf { it.isNotBlank() }?.let {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 8.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Próxima ação",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                        previa.solucaoDisponivelVersionName?.let { versao ->
                            Text(
                                text = "Versão da correção: ${previa.solucaoDisponivelVersionCode?.let { "$versao (code $it)" } ?: versao}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                if (!previa.resumoAnalise.isNullOrBlank() ||
                    !previa.causaRaiz.isNullOrBlank() ||
                    previa.comentarios.isNotEmpty()
                ) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Observações técnicas",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            previa.resumoAnalise?.takeIf { it.isNotBlank() }?.let {
                                Text(text = it, style = MaterialTheme.typography.bodySmall)
                            }
                            previa.causaRaiz?.takeIf { it.isNotBlank() }?.let {
                                Text(
                                    text = "Causa raiz: $it",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            previa.comentarios.forEach { comentario ->
                                Text(
                                    text = "• $comentario",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                if (!previa.documentoHumano.isNullOrBlank()) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Documento da equipe",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = previa.documentoHumano,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = if (documentoExpandido) Int.MAX_VALUE else 8
                            )
                            TextButton(onClick = { documentoExpandido = !documentoExpandido }) {
                                Text(if (documentoExpandido) "Recolher documento" else "Ver documento completo")
                            }
                        }
                    }
                }

                if (avisoDivergenciaNome != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                        contentColor = MaterialTheme.colorScheme.error,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Warning, null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = avisoDivergenciaNome,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Text(
                    text = "Deseja aplicar esta atualização do chamado agora?",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirmar) { Text("Aplicar resposta") }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}

@Composable
fun ExportacaoRespostaDialog(
    anexos: List<Uri>,
    onAdicionarAnexos: () -> Unit,
    onRemoverAnexo: (Uri) -> Unit,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit
) {
    var descricao by rememberSaveable { mutableStateOf("") }

    ThemedAlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Text(
                text = "Enviar resposta do chamado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "Descreva a resposta e anexe arquivos se necessário.",
                    style = MaterialTheme.typography.bodySmall
                )

                CleanOutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = "Sua resposta",
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Anexos (${anexos.size}/10)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = onAdicionarAnexos) {
                            Icon(
                                Icons.Outlined.AttachFile,
                                null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (anexos.isEmpty()) {
                        Text(
                            text = "Nenhum anexo selecionado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            anexos.forEach { uri ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 4.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Outlined.InsertDriveFile,
                                            null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = uri.lastPathSegment ?: "arquivo",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1
                                        )
                                        IconButton(
                                            onClick = { onRemoverAnexo(uri) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Close,
                                                null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(descricao) },
                enabled = descricao.isNotBlank()
            ) {
                Text("Gerar ZIP")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}

@Composable
fun DetailItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}


@Composable
fun AttachmentItem(fileName: String, onClick: () -> Unit = {}) {
    val file = File(fileName)
    ChamadoAttachmentCard(
        info = buildChamadoAttachmentInfo(fileName),
        onClick = {
            if (file.exists()) {
                onClick()
            }
        }
    )
}

@Composable
private fun ChamadoAttachmentsSection(
    anexos: List<String>,
    onAbrirAnexo: (File) -> Unit
) {
    val infos = anexos.map { buildChamadoAttachmentInfo(it) }
    val tamanhoTotal = infos.sumOf { it.tamanhoBytes.coerceAtLeast(0L) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Anexos",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "${infos.size} ${pluralAnexo(infos.size)} • ${
                formatarTamanhoArquivoChamado(
                    tamanhoTotal
                )
            } no total",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            infos.forEach { info ->
                ChamadoAttachmentCard(
                    info = info,
                    onClick = {
                        if (info.exists) {
                            onAbrirAnexo(info.file)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ChamadoAttachmentCard(
    info: ChamadoAttachmentInfo,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = info.exists, onClick = onClick, role = Role.Button),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.74f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (info.isImage && info.exists) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                ) {
                    LocalImage(
                        imagePath = info.path,
                        contentDescription = "Preview do anexo ${info.nome}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                ) {
                    Box(
                        modifier = Modifier.padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (info.isImage) Icons.Outlined.AttachFile else Icons.Outlined.InsertDriveFile,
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
                        text = info.nome,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = info.resumo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = info.statusLocal,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (info.exists) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "ABRIR",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (info.exists) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

private data class ChamadoAttachmentInfo(
    val path: String,
    val file: File,
    val nome: String,
    val extensao: String,
    val isImage: Boolean,
    val isVideo: Boolean,
    val exists: Boolean,
    val tamanhoBytes: Long,
    val duracaoVideo: String?,
    val criadoOuModificadoEm: String?,
    val resumo: String,
    val statusLocal: String
)

private fun buildChamadoAttachmentInfo(path: String): ChamadoAttachmentInfo {
    val file = File(path)
    val exists = file.exists()
    val nome = file.name.ifBlank { path.substringAfterLast('/').ifBlank { "arquivo" } }
    val extensao = file.extension.ifBlank { "arquivo" }.uppercase()
    val mimeType = URLConnection.guessContentTypeFromName(file.name)
    val isImage = FotoFormato.fromExtensao(file.extension) != null
    val isVideo = mimeType?.startsWith("video/") == true ||
            file.extension.lowercase() in setOf("mp4", "mov", "mkv", "webm", "3gp")
    val tamanho = if (exists) file.length() else 0L
    val duracaoVideo = if (exists && isVideo) obterDuracaoVideoChamado(file) else null

    val data = if (exists && file.lastModified() > 0L) {
        Instant.ofEpochMilli(file.lastModified())
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
    } else {
        null
    }

    val tipo = when {
        isImage -> "Imagem $extensao"
        isVideo -> "Vídeo $extensao"
        else -> "Arquivo $extensao"
    }
    val tamanhoTexto = formatarTamanhoArquivoChamado(tamanho)
    val duracaoTexto = duracaoVideo?.let { " • $it" }.orEmpty()
    val dataTexto = data?.let { "Criado/alterado em $it" } ?: "Data indisponível"

    return ChamadoAttachmentInfo(
        path = path,
        file = file,
        nome = nome,
        extensao = extensao,
        isImage = isImage,
        isVideo = isVideo,
        exists = exists,
        tamanhoBytes = tamanho,
        duracaoVideo = duracaoVideo,
        criadoOuModificadoEm = data,
        resumo = "$tipo • $tamanhoTexto$duracaoTexto • $dataTexto",
        statusLocal = if (exists) "Disponível neste aparelho" else "Arquivo não encontrado neste aparelho"
    )
}

private fun obterDuracaoVideoChamado(file: File): String? =
    runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val duracaoMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: return@runCatching null

            formatarDuracaoVideoChamado(duracaoMs)
        } finally {
            retriever.release()
        }
    }.getOrNull()

private fun formatarDuracaoVideoChamado(duracaoMs: Long): String {
    val totalSegundos = (duracaoMs / 1000L).coerceAtLeast(0L)
    val horas = totalSegundos / 3600L
    val minutos = (totalSegundos % 3600L) / 60L
    val segundos = totalSegundos % 60L

    return if (horas > 0L) {
        "%d:%02d:%02d".format(horas, minutos, segundos)
    } else {
        "%02d:%02d".format(minutos, segundos)
    }
}

private fun formatarTamanhoArquivoChamado(bytes: Long): String {
    if (bytes <= 0L) return "0 B"

    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0

    return when {
        bytes < 1024L -> "$bytes B"
        kb < 1024.0 -> "${formatarUmaCasaChamado(kb)} KB"
        mb < 1024.0 -> "${formatarUmaCasaChamado(mb)} MB"
        else -> "${formatarUmaCasaChamado(gb)} GB"
    }
}

private fun formatarUmaCasaChamado(valor: Double): String =
    java.lang.String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f", valor)

private fun pluralAnexo(quantidade: Int): String =
    if (quantidade == 1) "anexo" else "anexos"



@Composable
fun TimelineItem(
    item: HistoricoChamado,
    isLast: Boolean,
    dateFormatter: DateTimeFormatter
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(getStatusColor(item.statusNovo))
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.statusNovo.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = getStatusColor(item.statusNovo)
                )
                Text(
                    text = item.criadoEm.format(dateFormatter),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            if (item.mensagem.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.mensagem,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Atualizado por: ${item.autor}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            )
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
