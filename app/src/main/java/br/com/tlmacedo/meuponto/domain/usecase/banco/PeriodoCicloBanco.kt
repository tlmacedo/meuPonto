package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import java.time.LocalDate

/** Intervalo (inclusivo) de um ciclo do banco de horas. */
data class PeriodoCicloBanco(
    val dataInicio: LocalDate,
    val dataFim: LocalDate
)

/**
 * Calcula o ciclo do banco de horas que contém [dataReferencia].
 *
 * Parte de [VersaoJornada.dataInicioCicloBancoAtual] e anda para trás ou para a frente pelo
 * período do banco (anos, meses, semanas, dias, nessa prioridade) até conter a data,
 * sintetizando ciclos retroativos ou futuros. Devolve null se o banco não está ativo
 * ou se não há data de início do ciclo atual.
 */
fun periodoDoCicloBanco(dataReferencia: LocalDate, versao: VersaoJornada): PeriodoCicloBanco? {
    if (!versao.temBancoHoras) return null
    var inicio = versao.dataInicioCicloBancoAtual ?: return null

    fun proximoInicio(data: LocalDate): LocalDate = when {
        versao.periodoBancoAnos > 0 -> data.plusYears(versao.periodoBancoAnos.toLong())
        versao.periodoBancoMeses > 0 -> data.plusMonths(versao.periodoBancoMeses.toLong())
        versao.periodoBancoSemanas > 0 -> data.plusWeeks(versao.periodoBancoSemanas.toLong())
        versao.periodoBancoDias > 0 -> data.plusDays(versao.periodoBancoDias.toLong())
        else -> data.plusMonths(1)
    }

    fun inicioAnterior(data: LocalDate): LocalDate = when {
        versao.periodoBancoAnos > 0 -> data.minusYears(versao.periodoBancoAnos.toLong())
        versao.periodoBancoMeses > 0 -> data.minusMonths(versao.periodoBancoMeses.toLong())
        versao.periodoBancoSemanas > 0 -> data.minusWeeks(versao.periodoBancoSemanas.toLong())
        versao.periodoBancoDias > 0 -> data.minusDays(versao.periodoBancoDias.toLong())
        else -> data.minusMonths(1)
    }

    var fim = proximoInicio(inicio).minusDays(1)

    while (dataReferencia.isBefore(inicio)) {
        inicio = inicioAnterior(inicio)
        fim = proximoInicio(inicio).minusDays(1)
    }

    while (dataReferencia.isAfter(fim)) {
        inicio = proximoInicio(inicio)
        fim = proximoInicio(inicio).minusDays(1)
    }

    return PeriodoCicloBanco(dataInicio = inicio, dataFim = fim)
}
