// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ocr/ExtrairDataComprovante.kt
package br.com.tlmacedo.meuponto.domain.usecase.ocr

import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FORMATOS = listOf(
    Regex("\\b\\d{2}/\\d{2}/\\d{4}\\b") to DateFormatters.DATA,
    Regex("\\b\\d{2}-\\d{2}-\\d{4}\\b") to DateTimeFormatter.ofPattern("dd-MM-yyyy"),
    Regex("\\b\\d{2}/\\d{2}/\\d{2}\\b") to DateFormatters.DATA_CURTA_ANO_2D
)

/**
 * C-60: data lida no texto de um comprovante. Prefere uma data que já passou (até 5 anos);
 * se só houver data futura, devolve-a para o app recusar e avisar. Quem decide o que fazer
 * com a data é a tela, sempre com confirmação quando ela difere do dia aberto.
 */
fun extrairDataComprovante(texto: String, hoje: LocalDate): LocalDate? {
    val datas = FORMATOS.flatMap { (padrao, formato) ->
        padrao.findAll(texto).mapNotNull { runCatching { LocalDate.parse(it.value, formato) }.getOrNull() }
    }.filter { !it.isBefore(hoje.minusYears(5)) }
    return datas.firstOrNull { !it.isAfter(hoje) } ?: datas.firstOrNull { !it.isAfter(hoje.plusYears(1)) }
}
