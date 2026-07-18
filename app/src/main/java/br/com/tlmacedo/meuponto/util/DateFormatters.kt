// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/DateFormatters.kt
package br.com.tlmacedo.meuponto.util

import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formatadores de data/hora reutilizáveis como singletons.
 *
 * Usar este objeto evita a criação repetida de instâncias de DateTimeFormatter
 * (que, embora thread-safe, são desnecessariamente realocadas quando criadas inline).
 *
 * Para formatos que exigem locale pt-BR (nomes de mês/dia), a localização está
 * embutida nas constantes correspondentes.
 */
object DateFormatters {
    private val localeBR = Locale.forLanguageTag("pt-BR")

    /** dd/MM/yyyy — ex: 12/02/2026 */
    val DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    /** HH:mm — ex: 08:30 */
    val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /** dd/MM/yyyy HH:mm:ss — ex: 12/02/2026 08:30:45 */
    val DATA_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")

    /** MMMM 'de' yyyy em pt-BR — ex: Fevereiro de 2026 */
    val MES_ANO: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", localeBR)

    /** dd/MM — ex: 12/02 */
    val DATA_CURTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

    /** dd/MM/yy — ex: 12/02/26 */
    val DATA_CURTA_ANO_2D: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy")

    /** HH:mm:ss — ex: 08:30:45 */
    val HORA_COMPLETA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    /** EEEE, dd 'de' MMMM 'de' yyyy em pt-BR — ex: Quinta-feira, 12 de Fevereiro de 2026 */
    val DATA_COMPLETA: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM 'de' yyyy", localeBR)

    /** yyyyMMdd_HHmmss — para nomes de arquivo — ex: 20260212_083045 */
    val ARQUIVO: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

    object DateFormatters {
        private val localePTBR = Locale.forLanguageTag("pt-BR")

        val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        val HORA_COMPLETA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

        val DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val DATA_CURTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy")
        val DATA_DIA_MES: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

        val DATA_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
        val DATA_HORA_SEGUNDOS: DateTimeFormatter =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
        val DATA_HORA_ARQUIVO: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")
        val DATA_HORA_SEGUNDOS_ARQUIVO: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
        val DATA_HORA_MILIS_ARQUIVO: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS")

        val MES_ANO: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", localePTBR)
        val MES_ANO_ABREV: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM/yyyy", localePTBR)

        val DIA_SEMANA: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", localePTBR)
        val DIA_SEMANA_ABREV: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", localePTBR)

        val DATA_EXTENSO: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM 'de' yyyy", localePTBR)
        val DATA_COMPLETA: DateTimeFormatter =
            DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy", localePTBR)
        val DATA_MES_EXTENSO: DateTimeFormatter =
            DateTimeFormatter.ofPattern("dd 'de' MMMM", localePTBR)
    }
}
