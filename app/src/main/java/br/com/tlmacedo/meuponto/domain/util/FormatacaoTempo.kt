package br.com.tlmacedo.meuponto.domain.util

import kotlin.math.abs

/**
 * Formatação de minutos no padrão exibido nos cards ("04h 32min").
 * Fica no domínio, sem Android, para o texto compartilhado e o card usarem a MESMA regra
 * e nunca divergirem (CHM-20261110-DED31C20).
 */
fun formatarDuracao(totalMinutos: Int): String {
    // Valor negativo vira 0: o sinal é responsabilidade de formatarSaldoComSinal.
    val positivos = totalMinutos.coerceAtLeast(0)
    val horas = positivos / 60
    val minutos = positivos % 60
    return "${horas.toString().padStart(2, '0')}h ${minutos.toString().padStart(2, '0')}min"
}

/** Saldo com sinal explícito: "+06h 17min", "-03h 40min" ou "00h 00min" quando zero. */
fun formatarSaldoComSinal(minutos: Int): String {
    val sinal = when {
        minutos > 0 -> "+"
        minutos < 0 -> "-"
        else -> ""
    }
    return "$sinal${formatarDuracao(abs(minutos))}"
}
