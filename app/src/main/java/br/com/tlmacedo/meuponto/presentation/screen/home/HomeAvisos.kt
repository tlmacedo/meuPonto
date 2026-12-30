// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeAvisos.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.core.texto.rotulos.detalhesTexto
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.theme.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InconsistenciaBottomSheet(
    pendencia: PendenciaDia,
    onDismiss: () -> Unit,
    onVerPendencias: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titulo = when (pendencia.status) {
        StatusDiaPonto.BLOQUEADO -> stringResource(R.string.home_ponto_bloqueado_hoje)
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> stringResource(R.string.home_atencao_no_ponto_de_hoje)
        else -> stringResource(R.string.home_informacoes_do_ponto)
    }
    val icone = when (pendencia.status) {
        StatusDiaPonto.BLOQUEADO -> IconesApp.Erro
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> IconesApp.Alerta
        else -> IconesApp.Informacao
    }
    val iconeTint = when (pendencia.status) {
        StatusDiaPonto.BLOQUEADO -> MaterialTheme.colorScheme.error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> MaterialTheme.colorScheme.tertiary
        else -> acentoSecundario()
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
                text = pluralStringResource(
                        R.plurals.home_inconsistencias_detectadas_hoje,
                        formaPlural(pendencia.inconsistencias.size),
                        pendencia.inconsistencias.size
                    ),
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
                    titulo = stringResource(detectada.inconsistencia.rotuloRes()),
                    mensagem = detectada.detalhesTexto(LocalContext.current) ?: ""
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
                    Text(stringResource(R.string.home_fechar))
                }
                Button(
                    onClick = onVerPendencias,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.home_ver_pendencias))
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
        ?: stringResource(R.string.home_pendencia_justificada_neste_dia)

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
                    imageVector = IconesApp.Informacao,
                    contentDescription = null,
                    tint = corAmarelaBorda
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_pendencia_justificada),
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
                            text = stringResource(R.string.home_toque_para_recolher),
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
                        imageVector = IconesApp.Expandir,
                        contentDescription = if (expandido) {
                            stringResource(R.string.home_recolher_detalhes)
                        } else {
                            stringResource(R.string.home_expandir_detalhes)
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
                                text = stringResource(R.string.home_justificada),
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
                            text = stringResource(R.string.home_pendencia),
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
                            text = stringResource(R.string.home_motivo),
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
                                    text = stringResource(R.string.home_justificativa),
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
                        text = stringResource(R.string.home_abrir_pendencias),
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
