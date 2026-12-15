// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/RotuloData.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate

/** Espaço que não quebra linha: com fonte grande a data só quebra entre o nome e o resto. */
private const val COLADO = " "

// Abreviações fixas: o padrão "EEE"/"MMM" varia entre aparelhos (com e sem ponto).
private val DIAS = listOf("seg", "ter", "qua", "qui", "sex", "sáb", "dom")
private val MESES =
    listOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

/** Data do cabeçalho da Home em uma linha (C-57) e a versão por extenso para o leitor de tela. */
internal data class RotuloData(
    val nome: String,
    val separador: String,
    val complemento: String,
    val porExtenso: String,
) {
    val texto: String get() = "$nome$separador $complemento"
}

internal fun rotuloData(data: LocalDate, hoje: LocalDate): RotuloData {
    val apelido = when (data) {
        hoje -> "Hoje"
        hoje.minusDays(1) -> "Ontem"
        hoje.plusDays(1) -> "Amanhã"
        else -> null
    }
    val diaSemana = DIAS[data.dayOfWeek.value - 1]
    val ano = if (data.year != hoje.year) "$COLADO${data.year}" else ""
    val diaMes = "${data.dayOfMonth}$COLADO${MESES[data.monthValue - 1]}$ano"
    val extenso = data.format(DateFormatters.DATA_COMPLETA)
    return RotuloData(
        nome = apelido ?: diaSemana.replaceFirstChar { it.uppercase() },
        separador = if (apelido != null) "$COLADO·" else ",",
        complemento = if (apelido != null) "$diaSemana,$COLADO$diaMes" else diaMes,
        porExtenso = if (apelido != null) "$apelido, $extenso"
        else extenso.replaceFirstChar { it.uppercase() },
    )
}
