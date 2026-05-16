package br.com.tlmacedo.meuponto.util

import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatters {
    private val localePTBR = Locale.forLanguageTag("pt-BR")

    val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    val HORA_COMPLETA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    val DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val DATA_CURTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy")
    val DATA_DIA_MES: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

    val DATA_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    val DATA_HORA_SEGUNDOS: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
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
