package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.screen.chamado.icone
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import br.com.tlmacedo.meuponto.presentation.theme.warningContainerColor

/** Bloco neutro interno dos diálogos (superfície mais alta que o fundo do diálogo, com contorno fino). */
@Composable
private fun BlocoNeutro(modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = conteudo
    )
}

@Composable
fun ImportacaoConfirmacaoDialog(
    previa: RespostaChamado,
    avisoDivergenciaNome: String?,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Text(
                text = stringResource(R.string.chamado_importacao_titulo),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                ImportacaoConfirmacaoCorpo(previa, avisoDivergenciaNome)
            }
        },
        confirmButton = {
            BotaoPrincipal(texto = stringResource(R.string.chamado_aplicar_resposta), onClick = onConfirmar)
        },
        dismissButton = {
            BotaoTexto(texto = stringResource(R.string.chamado_cancelar), onClick = onCancelar)
        }
    )
}

/** Corpo do diálogo de importação (sem o AlertDialog): capturável e testável sem abrir janela. */
@Composable
internal fun ImportacaoConfirmacaoCorpo(
    previa: RespostaChamado,
    avisoDivergenciaNome: String?
) {
    var documentoExpandido by rememberSaveable(previa.identificador, previa.sequencia) {
        mutableStateOf(false)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        previa.tituloMensagemUsuario?.takeIf { it.isNotBlank() }?.let { titulo ->
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Text(
            text = stringResource(R.string.chamado_importacao_enviado_por, previa.respondidoPor),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        BlocoNeutro {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Status sem cor própria: ícone do mapa único + texto neutro.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = previa.novoStatus.icone(),
                        contentDescription = null,
                        tint = acentoSecundario(),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.chamado_importacao_novo_status, stringResource(previa.novoStatus.rotuloRes())),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = stringResource(R.string.chamado_importacao_revisao_pacote, previa.sequencia),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                previa.supportRevision?.let {
                    Text(
                        text = stringResource(R.string.chamado_importacao_revisao_equipe, it.toString()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        BlocoNeutro {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = previa.mensagem,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                previa.proximaAcao?.takeIf { it.isNotBlank() }?.let {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.chamado_importacao_proxima_acao),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                previa.solucaoDisponivelVersionName?.let { versao ->
                    Text(
                        text = stringResource(
                            R.string.chamado_importacao_versao_correcao,
                            previa.solucaoDisponivelVersionCode
                                ?.let { stringResource(R.string.chamado_versao_com_code, versao, it) }
                                ?: versao,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!previa.resumoAnalise.isNullOrBlank() ||
            !previa.causaRaiz.isNullOrBlank() ||
            previa.comentarios.isNotEmpty()
        ) {
            BlocoNeutro {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.chamado_importacao_observacoes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    previa.resumoAnalise?.takeIf { it.isNotBlank() }?.let {
                        Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    previa.causaRaiz?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = stringResource(R.string.chamado_importacao_causa_raiz, it),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    previa.comentarios.forEach { comentario ->
                        Text(
                            text = "• $comentario",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (!previa.documentoHumano.isNullOrBlank()) {
            BlocoNeutro {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.chamado_importacao_documento),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = previa.documentoHumano,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (documentoExpandido) Int.MAX_VALUE else 8
                    )
                    BotaoTexto(
                        texto = stringResource(
                            if (documentoExpandido) R.string.chamado_importacao_recolher
                            else R.string.chamado_importacao_ver_completo
                        ),
                        onClick = { documentoExpandido = !documentoExpandido }
                    )
                }
            }
        }

        // Aviso de divergência: faixa de aviso (âmbar), nunca verde nem vermelho de erro.
        if (avisoDivergenciaNome != null) {
            Surface(
                color = warningContainerColor(),
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        IconesApp.Alerta,
                        null,
                        tint = warningColor(),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = avisoDivergenciaNome,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.chamado_importacao_confirmar),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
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
                text = stringResource(R.string.chamado_resposta_titulo),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                ExportacaoRespostaCorpo(
                    descricao = descricao,
                    onDescricaoChange = { descricao = it },
                    anexos = anexos,
                    onAdicionarAnexos = onAdicionarAnexos,
                    onRemoverAnexo = onRemoverAnexo
                )
            }
        },
        confirmButton = {
            BotaoPrincipal(
                texto = stringResource(R.string.chamado_gerar_zip),
                onClick = { onConfirmar(descricao) },
                enabled = descricao.isNotBlank()
            )
        },
        dismissButton = {
            BotaoTexto(texto = stringResource(R.string.chamado_cancelar), onClick = onCancelar)
        }
    )
}

/** Corpo do diálogo de resposta (sem o AlertDialog): o texto vem de fora, então é capturável sem estado. */
@Composable
internal fun ExportacaoRespostaCorpo(
    descricao: String,
    onDescricaoChange: (String) -> Unit,
    anexos: List<Uri>,
    onAdicionarAnexos: () -> Unit,
    onRemoverAnexo: (Uri) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(R.string.chamado_resposta_instrucao),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CampoTexto(
            valor = descricao,
            onValorChange = onDescricaoChange,
            rotulo = stringResource(R.string.chamado_resposta_campo),
            modifier = Modifier.fillMaxWidth(),
            maxLinhas = 5
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.chamado_resposta_anexos, anexos.size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onAdicionarAnexos) {
                    Icon(
                        IconesApp.Anexo,
                        contentDescription = stringResource(R.string.chamado_resposta_adicionar),
                        tint = acentoSecundario()
                    )
                }
            }

            if (anexos.isEmpty()) {
                Text(
                    text = stringResource(R.string.chamado_resposta_nenhum),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                anexos.forEach { uri ->
                    BlocoNeutro {
                        Row(
                            modifier = Modifier.padding(start = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                IconesApp.Documento,
                                null,
                                tint = acentoSecundario(),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = uri.lastPathSegment ?: stringResource(R.string.chamado_anexo_arquivo),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            IconButton(onClick = { onRemoverAnexo(uri) }) {
                                Icon(
                                    IconesApp.Fechar,
                                    contentDescription = stringResource(R.string.chamado_resposta_remover),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
