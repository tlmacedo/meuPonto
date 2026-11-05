// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarDiaContraste.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import kotlin.math.pow

/** Contraste mínimo WCAG AA para texto pequeno. */
internal const val CONTRASTE_MINIMO_TEXTO = 4.5f

/** Contraste-alvo do rótulo e da descrição de categoria na célula (AAA; o mínimo exigido é 4,5:1). */
internal const val CONTRASTE_ALVO_ROTULO = 7f

/** Luminância relativa WCAG de uma cor opaca. */
internal fun luminanciaWcag(cor: Color): Float {
    fun canal(v: Float): Float = if (v <= 0.03928f) v / 12.92f else ((v + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    return 0.2126f * canal(cor.red) + 0.7152f * canal(cor.green) + 0.0722f * canal(cor.blue)
}

/** Razão de contraste WCAG (1 a 21) entre duas cores; a de cima é composta sobre [fundo] se tiver alfa. */
internal fun razaoContraste(texto: Color, fundo: Color): Float {
    val t = luminanciaWcag(texto.compositeOver(fundo))
    val f = luminanciaWcag(fundo)
    return (maxOf(t, f) + 0.05f) / (minOf(t, f) + 0.05f)
}

/**
 * Cor de TEXTO para uma categoria: parte da cor da categoria e a aproxima de [destino] (onSurface) em passos
 * de 5% até atingir [minimo] sobre [fundo] e, se preciso, segue até branco/preto. O tint e a borda continuam na cor pura; só o texto escurece/clareia.
 */
internal fun corTextoLegivel(
    cor: Color,
    fundo: Color,
    destino: Color,
    minimo: Float = CONTRASTE_MINIMO_TEXTO
): Color {
    // Primeiro rumo ao destino (onSurface); se nem ele atingir o contraste, segue até o extremo (branco ou preto).
    val extremo = if (luminanciaWcag(destino) > 0.5f) Color.White else Color.Black
    for (passo in 0..20) {
        val candidata = lerp(cor, destino, passo / 20f)
        if (razaoContraste(candidata, fundo) >= minimo) return candidata
    }
    for (passo in 1..20) {
        val candidata = lerp(destino, extremo, passo / 20f)
        if (razaoContraste(candidata, fundo) >= minimo) return candidata
    }
    return extremo
}
