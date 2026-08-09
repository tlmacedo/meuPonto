// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetScale.kt
package br.com.tlmacedo.meuponto.presentation.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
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

/**
 * Largura/altura de referência usadas só pela prévia da tela de
 * configuração (`WidgetConfigActivity`), que não tem acesso ao `LocalSize`
 * real do Glance — aproxima o tamanho padrão do widget "Resumo do dia".
 */
private const val PREVIEW_WIDTH_DP = 320f
private const val PREVIEW_HEIGHT_DP = 140f

/**
 * Ajuste manual de fonte por instância de widget (botões +/- na tela de
 * configuração), somado como offset simples em cima do cálculo automático de
 * [widgetSpValue]. Cada widget configurável fornece o valor lido do
 * DataStore via `CompositionLocalProvider` no topo do seu `provideContent`;
 * o padrão 0 cobre widgets sem tela de configuração.
 */
val LocalWidgetFontAjuste = compositionLocalOf { 0 }

/**
 * Faixas de tamanho do `TextView` nativo com autosize (`android:autoSizeTextType`)
 * usado para os valores dos cards do "Resumo do dia" — não dá pra ajustar o
 * autosize fino em tempo real via `RemoteViews`, então o ajuste de fonte
 * (-4 a +8) é mapeado nessas 5 faixas discretas, cada uma com seu próprio
 * layout XML de min/max sp.
 */
enum class FaixaAutosizeValor(val minSp: Int, val maxSp: Int, val boxHeightDp: Int) {
    MINUSCULA(6, 11, 18),
    PEQUENA(7, 14, 22),
    MEDIA(9, 18, 26),
    GRANDE(12, 22, 32),
    EXTRA_GRANDE(15, 26, 38)
}

fun faixaAutosizeValor(ajusteFonte: Int): FaixaAutosizeValor = when {
    ajusteFonte <= -3 -> FaixaAutosizeValor.MINUSCULA
    ajusteFonte <= -1 -> FaixaAutosizeValor.PEQUENA
    ajusteFonte <= 2 -> FaixaAutosizeValor.MEDIA
    ajusteFonte <= 5 -> FaixaAutosizeValor.GRANDE
    else -> FaixaAutosizeValor.EXTRA_GRANDE
}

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
    val ajuste = LocalWidgetFontAjuste.current
    return ((base * fator).coerceIn(minSp, maxSp) + ajuste).coerceAtLeast(6f)
}

/**
 * Fator combinado (tamanho do widget + fontScale do sistema) para uma
 * largura/altura de referência fixas — usado só pela prévia da tela de
 * configuração, que não roda dentro de um `GlanceAppWidget` e por isso não
 * tem `LocalSize` real para medir.
 */
fun calcularFatorPreviewFonte(fontScale: Float): Float {
    val fatorLargura = calcularFatorTamanho(PREVIEW_WIDTH_DP, WIDTH_DP_MIN, WIDTH_DP_MAX)
    val fatorAltura = calcularFatorTamanho(PREVIEW_HEIGHT_DP, HEIGHT_DP_MIN, HEIGHT_DP_MAX)
    val fatorTamanho = maxOf(fatorLargura, fatorAltura)
    return fatorTamanho * calcularFatorFontScaleSistema(fontScale)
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
