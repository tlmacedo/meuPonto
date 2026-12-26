// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/RotuloData.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import br.com.tlmacedo.meuponto.R
import android.content.res.Resources
import br.com.tlmacedo.meuponto.presentation.util.lista

/** Espaço que não quebra linha: com fonte grande a data só quebra entre o nome e o resto. */
private const val COLADO = " "

/** Data do cabeçalho da Home em uma linha (C-57) e a versão por extenso para o leitor de tela. */
internal data class RotuloData(
    val nome: String,
    val separador: String,
    val complemento: String,
    val porExtenso: String,
) {
    val texto: String get() = "$nome$separador $complemento"
}

internal fun rotuloData(res: Resources, data: LocalDate, hoje: LocalDate): RotuloData {
    val apelido = when (data) {
        hoje -> res.getString(R.string.home_hoje)
        hoje.minusDays(1) -> res.getString(R.string.home_ontem)
        hoje.plusDays(1) -> res.getString(R.string.home_amanha)
        else -> null
    }
    // Abreviações fixas: o padrão "EEE"/"MMM" varia entre aparelhos (com e sem ponto).
    val diaSemana = res.lista(R.array.home_dias_abreviados)[data.dayOfWeek.value - 1]
    val ano = if (data.year != hoje.year) "$COLADO${data.year}" else ""
    val diaMes = "${data.dayOfMonth}$COLADO${res.lista(R.array.home_meses_abreviados)[data.monthValue - 1]}$ano"
    val extenso = data.format(DateFormatters.DATA_COMPLETA)
    return RotuloData(
        nome = apelido ?: diaSemana.replaceFirstChar { it.uppercase() },
        separador = if (apelido != null) "$COLADO·" else ",",
        complemento = if (apelido != null) "$diaSemana,$COLADO$diaMes" else diaMes,
        porExtenso = if (apelido != null) "$apelido, $extenso"
        else extenso.replaceFirstChar { it.uppercase() },
    )
}
