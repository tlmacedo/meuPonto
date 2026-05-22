package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.SeveridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TipoChamado
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.StatusChip
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.getStatusColor
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun ChamadoDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToUpdate: (Long) -> Unit = {},
    viewModel: ChamadoDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    ChamadoDetailContent(uiState = uiState, onBackClick = onNavigateBack, onEditClick = onNavigateToUpdate)
}

@Composable
fun ChamadoDetailContent(
    uiState: ChamadoDetailUiState,
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit = {}
) {
    val topBarState = rememberEmpregoTopBarState()

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Detalhes",
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onBackClick
            )
        },
        floatingActionButton = {
            if (uiState is ChamadoDetailUiState.Success) {
                ExtendedFloatingActionButton(
                    onClick = { onEditClick(uiState.chamado.id) },
                    icon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    text = { Text("Triar / Atualizar") }
                )
            }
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
                        modifier = Modifier.align(Alignment.Center).padding(16.dp)
                    )
                }
                is ChamadoDetailUiState.Success -> {
                    ChamadoDetailSuccessContent(uiState.chamado, uiState.historico)
                }
            }
        }
    }
}

@Composable
fun ChamadoDetailSuccessContent(chamado: Chamado, historico: List<HistoricoChamado>) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    val statusColor = getStatusColor(chamado.status)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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

        // Classificação
        item {
            SectionCard(title = "Classificação") {
                Row(modifier = Modifier.fillMaxWidth()) {
                    DetailItem("Tipo", chamado.tipo?.label ?: "—", Modifier.weight(1f))
                    DetailItem("Severidade", chamado.severidade?.label ?: "—", Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    DetailItem("Prioridade", chamado.prioridade.label, Modifier.weight(1f))
                    DetailItem("Área", chamado.area ?: "—", Modifier.weight(1f))
                }
            }
        }

        // Responsáveis
        if (chamado.responsavelQA != null || chamado.responsavelDev != null) {
            item {
                SectionCard(title = "Responsáveis") {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DetailItem("QA", chamado.responsavelQA ?: "—", Modifier.weight(1f))
                        DetailItem("Dev", chamado.responsavelDev ?: "—", Modifier.weight(1f))
                    }
                }
            }
        }

        // Builds
        if (chamado.buildEncontrado != null || chamado.buildAlvo != null || chamado.versaoCorrigida != null) {
            item {
                SectionCard(title = "Builds") {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DetailItem("Encontrado em", chamado.buildEncontrado ?: "—", Modifier.weight(1f))
                        DetailItem("Alvo", chamado.buildAlvo ?: "—", Modifier.weight(1f))
                    }
                    if (chamado.versaoCorrigida != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        DetailItem("Corrigido em", chamado.versaoCorrigida)
                    }
                }
            }
        }

        // Descrição
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Descrição",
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

        // Resultado atual / esperado
        if (chamado.resultadoAtual != null || chamado.resultadoEsperado != null) {
            item {
                SectionCard(title = "Comportamento") {
                    if (chamado.resultadoAtual != null) {
                        DetailItem("Resultado atual", chamado.resultadoAtual)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (chamado.resultadoEsperado != null) {
                        DetailItem("Resultado esperado", chamado.resultadoEsperado)
                    }
                }
            }
        }

        // Análise técnica
        if (chamado.hipoteseInicial != null || chamado.causaRaiz != null || chamado.solucaoAplicada != null) {
            item {
                SectionCard(title = "Análise técnica") {
                    chamado.hipoteseInicial?.let {
                        DetailItem("Hipótese inicial", it)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    chamado.causaRaiz?.let {
                        DetailItem("Causa raiz", it)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    chamado.solucaoAplicada?.let { DetailItem("Solução aplicada", it) }
                }
            }
        }

        // Critérios de aceite
        if (chamado.criteriosAceite != null) {
            item {
                SectionCard(title = "Critérios de aceite") {
                    Text(
                        text = chamado.criteriosAceite,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        // Resposta técnica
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
                                text = "Resposta Técnica",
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

        // Anexos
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
                        chamado.anexos.forEach { anexo -> AttachmentItem(anexo) }
                    }
                }
            }
        }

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

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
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
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun AttachmentItem(fileName: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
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
fun TimelineItem(item: HistoricoChamado, isLast: Boolean, dateFormatter: DateTimeFormatter) {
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

@Preview(showBackground = true)
@Composable
fun ChamadoDetailContentPreview() {
    val chamado = Chamado(
        id = 1,
        identificador = "MP-CRASH-011",
        titulo = "App fecha ao clicar em Ajuda",
        descricao = "O app encerra inesperadamente ao tocar no item Ajuda.",
        tipo = TipoChamado.CRASH,
        severidade = SeveridadeChamado.S0_BLOQUEANTE,
        prioridade = PrioridadeChamado.P0_AGORA,
        status = StatusChamado.EM_TRIAGEM_QA,
        area = "Configurações / Ajuda",
        responsavelQA = "Thiago",
        resposta = "Estamos investigando.",
        criadoEm = LocalDateTime.now(),
        atualizadoEm = LocalDateTime.now(),
        empregoId = null
    )
    val historico = listOf(
        HistoricoChamado(
            id = 1, chamadoId = 1,
            statusAnterior = null, statusNovo = StatusChamado.ABERTO,
            mensagem = "Chamado aberto.", autor = "QA",
            criadoEm = LocalDateTime.now().minusHours(2)
        )
    )
    MeuPontoTheme {
        ChamadoDetailContent(
            uiState = ChamadoDetailUiState.Success(chamado, historico),
            onBackClick = {}
        )
    }
}
