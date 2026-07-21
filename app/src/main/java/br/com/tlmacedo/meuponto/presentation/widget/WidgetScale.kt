// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetScale.kt
package br.com.tlmacedo.meuponto.presentation.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import kotlin.math.roundToInt

private const val WIDTH_DP_MIN = 70f
private const val WIDTH_DP_MAX = 480f
private const val HEIGHT_DP_MIN = 50f
private const val HEIGHT_DP_MAX = 260f
private const val SIZE_FACTOR_MIN = 0.86f
private const val SIZE_FACTOR_MAX = 1.30f

private const val FONT_SCALE_GROW_LIMIT = 1.15f
private const val FONT_SCALE_SHRINK_FLOOR = 0.80f

/**
 * Fator de escala contínuo (não em degraus) derivado de uma dimensão real do
 * widget entregue pelo launcher. Cobre genericamente a faixa de todos os
 * widgets do app (do 1x1 ao 4x2), então não depende de min/max por widget.
 */
fun calcularFatorTamanho(
    valorDp: Float,
    min: Float,
    max: Float,
    fatorMin: Float = SIZE_FACTOR_MIN,
    fatorMax: Float = SIZE_FACTOR_MAX
): Float {
    if (max <= min) return 1f
    val t = ((valorDp - min) / (max - min)).coerceIn(0f, 1f)
    return fatorMin + t * (fatorMax - fatorMin)
}

/**
 * Fator de compensação do fontScale do sistema (Configurações > Acessibilidade
 * > Tamanho da fonte / Zoom da tela). Até 1.3x do padrão, o texto acompanha
 * parcialmente (metade do excesso); acima disso, passamos a comprimir a base
 * para abrir espaço para abreviação de conteúdo em vez de deixar cortar.
 */
fun calcularFatorFontScaleSistema(
    fontScale: Float,
    growLimit: Float = FONT_SCALE_GROW_LIMIT,
    shrinkFloor: Float = FONT_SCALE_SHRINK_FLOOR
): Float {
    val fator = when {
        fontScale <= 1f -> 1f - (1f - fontScale) * 0.6f
        fontScale <= 1.3f -> 1f + (fontScale - 1f) * 0.5f
        else -> growLimit - (fontScale - 1.3f) * 0.6f
    }
    return fator.coerceIn(shrinkFloor, growLimit)
}

/**
 * Fator combinado de tamanho: usa o maior entre o fator derivado da largura
 * e o derivado da altura reais do widget, para que um widget alto (ex.
 * redimensionado para 5x2/4x2) preencha o espaço de forma proporcional em vez
 * de deixar sobra vazia — não só um widget largo cresce a fonte.
 */
@Composable
fun widgetSizeFactor(): Float {
    val size = LocalSize.current
    val fatorLargura = calcularFatorTamanho(size.width.value, WIDTH_DP_MIN, WIDTH_DP_MAX)
    val fatorAltura = calcularFatorTamanho(size.height.value, HEIGHT_DP_MIN, HEIGHT_DP_MAX)
    return maxOf(fatorLargura, fatorAltura)
}

@Composable
fun widgetSystemFontFactor(): Float {
    val fontScale = LocalContext.current.resources.configuration.fontScale
    return calcularFatorFontScaleSistema(fontScale)
}

/**
 * Valor efetivo de sp (como Float, já com todos os fatores e clamps
 * aplicados) — exposto separadamente de [widgetSp] para permitir que quem
 * chama estime quantos caracteres cabem no espaço disponível usando o MESMO
 * tamanho de fonte que será de fato renderizado.
 */
@Composable
fun widgetSpValue(base: Int): Float {
    val fator = widgetSizeFactor() * widgetSystemFontFactor()
    val minSp = base * 0.72f
    val maxSp = base * 1.35f
    return (base * fator).coerceIn(minSp, maxSp)
}

/**
 * sp final = base * fatorTamanhoWidget * fatorFontScaleSistema, com clamps
 * absolutos para nunca ficar ilegível nem estourar o card. Mantém a mesma
 * assinatura de 1 argumento já usada em todo o arquivo de widgets, então
 * nenhuma chamada existente precisa mudar — só o cálculo interno.
 */
@Composable
fun widgetSp(base: Int): TextUnit = widgetSpValue(base).roundToInt().sp

/**
 * Equivalente ao [widgetSp], mas para dimensões que não são texto (paddings,
 * alturas de espaçamento, tamanhos de caixa de ícone). Usa o MESMO fator
 * combinado (tamanho do widget + fontScale do sistema) para que todo o
 * "esqueleto" do layout encolha/cresça junto com a fonte — sem isso, quando o
 * usuário diminui a fonte do Android o texto encolhe mas os espaçamentos ao
 * redor continuam do mesmo tamanho, dando a impressão de espaço vazio sobrando.
 * Clamps um pouco mais folgados que os de [widgetSp], já que espaçamento pode
 * encolher mais que texto sem prejudicar legibilidade.
 */
@Composable
fun widgetDp(base: Int): Dp {
    val fator = widgetSizeFactor() * widgetSystemFontFactor()
    val minDp = base * 0.70f
    val maxDp = base * 1.35f
    return (base * fator).coerceIn(minDp, maxDp).dp
}
