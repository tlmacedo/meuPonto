package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.StatusChip
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.getStatusColor
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.util.compartilharPacoteChamado
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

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

    // Compartilhar ZIP de resposta do usuário quando gerado
    LaunchedEffect(exportState.pacote) {
        exportState.pacote?.let { pacote ->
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
                    "text/*",
                    "application/json",
                    "application/zip",
                    "application/octet-stream"
                )
            )
        },
        onRemoverAnexoResposta = { uri -> anexosResposta = anexosResposta - uri },
        onExportarResposta = { descricao ->
            viewModel.onExportarResposta(descricao, anexosResposta)
            anexosResposta = emptyList()
        },
        onGerarPacoteAtual = viewModel::onGerarPacoteAtual,
        onFecharChamadoResolvido = viewModel::onFecharChamadoResolvido,
        onAbrirChamadoRelacionado = onAbrirChamadoRelacionado,
        onExportacaoMensagemLida = viewModel::onExportacaoMensagemLida
    )
}

@Composable
fun ChamadoDetailContent(
    uiState: ChamadoDetailUiState,
    importState: ChamadoImportState = ChamadoImportState(),
    exportState: ChamadoExportState = ChamadoExportState(),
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
    onFecharChamadoResolvido: () -> Unit = {},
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
                        onFecharChamadoResolvido = onFecharChamadoResolvido,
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
    onFecharChamadoResolvido: () -> Unit = {},
    onAbrirChamadoRelacionado: (Long) -> Unit = {},
    onImportacaoMensagemLida: () -> Unit = {},
    onExportacaoMensagemLida: () -> Unit = {}
) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    val statusColor = getStatusColor(chamado.status)
    val context = LocalContext.current

    val statusFinal = chamado.status == StatusChamado.FECHADO ||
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
                    StatusChip(status = chamado.status, color = statusColor)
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
            }
        }

        // ── Ações de Sincronização ZIP ─────────────────────────────────────────
        if (!statusFinal) {
            item {
                SincronizacaoZipCard(
                    chamado = chamado,
                    importState = importState,
                    exportState = exportState,
                    onImportarResposta = onImportarResposta,
                    onExportarResposta = onExportarResposta,
                    onGerarPacoteAtual = onGerarPacoteAtual,
                    onImportacaoMensagemLida = onImportacaoMensagemLida,
                    onExportacaoMensagemLida = onExportacaoMensagemLida
                )
            }
        }

        if (chamado.status == StatusChamado.RESOLVIDO) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Chamado resolvido",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Se a solução da equipe técnica atendeu sua solicitação, feche o chamado para concluir o atendimento.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                        Button(
                            onClick = onFecharChamadoResolvido,
                            enabled = !importState.processando,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Fechar chamado")
                        }
                    }
                }
            }
        }

        if (chamado.status == StatusChamado.RESOLVIDO || chamado.status == StatusChamado.FECHADO) {
            item {
                OutlinedButton(
                    onClick = { onAbrirChamadoRelacionado(chamado.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.InsertDriveFile,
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Anexos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        chamado.anexos.forEach { path ->
                            val file = File(path)
                            AttachmentItem(
                                fileName = file.name.ifEmpty { path },
                                onClick = {
                                    if (file.exists()) {
                                        runCatching {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file
                                            )
                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(
                                                    uri,
                                                    context.contentResolver.getType(uri) ?: "*/*"
                                                )
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(intent, "Abrir com")
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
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

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

// ── Card de ações de sincronização ZIP ────────────────────────────────────────

@Composable
private fun SincronizacaoZipCard(
    chamado: Chamado,
    importState: ChamadoImportState,
    exportState: ChamadoExportState,
    onImportarResposta: () -> Unit,
    onExportarResposta: () -> Unit,
    onGerarPacoteAtual: () -> Unit,
    onImportacaoMensagemLida: () -> Unit,
    onExportacaoMensagemLida: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Sincronização via ZIP",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            Text(
                text = "Compartilhe o pacote ZIP com a equipe técnica ou importe o arquivo de retorno para atualizar o chamado.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
            )

            // Mensagem de sucesso de importação (persiste até o status mudar ou tela recompor)
            if (importState.sucesso) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Resposta importada com sucesso!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Mensagem de erro de importação
            importState.erro?.let { erro ->
                Text(
                    text = erro,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Mensagem de erro de exportação
            exportState.erro?.let { erro ->
                Text(
                    text = erro,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Botão principal: Importar Resposta
            OutlinedButton(
                onClick = onGerarPacoteAtual,
                enabled = !importState.processando && !exportState.processando,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (exportState.processando) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gerando ZIP...")
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartilhar Pacote do Chamado")
                }
            }

            OutlinedButton(
                onClick = onImportarResposta,
                enabled = !importState.processando && !exportState.processando,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (importState.processando) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Processando…")
                } else {
                    Icon(
                        imageVector = Icons.Outlined.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Importar Retorno da Equipe")
                }
            }

            // Botão secundário: Enviar Informações (só para AGUARDANDO_USUARIO)
            if (chamado.status == StatusChamado.AGUARDANDO_USUARIO) {
                if (!chamado.resposta.isNullOrBlank()) {
                    Text(
                        text = "A equipe solicitou novas informações. Responda com detalhes, evidências e novos logs automáticos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Button(
                    onClick = onExportarResposta,
                    enabled = !importState.processando && !exportState.processando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (exportState.processando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gerando ZIP…")
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enviar Informações à Equipe")
                    }
                }
            }
        }
    }
}

// ── Dialog de confirmação de importação ────────────────────────────────────────

@Composable
private fun ImportacaoConfirmacaoDialog(
    previa: RespostaChamado,
    avisoDivergenciaNome: String? = null,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    AlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Text("Confirmar importação")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

                // Aviso de divergência de nome (não bloqueante)
                avisoDivergenciaNome?.let { aviso ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = aviso,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                Text(
                    text = "A resposta da equipe de suporte atualiza este chamado:",
                    style = MaterialTheme.typography.bodyMedium
                )

                // Novo status
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Novo status: ",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = previa.novoStatus.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = getStatusColor(previa.novoStatus)
                    )
                }

                // Mensagem
                if (previa.mensagem.isNotBlank()) {
                    Text(
                        text = "Mensagem:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = previa.mensagem,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                // Comentários
                if (previa.comentarios.isNotEmpty()) {
                    Text(
                        text = "Comentários da equipe:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    previa.comentarios.forEach { comentario ->
                        Text(
                            text = "• $comentario",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                previa.solucaoDisponivelVersionName?.let { versionName ->
                    Text(
                        text = "Solução prevista a partir da versão $versionName.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Solicitações
                if (previa.solicitacoes.isNotEmpty()) {
                    Text(
                        text = "⚠️ A equipe solicita:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    previa.solicitacoes.forEach { solicitacao ->
                        Text(
                            text = "• $solicitacao",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Text(
                    text = "Por: ${previa.respondidoPor} em ${previa.processadoEm.format(dateFormatter)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirmar) {
                Text("Importar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) {
                Text("Cancelar")
            }
        }
    )
}

// ── Dialog de exportação de resposta ──────────────────────────────────────────

@Composable
private fun ExportacaoRespostaDialog(
    anexos: List<Uri>,
    onAdicionarAnexos: () -> Unit,
    onRemoverAnexo: (Uri) -> Unit,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit
) {
    var descricao by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Text("Enviar informações à equipe")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Descreva as informações adicionais solicitadas pela equipe de suporte. " +
                        "Um arquivo .zip será gerado para envio.",
                    style = MaterialTheme.typography.bodySmall
                )
                CleanOutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = "Informações adicionais",
                    placeholder = "Descreva as informações solicitadas…",
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = onAdicionarAnexos,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AttachFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Anexar evidências")
                }

                if (anexos.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        anexos.forEachIndexed { index, uri ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.InsertDriveFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = uri.lastPathSegment ?: "Evidência ${index + 1}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                IconButton(
                                    onClick = { onRemoverAnexo(uri) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remover anexo",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "O ZIP incluirá logs coletados automaticamente no momento do envio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirmar(descricao) }) {
                Text("Gerar ZIP")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) {
                Text("Cancelar")
            }
        }
    )
}

// ── Componentes auxiliares ────────────────────────────────────────────────────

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
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun AttachmentItem(fileName: String, onClick: () -> Unit = {}) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.InsertDriveFile,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = fileName,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            Text(
                text = "ABRIR",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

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
                fontSize = 10.sp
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
