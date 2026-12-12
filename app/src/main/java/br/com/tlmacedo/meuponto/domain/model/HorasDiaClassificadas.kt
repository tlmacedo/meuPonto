// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/HorasDiaClassificadas.kt
package br.com.tlmacedo.meuponto.domain.model

/**
 * Resultado da classificação das horas de um dia (chamado CHM-20261130-3F748AF8).
 *
 * Todos os valores em minutos. "Convertido" aplica a hora noturna reduzida. A regra
 * por categoria é hipótese não confirmada (padrão GLOBAL).
 *
 * Unidade dos campos por modo:
 * - GLOBAL: normaisMin, extraDiurnaMin, extraNoturnaConvertidaMin, banco* e retido* usam
 *   minutos FÍSICOS (sem conversão noturna, como o app de hoje); só noturnoConvertidoMin e
 *   trabalhadoConvertidoMin são informativos. extraNoturnaConvertidaMin carrega, nesse modo,
 *   minutos noturnos físicos.
 * - POR_CATEGORIA: os mesmos campos usam minutos CONVERTIDOS (hora noturna reduzida).
 */
data class HorasDiaClassificadas(
    val trabalhadoFisicoMin: Int,
    val trabalhadoConvertidoMin: Int,
    val noturnoFisicoMin: Int,
    val noturnoConvertidoMin: Int,
    val normaisMin: Int,
    val extraDiurnaMin: Int,
    val extraNoturnaConvertidaMin: Int,
    val bancoDiurnoMin: Int,
    val bancoNoturnoMin: Int,
    val retidoDiurnoMin: Int,
    val retidoNoturnoMin: Int
) {
    /** Minutos que entram no saldo: normais + extras que foram ao banco. */
    val trabalhadoParaSaldoMin: Int
        get() = normaisMin + bancoDiurnoMin + bancoNoturnoMin

    /** Minutos retidos (acima do limite), somando diurno e noturno. */
    val retidoMin: Int
        get() = retidoDiurnoMin + retidoNoturnoMin
}
