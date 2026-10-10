package br.com.tlmacedo.meuponto.presentation.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Fonte única dos tokens de forma do app. Telas usam `MaterialTheme.shapes`
 * (que lê estes valores); raios fixos fora do tema são barrados por `tools/check_tokens.sh`.
 */
object MeuPontoTokens {
    object Raio {
        val Minimo: Dp = 4.dp
        val Pequeno: Dp = 8.dp
        val Medio: Dp = 12.dp
        val Grande: Dp = 16.dp
        val Card: Dp = 20.dp
        val Folha: Dp = 28.dp
    }

    /** Escala completa de cantos (a pílula é `CircleShape`/50%). */
    val ESCALA_RAIOS: List<Dp> = with(Raio) { listOf(Minimo, Pequeno, Medio, Grande, Card, Folha) }
}
