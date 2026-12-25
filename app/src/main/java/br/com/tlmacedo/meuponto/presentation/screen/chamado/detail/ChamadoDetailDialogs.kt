package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.getStatusColor
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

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
                            Icon(IconesApp.Alerta, null, modifier = Modifier.size(20.dp))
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
                                IconesApp.Anexo,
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
                                            IconesApp.Documento,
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
                                                IconesApp.Fechar,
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
