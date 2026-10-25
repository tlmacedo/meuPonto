// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryVisaoInicial.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.presentation.theme.FONT_SCALE_MUITO_GRANDE

/** Largura (dp) abaixo da qual o calendário não cabe e o Histórico cai para a Lista. */
const val LARGURA_MINIMA_CALENDARIO_DP = 360

/**
 * Indica se o Histórico deve mostrar a Lista mesmo que a preferência seja Calendário:
 * fonte muito grande ou tela estreita. É uma queda automática de apresentação e NÃO altera
 * a preferência salva.
 */
fun deveForcarLista(fontScale: Float, larguraDp: Int): Boolean =
    fontScale >= FONT_SCALE_MUITO_GRANDE || larguraDp < LARGURA_MINIMA_CALENDARIO_DP
