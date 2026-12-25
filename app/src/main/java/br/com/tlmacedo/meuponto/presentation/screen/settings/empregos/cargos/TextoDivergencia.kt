package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import android.content.res.Resources
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais.DivergenciaCascata
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import kotlin.math.abs
import kotlin.math.roundToInt
import br.com.tlmacedo.meuponto.R

private fun moeda(valor: Double): String =
    MascaraCampo.formatarMoeda(CalculosSalariais.centavosDe(valor))

/** Texto do alerta de cascata, igual no formulário e na lista. */
fun DivergenciaCascata.texto(resources: Resources): String {
    val sinal = if (diferenca < 0) "−" else "+"
    val percentualFormatado = MascaraCampo.formatarPercentual((percentual * 100).roundToInt())
    return resources.getString(
        R.string.config_esperado_sobre_gravado_diferenca,
        moeda(esperado),
        percentualFormatado,
        moeda(base),
        moeda(gravado),
        sinal,
        moeda(abs(diferenca)),
    )
}
