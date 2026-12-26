// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosFormatacao.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.ui.graphics.vector.ImageVector
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import br.com.tlmacedo.meuponto.R
import androidx.annotation.StringRes

fun TipoGraficoUi.icon(): ImageVector {
    return when (this) {
        // Um ícone por tipo, sem repetidos (C-80): entrada/saída para o primeiro/último ponto.
        TipoGraficoUi.PRIMEIRO_PONTO -> IconesApp.Entrada
        TipoGraficoUi.ULTIMO_PONTO -> IconesApp.Saida
        TipoGraficoUi.TRABALHADO_NO_DIA -> IconesApp.Graficos
        TipoGraficoUi.SALDO_DO_DIA -> IconesApp.GraficoLinha
        TipoGraficoUi.BANCO_DE_HORAS -> IconesApp.BancoHoras
    }
}

fun LocalDate.formatarDataCurta(): String {
    return format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")))
}

fun formatarValorGrafico(
    tipo: TipoGraficoUi,
    minutos: Int
): String {
    return when (tipo) {
        TipoGraficoUi.PRIMEIRO_PONTO,
        TipoGraficoUi.ULTIMO_PONTO -> minutosParaHoraRelogio(minutos)

        TipoGraficoUi.TRABALHADO_NO_DIA -> minutosParaDuracao(minutos)

        TipoGraficoUi.SALDO_DO_DIA,
        TipoGraficoUi.BANCO_DE_HORAS -> minutosParaSaldo(minutos)
    }
}

@StringRes
internal fun eixoYDescricao(tipo: TipoGraficoUi): Int {
    return when (tipo) {
        TipoGraficoUi.PRIMEIRO_PONTO -> R.string.graf_eixo_primeiro_ponto
        TipoGraficoUi.ULTIMO_PONTO -> R.string.graf_eixo_ultimo_ponto
        TipoGraficoUi.TRABALHADO_NO_DIA -> R.string.graf_eixo_trabalhado
        TipoGraficoUi.SALDO_DO_DIA -> R.string.graf_eixo_saldo_dia
        TipoGraficoUi.BANCO_DE_HORAS -> R.string.graf_eixo_banco
    }
}

private fun minutosParaHoraRelogio(minutos: Int): String {
    val total = minutos.coerceIn(0, 24 * 60 - 1)
    val h = total / 60
    val m = total % 60
    return "%02d:%02d".format(h, m)
}

internal fun minutosParaDuracao(minutos: Int): String {
    val sinal = if (minutos < 0) "-" else ""
    val absValue = abs(minutos)
    return "$sinal%02dh %02dm".format(absValue / 60, absValue % 60)
}

internal fun minutosParaSaldo(minutos: Int): String {
    val sinal = if (minutos >= 0) "+" else "-"
    val absValue = abs(minutos)
    return "$sinal %02dh %02dm".format(absValue / 60, absValue % 60)
}
