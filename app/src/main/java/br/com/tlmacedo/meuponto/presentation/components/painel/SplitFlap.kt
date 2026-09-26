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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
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
    fontSize: TextUnit = TextUnit.Unspecified,
    textColor: Color = PainelMarfim,
    background: Color = PainelCaixaClara
) {
    // Sem tamanho explícito, a fonte acompanha a altura da régua (dp -> sp), sem escalar duas vezes.
    val tamanhoFonte = if (fontSize.isSpecified) fontSize else with(LocalDensity.current) { (height * 0.72f).toSp() }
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
                    fontSize = tamanhoFonte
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
                .background(PainelCostura.copy(alpha = 0.3f))
        )
    }
}

/** Trecho de uma linha do painel: dígitos viram réguas, letras (unidades) viram texto pequeno. */
private enum class TipoTrecho { REGUA, UNIDADE, ESPACO }

private fun tipoDoCaractere(c: Char) = when {
    c.isLetter() -> TipoTrecho.UNIDADE
    c == ' ' -> TipoTrecho.ESPACO
    else -> TipoTrecho.REGUA
}

/**
 * Uma linha inteira do painel: cada dígito, sinal ou ":" de [text] é uma régua independente;
 * unidades como "h" e "min" ficam como texto pequeno ao lado, para não virarem réguas soltas.
 * Usada para horários e saldos — a marca registrada do mundo visual do MeuPonto.
 *
 * As réguas crescem junto com a escala de fonte do sistema (até 2x), mas nunca além
 * da largura disponível: se não couber, a linha inteira encolhe proporcionalmente.
 * Para leitores de tela a linha é um único texto, não um dígito por régua.
 */
@Composable
fun SplitFlapRow(
    text: String,
    modifier: Modifier = Modifier,
    charWidth: Dp = 18.dp,
    charHeight: Dp = 26.dp,
    gap: Dp = 2.dp,
    textColor: Color = PainelMarfim,
    background: Color = PainelCaixaClara
) {
    val density = LocalDensity.current
    // Mede a escala real de 16sp (inclui a escala não linear do Android 14+).
    val escalaFonte = remember(density) {
        with(density) { (16.sp.toDp().value / 16f).coerceIn(1f, 2f) }
    }
    val trechos = remember(text) {
        buildList {
            var i = 0
            while (i < text.length) {
                val tipo = tipoDoCaractere(text[i])
                var j = i + 1
                if (tipo == TipoTrecho.UNIDADE) {
                    while (j < text.length && tipoDoCaractere(text[j]) == TipoTrecho.UNIDADE) j++
                }
                add(tipo to text.substring(i, j))
                i = j
            }
        }
    }
    val larguraEspaco = charWidth * 0.4f
    val larguraUnidade = { n: Int -> charWidth * (0.55f * n) }
    val larguraRegua = { c: Char -> if (c == ':') charWidth * 0.55f else charWidth }

    BoxWithConstraints(
        modifier = modifier.clearAndSetSemantics { contentDescription = text }
    ) {
        var larguraNatural = 0.dp
        trechos.forEach { (tipo, t) ->
            larguraNatural += when (tipo) {
                TipoTrecho.REGUA -> t.fold(0.dp) { acc, c -> acc + larguraRegua(c) } + gap * (t.length - 1)
                TipoTrecho.UNIDADE -> larguraUnidade(t.length)
                TipoTrecho.ESPACO -> larguraEspaco
            }
        }
        larguraNatural += gap * (trechos.size - 1).coerceAtLeast(0)
        val escala = if (constraints.hasBoundedWidth && larguraNatural > 0.dp) {
            minOf(escalaFonte, maxWidth / larguraNatural).coerceAtLeast(0.6f)
        } else {
            escalaFonte
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap * escala),
            verticalAlignment = Alignment.CenterVertically
        ) {
            trechos.forEach { (tipo, t) ->
                when (tipo) {
                    TipoTrecho.REGUA -> Row(horizontalArrangement = Arrangement.spacedBy(gap * escala)) {
                        t.forEach { c ->
                            SplitFlapChar(
                                char = c,
                                width = larguraRegua(c) * escala,
                                height = charHeight * escala,
                                textColor = textColor,
                                background = background
                            )
                        }
                    }
                    TipoTrecho.ESPACO -> Spacer(modifier = Modifier.width(larguraEspaco * escala))
                    TipoTrecho.UNIDADE -> Text(
                        text = t,
                        style = TextStyle(
                            fontFamily = PainelDigitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = with(density) { (charHeight * escala * 0.5f).toSp() }
                        ),
                        color = textColor.copy(alpha = 0.75f),
                        maxLines = 1
                    )
                }
            }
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
            .clip(RoundedCornerShape(8.dp))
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
