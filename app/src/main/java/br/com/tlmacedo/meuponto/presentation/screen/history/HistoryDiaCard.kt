// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaCard.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import br.com.tlmacedo.meuponto.util.pluralizar
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun DiaCard(
    infoDia: InfoDiaHistorico,
    isExpandido: Boolean,
    saldoBancoAcumulado: Int?,
    onToggleExpansao: () -> Unit,
    onNavigateToDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resumoCompleto = infoDia.resumoCompleto
    val resumo = resumoCompleto.resumoDia
    val statusColor = getStatusColor(resumo.status)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onToggleExpansao() }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            val adaptive = LocalAdaptiveInfo.current
            val ladoEsquerdo: @Composable (Modifier) -> Unit = { mod ->
                Row(verticalAlignment = Alignment.Top, modifier = mod) {
                    Text(infoDia.emoji, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            resumo.data.format(DateFormatters.DATA),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            buildString {
                                append(
                                    resumo.data.dayOfWeek.getDisplayName(
                                        TextStyle.FULL,
                                        Locale.forLanguageTag("pt-BR")
                                    ).replaceFirstChar { it.uppercase() })
                                if (infoDia.pontos.isNotEmpty()) {
                                    append(" (${resumo.jornadaPrevistaMinutos.minutosParaDuracaoCompacta()})")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        infoDia.descricaoCurta?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            val ladoDireito: @Composable (Alignment.Horizontal) -> Unit = { alinhamento ->
                Row(verticalAlignment = Alignment.Top) {
                    Column(
                        horizontalAlignment = alinhamento,
                        modifier = Modifier.widthIn(max = 160.dp)
                    ) {
                        if (infoDia.pontos.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (infoDia.isAutoFilled) {
                                    Icon(
                                        imageVector = Icons.Default.HistoryToggleOff,
                                        contentDescription = "Ponto automático",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    /*
                                     * Quando há declaração/ausência abonada no dia,
                                     * o total exibido no cabeçalho deve refletir o
                                     * total computado para a jornada.
                                     */
                                    if (infoDia.temDeclaracaoAbonada) {
                                        infoDia.totalComputadoHistoricoMinutos.minutosParaDuracaoCompacta()
                                    } else {
                                        resumoCompleto.horasTrabalhadasMinutos.minutosParaDuracaoCompacta()
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                if (infoDia.temDeclaracaoAbonada) {
                                    infoDia.labelComAusenciaParcial
                                } else {
                                    pluralizar(infoDia.intervalos.size, "turno", "turnos")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            val textoSemRegistro = textoHistoricoSemRegistro(infoDia)
                            if (textoSemRegistro.isNotBlank()) {
                                Text(
                                    textoSemRegistro,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    InconsistenciaBadge(pendenciaDia = pendenciaHistorico(infoDia))
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        if (isExpandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpandido) "Recolher" else "Expandir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (adaptive.isLargeFont) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ladoEsquerdo(Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    ladoDireito(Alignment.Start)
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ladoEsquerdo(Modifier.weight(1f))
                    ladoDireito(Alignment.End)
                }
            }

            AnimatedVisibility(
                visible = isExpandido,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    val pendencia = pendenciaHistorico(infoDia)
                    val inconsistenciasLegado = inconsistenciasLegadoHistorico(infoDia)
                    if (pendencia != null) {
                        InconsistenciasSection(pendencia)
                        Spacer(Modifier.height(8.dp))
                    } else if (inconsistenciasLegado.isNotEmpty()) {
                        InconsistenciasSectionLegacy(inconsistenciasLegado)
                        Spacer(Modifier.height(8.dp))
                    }
                    infoDia.feriado?.let { FeriadoInfoSection(it); Spacer(Modifier.height(8.dp)) }
                    infoDia.ausenciaPrincipal?.let {
                        AusenciaInfoSection(it); Spacer(
                        Modifier.height(
                            8.dp
                        )
                    )
                    }
                    if (infoDia.declaracoes.isNotEmpty()) {
                        DeclaracoesSection(
                            declaracoes = infoDia.declaracoes,
                            minutosAlemJornada = resumoCompleto.minutosAbonadoAlemJornada
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    if (infoDia.intervalos.isNotEmpty()) TurnosSection(infoDia.intervalos)
                    if (infoDia.temIntervalo) {
                        Spacer(Modifier.height(8.dp))
                        IntervaloSection(resumoCompleto)
                    }
                    if (infoDia.jornadaCompleta || resumo.isJornadaZerada || infoDia.isSemJornada) {
                        Spacer(Modifier.height(8.dp)); SaldosSection(
                            resumoCompleto,
                            saldoBancoAcumulado
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        onClick = onNavigateToDay,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Ver detalhes do dia",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
