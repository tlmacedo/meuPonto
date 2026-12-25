package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.model.FotoFormato
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.getStatusColor
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter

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
        itemCabecalhoChamado(chamado, statusColor, dateFormatter)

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

        itemValidacaoChamado(
            chamado = chamado,
            importState = importState,
            fechamentoBloqueadoPorVersao = fechamentoBloqueadoPorVersao,
            descricaoVersaoMinimaSolucao = descricaoVersaoMinimaSolucao,
            versaoAtualInstalada = versaoAtualInstalada,
            onFecharChamadoResolvido = onFecharChamadoResolvido,
            onMarcarNaoResolveu = onMarcarNaoResolveu
        )

        if (chamado.status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO || chamado.status == StatusChamado.RESOLVIDO) {
            item {
                OutlinedButton(
                    onClick = { onAbrirChamadoRelacionado(chamado.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = IconesApp.Documento,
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
                                imageVector = IconesApp.Historico,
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
