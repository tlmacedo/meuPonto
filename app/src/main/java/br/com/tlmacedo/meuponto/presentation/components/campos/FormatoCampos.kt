package br.com.tlmacedo.meuponto.presentation.components.campos

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Formatação dos valores exibidos pela família de campos padrão (C-87). Funções puras: recebem o [Locale] e não
 * dependem do aparelho, para serem testadas na JVM.
 *
 * Regra do dono: pt-BR sempre com "/" (`dd/MM/yyyy`) e en-US sempre com "-" (`MM-dd-yyyy`), para o idioma ficar
 * claro só de olhar. Idioma sem suporte cai em pt-BR.
 */
object FormatoCampos {

    private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

    private val dataPtBr: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)
    private val dataEnUs: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US)
    private val horaPtBr: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", PT_BR)
    private val horaEnUs: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

    /** Separador entre início e fim de um período. */
    const val SEPARADOR_PERIODO = " – "

    /** Só o inglês tem formato próprio; qualquer outro idioma usa o do pt-BR. */
    fun ehEnUs(locale: Locale): Boolean = locale.language.equals("en", ignoreCase = true)

    /** Idioma efetivo dos campos: en-US ou pt-BR. */
    fun idiomaEfetivo(locale: Locale): Locale = if (ehEnUs(locale)) Locale.US else PT_BR

    fun formatarData(data: LocalDate, locale: Locale): String =
        data.format(if (ehEnUs(locale)) dataEnUs else dataPtBr)

    fun formatarHora(hora: LocalTime, locale: Locale): String =
        hora.format(if (ehEnUs(locale)) horaEnUs else horaPtBr)

    /** Segundos como `52min 30s` (omite a parte zerada; zero vira `0min`). */
    fun formatarMinutosSegundos(totalSegundos: Int): String {
        val min = totalSegundos / 60
        val seg = totalSegundos % 60
        return when {
            min > 0 && seg > 0 -> "${min}min ${seg}s"
            seg > 0 -> "${seg}s"
            else -> "${min}min"
        }
    }

    /** Duração em minutos: `8h 12min`, `8h`, `45min`. */
    fun formatarDuracao(totalMinutos: Long): String {
        val horas = totalMinutos / 60
        val minutos = totalMinutos % 60
        return when {
            horas > 0 && minutos > 0 -> "${horas}h ${minutos}min"
            horas > 0 -> "${horas}h"
            else -> "${minutos}min"
        }
    }

    fun formatarPeriodo(inicio: LocalDate, fim: LocalDate, locale: Locale): String =
        formatarData(inicio, locale) + SEPARADOR_PERIODO + formatarData(fim, locale)

    /** Regras de semana do idioma (primeiro dia e numeração). pt-BR e en-US começam no domingo. */
    fun regrasDaSemana(locale: Locale): WeekFields = WeekFields.of(idiomaEfetivo(locale))

    fun primeiroDiaDaSemana(locale: Locale): DayOfWeek = regrasDaSemana(locale).firstDayOfWeek

    /** Número da semana da [data] pelas regras do idioma. */
    fun numeroDaSemana(data: LocalDate, locale: Locale): Int =
        data.get(regrasDaSemana(locale).weekOfWeekBasedYear())

    /** Rótulo da semana: sempre "W" mais dois dígitos, em qualquer idioma (`W09`, `W10`). */
    fun rotuloDaSemana(data: LocalDate, locale: Locale): String =
        "W" + numeroDaSemana(data, locale).toString().padStart(2, '0')

    /** Dias da semana na ordem do idioma, começando pelo primeiro dia. */
    fun diasDaSemana(locale: Locale): List<DayOfWeek> {
        val primeiro = primeiroDiaDaSemana(locale)
        return List(7) { primeiro.plus(it.toLong()) }
    }

    /** Inicial do dia da semana (`D`, `S`, `T`...). */
    fun inicialDoDia(dia: DayOfWeek, locale: Locale): String =
        dia.getDisplayName(TextStyle.NARROW, idiomaEfetivo(locale))
}
