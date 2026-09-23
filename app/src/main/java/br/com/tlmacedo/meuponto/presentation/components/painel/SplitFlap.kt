// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/painel/SplitFlap.kt
package br.com.tlmacedo.meuponto.presentation.components.painel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.presentation.theme.PainelCaixa
import br.com.tlmacedo.meuponto.presentation.theme.PainelCaixaClara
import br.com.tlmacedo.meuponto.presentation.theme.PainelCostura
import br.com.tlmacedo.meuponto.presentation.theme.PainelDigitFontFamily
import br.com.tlmacedo.meuponto.presentation.theme.PainelMarfim

/**
 * Um caractere do painel de partidas: vira mecanicamente quando o valor muda,
 * como uma régua de aeroporto/rodoviária revelando o próximo dígito.
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun SplitFlapChar(
    char: Char,
    modifier: Modifier = Modifier,
    width: Dp = 20.dp,
    height: Dp = 28.dp,
    fontSize: TextUnit = (height.value * 0.6f).sp,
    textColor: Color = PainelMarfim,
    background: Color = PainelCaixa
) {
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(2.dp))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = char,
            transitionSpec = {
                // A régua "vira": o novo caractere entra de cima empurrando o anterior para baixo.
                (slideInVertically(animationSpec = tween(220, easing = EaseInOutCubic)) { -it } togetherWith
                    slideOutVertically(animationSpec = tween(220, easing = EaseInOutCubic)) { it })
                    .using(SizeTransform(clip = true))
            },
            label = "splitFlapChar"
        ) { c ->
            Text(
                text = c.toString(),
                style = TextStyle(
                    fontFamily = PainelDigitFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = fontSize
                ),
                color = textColor
            )
        }
        // Costura horizontal ao centro, como a dobradiça física da régua.
        Box(
            modifier = Modifier
                .height(1.dp)
                .width(width)
                .align(Alignment.Center)
                .background(PainelCostura.copy(alpha = 0.55f))
        )
    }
}

/**
 * Uma linha inteira do painel: cada caractere de [text] é uma régua independente.
 * Usada para horários e saldos — a marca registrada do mundo visual do MeuPonto.
 */
@Composable
fun SplitFlapRow(
    text: String,
    modifier: Modifier = Modifier,
    charWidth: Dp = 18.dp,
    charHeight: Dp = 26.dp,
    fontSize: TextUnit = (charHeight.value * 0.6f).sp,
    gap: Dp = 2.dp,
    textColor: Color = PainelMarfim,
    background: Color = PainelCaixa
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        text.forEach { c ->
            SplitFlapChar(
                char = c,
                width = if (c == ':') charWidth * 0.55f else charWidth,
                height = charHeight,
                fontSize = fontSize,
                textColor = textColor,
                background = background
            )
        }
    }
}

/**
 * Caixa do painel: fundo carvão/grafite com costura fina, usada como base para
 * as linhas de partida (próxima batida, saldo do dia, batidas do dia).
 */
@Composable
fun PainelBox(
    modifier: Modifier = Modifier,
    ativo: Boolean = false,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (ativo) PainelCaixaClara else PainelCaixa)
            .padding(1.dp)
    ) {
        content()
    }
}

/** Uma linha fina de costura, para separar seções dentro de um [PainelBox]. */
@Composable
fun PainelDivisor(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(1.dp)
            .background(PainelCostura)
    )
}

/**
 * Linha pontilhada horizontal — a "perfuração" de um recibo/extrato.
 * Usada pelo visual Extrato Bancário entre lançamentos.
 */
@Composable
fun LinhaPontilhada(
    modifier: Modifier = Modifier,
    color: Color = PainelCostura,
    thickness: Dp = 1.dp
) {
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
    ) {
        val dash = androidx.compose.ui.graphics.drawscope.Stroke(
            width = thickness.toPx(),
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                floatArrayOf(8f, 6f), 0f
            )
        )
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(0f, thickness.toPx() / 2),
            end = androidx.compose.ui.geometry.Offset(size.width, thickness.toPx() / 2),
            strokeWidth = dash.width,
            pathEffect = dash.pathEffect
        )
    }
}
