package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.content.Intent
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.screen.chamado.icone
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import java.io.File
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.SyncStatusLabel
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
    val context = LocalContext.current

    val versaoAtualInstalada = BuildConfig.VERSION_CODE
    val versaoMinimaSolucao = chamado.solucaoDisponivelVersionCode
    val fechamentoBloqueadoPorVersao =
        chamado.status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO &&
                versaoMinimaSolucao != null &&
                versaoAtualInstalada < versaoMinimaSolucao

    val descricaoVersaoMinimaSolucao = if (versaoMinimaSolucao != null) {
        if (!chamado.solucaoDisponivelVersionName.isNullOrBlank()) {
            context.getString(
                R.string.chamado_versao_com_code,
                chamado.solucaoDisponivelVersionName,
                versaoMinimaSolucao,
            )
        } else {
            context.getString(R.string.chamado_versao_code, versaoMinimaSolucao)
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
        itemCabecalhoChamado(chamado, dateFormatter)

        // Chamado encerrado não mostra o cartão de envio automático; o estado do envio (ex.: fechamento
        // ainda na fila) continua visível logo abaixo do cabeçalho, como antes da padronização.
        if (statusFinal) {
            item {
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

        // Fluxo online: o ZIP fica como seção recolhível DENTRO do cartão de envio automático.
        // Fluxo só local: o cartão do pacote ZIP é a ação principal e aparece sozinho.
        if (!statusFinal) {
            item {
                if (fluxoOnline) {
                    EnvioAutomaticoCard(
                        chamado = chamado,
                        sincronizando = sincronizando,
                        pendenciasSync = pendenciasSync,
                        onSincronizarAgora = onSincronizarAgora,
                        conteudoZip = {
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
                                onExportacaoMensagemLida = onExportacaoMensagemLida,
                                embutido = true
                            )
                        }
                    )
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
                BotaoSecundario(
                    texto = stringResource(R.string.chamado_abrir_relacionado),
                    onClick = { onAbrirChamadoRelacionado(chamado.id) },
                    icone = IconesApp.Documento,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ── Solicitação (categoria, prioridade, descrição e passos) ────────────
        item { CartaoSolicitacao(chamado) }

        // ── Resposta Técnica ───────────────────────────────────────────────────
        if (chamado.resposta != null) {
            item { CartaoRespostaEquipe(chamado.resposta) }
        }

        // ── Anexos ────────────────────────────────────────────────────────────
        if (!chamado.anexos.isNullOrEmpty()) {
            item {
                ChamadoAttachmentsSection(
                    anexos = chamado.anexos,
                    onAbrirAnexo = { file -> abrirAnexoChamado(context, file) }
                )
            }
        }

        // ── Histórico (linha do tempo) ─────────────────────────────────────────
        item { ChamadoHistoricoSecao(historico = historico, dateFormatter = dateFormatter) }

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

/** Abre o anexo no visualizador do aparelho (só se o arquivo ainda existir). */
private fun abrirAnexoChamado(context: Context, file: File) {
    if (!file.exists()) return
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val mimeType = if (FotoFormato.fromExtensao(file.extension) != null) {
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
                context.getString(
                    if (mimeType.startsWith("image/")) R.string.chamado_ver_imagem else R.string.chamado_abrir_com
                ),
            )
        )
    }
}

/** Cartão neutro das seções de leitura: fundo `surfaceContainerHigh`, borda 1dp `outlineVariant`. */
@Composable
internal fun CartaoLeitura(
    modifier: Modifier = Modifier,
    conteudo: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = conteudo
        )
    }
}

/** Título de cartão: ícone em Pergaminho (acento secundário) + texto. */
@Composable
internal fun TituloCartao(icone: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icone, contentDescription = null, modifier = Modifier.size(20.dp), tint = acentoSecundario())
        Text(text = texto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

/** Rótulo à esquerda e valor à direita; com fonte grande (>1,3×) empilha em coluna. */
@Composable
private fun LinhaRotuloValor(rotulo: String, valor: @Composable () -> Unit) {
    val rotuloUi: @Composable () -> Unit = {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { rotuloUi(); valor() }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) { rotuloUi(); valor() }
    }
}

/** Etiqueta de contorno com seta de tendência: a prioridade nunca usa cor própria. */
@Composable
private fun EtiquetaPrioridade(prioridade: PrioridadeChamado) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(prioridade.icone(), contentDescription = null, modifier = Modifier.size(14.dp))
            Text(text = stringResource(prioridade.rotuloRes()), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TextoComRotulo(rotulo: String, texto: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = rotulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = texto, style = MaterialTheme.typography.bodyLarge, lineHeight = 22.sp)
    }
}

/** "Solicitação": reúne Categoria, Prioridade, Descrição e Passos para reproduzir. */
@Composable
internal fun CartaoSolicitacao(chamado: Chamado) {
    CartaoLeitura {
        TituloCartao(IconesApp.Documento, stringResource(R.string.chamado_solicitacao))
        LinhaRotuloValor(stringResource(R.string.chamado_categoria)) {
            Text(text = stringResource(chamado.categoria.rotuloRes()), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
        LinhaRotuloValor(stringResource(R.string.chamado_prioridade)) { EtiquetaPrioridade(chamado.prioridade) }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        TextoComRotulo(stringResource(R.string.chamado_descricao_solicitacao), chamado.descricao)
        if (!chamado.passosParaReproduzir.isNullOrBlank()) {
            TextoComRotulo(stringResource(R.string.chamado_passos), chamado.passosParaReproduzir)
        }
    }
}

/** Resposta da equipe em cartão neutro. */
@Composable
internal fun CartaoRespostaEquipe(resposta: String) {
    CartaoLeitura {
        TituloCartao(IconesApp.Historico, stringResource(R.string.chamado_resposta_equipe))
        Text(text = resposta, style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
    }
}
