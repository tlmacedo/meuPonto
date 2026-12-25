package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.StatusChip
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.SyncStatusLabel
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter

/** Cabeçalho do chamado: identificador, métrica, status, título e data de abertura. */
internal fun LazyListScope.itemCabecalhoChamado(
    chamado: Chamado,
    statusColor: Color,
    dateFormatter: DateTimeFormatter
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
}

/** Cartão de validação da correção (status AGUARDANDO_VALIDACAO_USUARIO). */
internal fun LazyListScope.itemValidacaoChamado(
    chamado: Chamado,
    importState: ChamadoImportState,
    fechamentoBloqueadoPorVersao: Boolean,
    descricaoVersaoMinimaSolucao: String?,
    versaoAtualInstalada: Int,
    onFecharChamadoResolvido: () -> Unit,
    onMarcarNaoResolveu: () -> Unit
) {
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
                                IconesApp.Alerta
                            } else {
                                IconesApp.UsarItem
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
                                imageVector = IconesApp.UsarItem,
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
                                imageVector = IconesApp.Fechar,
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
}
