package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.util.formatarDuracao
import br.com.tlmacedo.meuponto.domain.util.formatarSaldoComSinal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val LOCALE_PT_BR = Locale("pt", "BR")
private val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val FORMATO_MES: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", LOCALE_PT_BR)

/** Título de um dia: data seguida do dia da semana, ex.: "15/10/2026 · Quinta-feira". */
internal fun tituloDia(data: LocalDate): String =
    data.format(FORMATO_DATA) + " · " +
        data.dayOfWeek.getDisplayName(TextStyle.FULL, LOCALE_PT_BR).replaceFirstChar { it.uppercase() }

/** Dia da semana abreviado em caixa alta, sem ponto final: "QUI". */
internal fun diaSemanaAbreviado(data: LocalDate): String =
    data.dayOfWeek.getDisplayName(TextStyle.SHORT, LOCALE_PT_BR).trimEnd('.').uppercase(LOCALE_PT_BR)

/** Título do mês navegado, ex.: "Outubro de 2026". */
internal fun tituloMes(mes: YearMonth): String =
    mes.format(FORMATO_MES).replaceFirstChar { it.uppercase() }

/** Duração sem sinal ("01h 48min"); o sinal, quando importa, usa [textoSaldo]. */
internal fun textoDuracao(minutos: Int): String = formatarDuracao(minutos)

/** Valor com sinal explícito ("+01h 48min", "-00h 10min"); zero sai "00h 00min". */
internal fun textoSaldo(minutos: Int): String = formatarSaldoComSinal(minutos)

/**
 * Efeito do movimento no banco de horas, com sinal ([TipoMovimentoConciliacao.deltaSaldo]):
 * "+01h 48min no banco", "-00h 10min no banco" ou "Sem efeito no banco" (Pago/Pendente).
 */
internal fun textoEfeitoBanco(movimento: ConciliacaoMovimento): String =
    textoEfeitoBanco(movimento.tipo.deltaSaldo(movimento.minutos))

internal fun textoEfeitoBanco(deltaMin: Int): String =
    if (deltaMin == 0) "Sem efeito no banco" else "${textoSaldo(deltaMin)} no banco"

// `when` exaustivo e sem `else`: um valor novo nos enums do domínio quebra a compilação aqui.
internal fun rotulo(categoria: CategoriaHora): String = when (categoria) {
    CategoriaHora.DIURNA -> "Diurna"
    CategoriaHora.NOTURNA -> "Noturna"
    CategoriaHora.TOLERANCIA -> "Tolerância"
}

internal fun rotulo(tipo: TipoMovimentoConciliacao): String = when (tipo) {
    TipoMovimentoConciliacao.PAGO -> "Pago"
    TipoMovimentoConciliacao.RESTITUIDO -> "Restituído"
    TipoMovimentoConciliacao.PENDENTE -> "Pendente"
    TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA -> "Tolerância revertida"
}
