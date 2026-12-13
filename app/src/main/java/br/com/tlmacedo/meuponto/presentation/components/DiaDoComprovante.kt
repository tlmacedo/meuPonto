// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/DiaDoComprovante.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DIA_MES = DateTimeFormatter.ofPattern("dd/MM")

/** "09/12"; com o ano quando ele difere do ano de [referencia], para o erro de leitura aparecer. */
internal fun diaMes(data: LocalDate, referencia: LocalDate): String =
    data.format(if (data.year == referencia.year) DIA_MES else DateFormatters.DATA)
