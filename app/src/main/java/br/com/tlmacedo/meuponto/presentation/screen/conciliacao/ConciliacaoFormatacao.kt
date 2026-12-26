package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.annotation.StringRes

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
@Composable
internal fun textoEfeitoBanco(movimento: ConciliacaoMovimento): String =
    textoEfeitoBanco(movimento.tipo.deltaSaldo(movimento.minutos))

@Composable
internal fun textoEfeitoBanco(deltaMin: Int): String =
    if (deltaMin == 0) stringResource(R.string.conc_sem_efeito)
    else stringResource(R.string.conc_efeito_banco, textoSaldo(deltaMin))

// `when` exaustivo e sem `else`: um valor novo nos enums do domínio quebra a compilação aqui.
@StringRes
internal fun rotuloRes(categoria: CategoriaHora): Int = when (categoria) {
    CategoriaHora.DIURNA -> R.string.conc_categoria_diurna
    CategoriaHora.NOTURNA -> R.string.conc_categoria_noturna
    CategoriaHora.TOLERANCIA -> R.string.conc_categoria_tolerancia
}

@StringRes
internal fun rotuloRes(tipo: TipoMovimentoConciliacao): Int = when (tipo) {
    TipoMovimentoConciliacao.PAGO -> R.string.conc_tipo_pago
    TipoMovimentoConciliacao.RESTITUIDO -> R.string.conc_tipo_restituido
    TipoMovimentoConciliacao.PENDENTE -> R.string.conc_tipo_pendente
    TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA -> R.string.conc_tipo_tolerancia_revertida
}
