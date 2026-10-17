package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais.DivergenciaCascata
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import kotlin.math.abs
import kotlin.math.roundToInt

private fun moeda(valor: Double): String =
    MascaraCampo.formatarMoeda(CalculosSalariais.centavosDe(valor))

/** Texto do alerta de cascata, igual no formulário e na lista. */
fun DivergenciaCascata.texto(): String {
    val sinal = if (diferenca < 0) "−" else "+"
    val percentualFormatado = MascaraCampo.formatarPercentual((percentual * 100).roundToInt())
    return "Esperado ${moeda(esperado)} ($percentualFormatado% sobre ${moeda(base)}). " +
        "Gravado ${moeda(gravado)}. Diferença $sinal${moeda(abs(diferenca))}"
}
