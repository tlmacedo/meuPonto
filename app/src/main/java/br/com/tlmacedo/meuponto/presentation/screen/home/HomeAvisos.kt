// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeAvisos.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import androidx.compose.foundation.shape.CircleShape
import br.com.tlmacedo.meuponto.util.pluralizar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.FeriasCountdown
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.appColors

@Composable
internal fun FeriasCountdownHomeCard(
    countdown: FeriasCountdown,
    onClick: () -> Unit,
    onEditar: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    ThemedOutlinedSurface(
        modifier = modifier
            .clickable(onClick = onClick, role = Role.Button)
            .animateContentSize(),
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Folha),
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemedIconTile(
                icon = Icons.Default.Event,
                tint = MaterialTheme.colorScheme.primary,
                size = 54.dp,
                iconSize = 28.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = countdown.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = countdown.periodo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                countdown.detalhe?.let { detalhe ->
                    Text(
                        text = detalhe,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = if (countdown.diasRestantes == 1L) "1 dia" else "${countdown.diasRestantes} dias",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Opções das férias",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Editar férias") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditar()
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("Excluir férias") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onExcluir()
                        }
                    )
                }
            }
        }
    }
}

internal fun rotuloAcaoAusenciaHome(tipo: TipoAusencia): String =
    tipo.descricao.lowercase()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InconsistenciaBottomSheet(
    pendencia: PendenciaDia,
    onDismiss: () -> Unit,
    onVerPendencias: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titulo = when (pendencia.status) {
        StatusDiaPonto.BLOQUEADO -> "Ponto bloqueado hoje"
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> "Atenção no ponto de hoje"
        else -> "Informações do ponto"
    }
    val icone = when (pendencia.status) {
        StatusDiaPonto.BLOQUEADO -> Icons.Outlined.Error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> Icons.Outlined.Warning
        else -> Icons.Outlined.Info
    }
    val iconeTint = when (pendencia.status) {
        StatusDiaPonto.BLOQUEADO -> MaterialTheme.colorScheme.error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    ThemedModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = icone, contentDescription = null, tint = iconeTint)
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "${pluralizar(pendencia.inconsistencias.size, "inconsistência detectada", "inconsistências detectadas")} hoje",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val ordenadas = pendencia.inconsistencias.sortedBy { it.inconsistencia.severidade.ordinal }
            ordenadas.forEach { detectada ->
                val tipo = when {
                    detectada.isBloqueante -> TipoAlertaInline.BLOQUEANTE
                    detectada.isPendente -> TipoAlertaInline.PENDENTE
                    else -> TipoAlertaInline.INFO
                }
                AlertaInlineCard(
                    tipo = tipo,
                    titulo = detectada.inconsistencia.descricao,
                    mensagem = detectada.detalhes ?: ""
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Fechar")
                }
                Button(
                    onClick = onVerPendencias,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Ver Pendências")
                }
            }
        }
    }
}

@Composable
internal fun JustificativaInfoCard(
    tituloPendencia: String,
    informacoesPendencia: String?,
    justificativa: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    /*
     * Estado intencionalmente local e não saveable:
     * sempre inicia colapsado quando o card é recriado.
     */
    val expandidoState = remember(
        tituloPendencia,
        informacoesPendencia,
        justificativa
    ) {
        mutableStateOf(false)
    }

    val expandido = expandidoState.value
    val animacaoCardSpec = tween<IntSize>(
        durationMillis = 260,
        easing = FastOutSlowInEasing
    )
    val animacaoAlphaSpec = tween<Float>(
        durationMillis = 180,
        easing = FastOutSlowInEasing
    )
    val rotacaoSeta = animateFloatAsState(
        targetValue = if (expandido) 180f else 0f,
        animationSpec = tween(
            durationMillis = 220,
            easing = FastOutSlowInEasing
        ),
        label = "justificativaInfoCardArrowRotation"
    )

    val avisoCores = MaterialTheme.appColors
    val corAmarelaFundo = avisoCores.warningContainer
    val corAmarelaBorda = avisoCores.warningAccent
    val corAmarelaBloco = avisoCores.warningBlock
    val corTextoEscuro = avisoCores.onWarningBlock
    val corTextoClaro = avisoCores.onWarningContainer
    val corTextoSuave = avisoCores.onWarningContainerVariant
    val motivoCompacto = informacoesPendencia
        ?.takeIf { it.isNotBlank() }
        ?: "Pendência justificada neste dia."

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
        colors = CardDefaults.cardColors(
            containerColor = corAmarelaFundo
        ),
        border = BorderStroke(1.25.dp, corAmarelaBorda),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = animacaoCardSpec
                )
                .clickable(role = Role.Button) { expandidoState.value = !expandido }
                .padding(
                    horizontal = 14.dp,
                    vertical = if (expandido) 14.dp else 10.dp
                ),
            verticalArrangement = Arrangement.spacedBy(
                if (expandido) 10.dp else 6.dp
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = corAmarelaBorda
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "Pendência justificada",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = corTextoClaro,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!expandido) {
                        Text(
                            text = tituloPendencia,
                            style = MaterialTheme.typography.bodySmall,
                            color = corTextoClaro,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Toque para recolher",
                            style = MaterialTheme.typography.bodySmall,
                            color = corTextoSuave,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { expandidoState.value = !expandido }
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (expandido) {
                            "Recolher detalhes"
                        } else {
                            "Expandir detalhes"
                        },
                        tint = corAmarelaBorda,
                        modifier = Modifier.rotate(rotacaoSeta.value)
                    )
                }
            }

            if (!expandido) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = motivoCompacto,
                        style = MaterialTheme.typography.bodySmall,
                        color = corTextoSuave,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!justificativa.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = corAmarelaBloco,
                                    shape = CircleShape
                                )
                                .border(
                                    width = 1.dp,
                                    color = corAmarelaBorda,
                                    shape = CircleShape
                                )
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Justificada",
                                style = MaterialTheme.typography.labelSmall,
                                color = corTextoEscuro,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = expandido,
                enter = fadeIn(
                    animationSpec = animacaoAlphaSpec
                ) + expandVertically(
                    animationSpec = animacaoCardSpec
                ),
                exit = fadeOut(
                    animationSpec = animacaoAlphaSpec
                ) + shrinkVertically(
                    animationSpec = animacaoCardSpec
                )
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Pendência",
                            style = MaterialTheme.typography.labelLarge,
                            color = corAmarelaBorda,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tituloPendencia,
                            style = MaterialTheme.typography.bodyMedium,
                            color = corTextoClaro
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Motivo",
                            style = MaterialTheme.typography.labelLarge,
                            color = corAmarelaBorda,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = motivoCompacto,
                            style = MaterialTheme.typography.bodySmall,
                            color = corTextoClaro
                        )
                    }

                    justificativa
                        ?.takeIf { it.isNotBlank() }
                        ?.let { textoJustificativa ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Justificativa",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = corAmarelaBorda,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = corAmarelaBloco,
                                            shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = corAmarelaBorda,
                                            shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande)
                                        )
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = textoJustificativa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = corTextoEscuro
                                    )
                                }
                            }
                        }

                    Text(
                        text = "Abrir Pendências",
                        style = MaterialTheme.typography.labelLarge,
                        color = corAmarelaBorda,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(role = Role.Button) { onClick() }
                    )
                }
            }
        }
    }
}
