// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryProgressoMeta.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.theme.temaEscuro1
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.LocalPremiumTokens
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor

enum class TipoProgresso {
    LINEAR,
    CIRCULAR
}

internal val DEFAULT_MIN_SIZE = 140.dp

@Composable
fun ProgressoMeta(
    progresso: Float,
    percentualTexto: String,
    descricao: String,
    realizado: String,
    meta: String,
    tipoInicial: TipoProgresso = TipoProgresso.LINEAR,
    modifier: Modifier = Modifier,
) {
    val adaptive = LocalAdaptiveInfo.current
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current

    var tipo by remember { mutableStateOf(tipoInicial) }
    var larguraPx by remember { mutableStateOf(0f) }

    val density = LocalDensity.current

    val haptic = LocalHapticFeedback.current

    val animatedProgress by animateFloatAsState(
        targetValue = progresso.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "progressAnim"
    )

    // 🎨 Cor dinâmica
    val cor = when {
        progresso >= 1f -> saldoColor(1)
        progresso < 0.5f -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = DEFAULT_MIN_SIZE),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 1.dp,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp)
        ) {

            // 🔥 ANIMAÇÃO ENTRE MODOS
            AnimatedContent(
                targetState = tipo,
                transitionSpec = {
                    fadeIn(tween(300)) + scaleIn(initialScale = 0.92f) togetherWith
                            fadeOut(tween(200)) + scaleOut(targetScale = 1.05f)
                },
                label = "tipoAnim"
            ) { currentTipo ->

                when (currentTipo) {

                    TipoProgresso.LINEAR -> {

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Spacer(Modifier.height(15.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(35.dp)
                                    .clickable(role = Role.Button) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        tipo = TipoProgresso.CIRCULAR
                                    }
                                    .onGloballyPositioned {
                                        larguraPx = it.size.width.toFloat()
                                    }
                            ) {

                                // 🔵 Barra
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(cor.copy(alpha = 0.08f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedProgress)
                                            .clip(RoundedCornerShape(50))
                                            .background(cor)
                                    )
                                }

                                // 🔥 Tooltip
                                if (larguraPx > 0f) {

                                    val posX = larguraPx * animatedProgress
                                    val tooltipWidthPx = with(density) { 60.dp.toPx() }

                                    val safeOffsetPx = when {
                                        animatedProgress < 0.1f -> 0f
                                        animatedProgress > 0.9f -> larguraPx - tooltipWidthPx
                                        else -> posX - (tooltipWidthPx / 2)
                                    }

                                    val safeOffset = with(density) { safeOffsetPx.toDp() }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .offset(x = safeOffset, y = (-18).dp)
                                    ) {

                                        Box(
                                            modifier = Modifier
                                                .shadow(4.dp, RoundedCornerShape(8.dp))
                                                .background(
                                                    color = cor,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                percentualTexto,
                                                // Escuro 1: os acentos são claros, então o texto do balão é escuro.
                                                color = if (temaEscuro1()) MaterialTheme.colorScheme.surface else Color.White,
                                                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(
                                                    color = cor,
                                                    shape = RoundedCornerShape(1.dp)
                                                )
                                                .rotate(45f)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                        }
                    }

                    TipoProgresso.CIRCULAR -> {

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(55.dp)
                                .clickable(role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    tipo = TipoProgresso.LINEAR
                                }
                        ) {
                            CircularProgressIndicator(
                                progress = { animatedProgress },
                                strokeWidth = 6.dp,
                                color = cor,
                                trackColor = cor.copy(alpha = 0.1f),
                                modifier = Modifier.fillMaxSize(),
                            )

                            Text(
                                percentualTexto,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = cor
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                descricao,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.historico_item_meta),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }

            Spacer(Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.historico_feito),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = realizado,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}
