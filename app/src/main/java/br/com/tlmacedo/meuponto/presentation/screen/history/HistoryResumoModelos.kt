// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryResumoModelos.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import java.util.Locale

enum class ResumoPeriodoCardItem(val titulo: String) {
    DIAS_UTEIS("Dias úteis"),
    TRABALHADO("Trabalhado"),
    META("Meta"),
    SALDO("Saldo"),
    AUSENCIAS("Ausências"),
    DESCANSO("Descanso"),
    TOLERANCIAS("Tolerâncias"),
    SALDO_INICIAL("Saldo inicial"),
    BANCO_HORAS("Banco de horas")
}

enum class ResumoPeriodoPreset(val titulo: String, val itens: Set<ResumoPeriodoCardItem>) {
    ESSENCIAL(
        "Essencial",
        setOf(
            ResumoPeriodoCardItem.TRABALHADO,
            ResumoPeriodoCardItem.SALDO,
            ResumoPeriodoCardItem.BANCO_HORAS
        )
    ),
    COMPLETO("Completo", ResumoPeriodoCardItem.entries.toSet()),
    FINANCEIRO(
        "Financeiro",
        setOf(
            ResumoPeriodoCardItem.SALDO,
            ResumoPeriodoCardItem.TOLERANCIAS,
            ResumoPeriodoCardItem.SALDO_INICIAL,
            ResumoPeriodoCardItem.BANCO_HORAS
        )
    )
}

/**
 * Resumo consolidado do período para exibição.
 *
 * @updated 7.8.0 - Adicionado diasFuturos e cálculo de dias úteis
 */
data class ResumoPeriodo(
    val totalMinutosTrabalhados: Int = 0,
    val saldoPeriodoMinutos: Int = 0,
    val diasCompletos: Int = 0,
    val diasIncompletos: Int = 0,
    val diasComProblemas: Int = 0,
    val diasUteis: Int = 0,
    val totalHorasUteisMinutos: Int = 0,
    val diasTrabalhados: Int = 0,
    val diasAusenciaTotal: Int = 0,
    val quantidadeFaltas: Int = 0,
    val totalMinutosAusenciaAbonada: Int = 0,
    val totalMinutosAusenciaNaoAbonada: Int = 0,
    val totalMinutosAtestado: Int = 0,
    val totalMinutosFaltaJustificada: Int = 0,
    val totalMinutosDayOff: Int = 0,
    val diasDescansoTotal: Int = 0,
    val quantidadeFerias: Int = 0,
    val quantidadeFeriados: Int = 0,
    val diasFolgasSemanaisTotal: Int = 0,
    val diasDescanso: Int = 0,
    val diasFeriado: Int = 0,
    val diasFerias: Int = 0,
    val diasFolga: Int = 0,
    val diasFolgaDayOff: Int = 0,
    val diasFolgaCompensacao: Int = 0,
    val diasAtestado: Int = 0,
    val diasFaltaJustificada: Int = 0,
    val diasFaltaInjustificada: Int = 0,
    val diasFaltas: Int = 0,
    val diasFeriasFeriadosDescanso: Int = 0,
    val totalMinutosAbonados: Int = 0,
    val totalMinutosTolerancia: Int = 0,
    val totalMinutosDeclaracoesAtestadosFaltas: Int = 0,
    val totalDiasPeriodo: Int = 0,
    val totalAjustesMinutos: Int = 0,
    val quantidadeDeclaracoes: Int = 0,
    val totalMinutosDeclaracoes: Int = 0,
    val quantidadeAtestados: Int = 0,
    val nomesFeriados: List<String> = emptyList(),

    /**
     * Eventos que alteram diretamente o saldo do banco de horas no período.
     *
     * Ex: SALDO_INICIAL, ZERAR_BANCO, MANUAL, CORRECAO, MIGRACAO.
     */
    val eventosSaldo: List<AjusteSaldo> = emptyList(),

    // Previsão de dias futuros
    val diasDescansoFuturo: Int = 0,
    val diasFeriadoFuturo: Int = 0,
    val diasFeriasFuturo: Int = 0,
    val diasFolgaFuturo: Int = 0,
    val diasFuturos: Int = 0
) {
    val totalDiasAusencia: Int
        get() = diasFerias + diasFolga + diasAtestado + diasFaltaJustificada + diasFaltaInjustificada

    val totalMinutosAusenciasTotal: Int
        get() = totalMinutosDeclaracoes + totalMinutosAtestado + totalMinutosFaltaJustificada + totalMinutosDayOff

    val totalDiasDescanso: Int
        get() = diasFerias + diasFeriado + diasDescanso

    val temAusencias: Boolean get() = diasAusenciaTotal > 0
    val temTempoAbonado: Boolean get() = totalMinutosAbonados > 0
    val temToleranciaAplicada: Boolean get() = totalMinutosTolerancia > 0
    val temDeclaracoes: Boolean get() = quantidadeDeclaracoes > 0
    val temAtestados: Boolean get() = quantidadeAtestados > 0
    val temDiasFuturos: Boolean get() = diasFuturos > 0

    /** Total de faltas e atestados formatado */
    val ausenciasDescricao: String
        get() = buildString {
            val parts = mutableListOf<String>()
            if (quantidadeFaltas > 0) parts.add("$quantidadeFaltas Faltas")
            if (quantidadeAtestados > 0) parts.add("$quantidadeAtestados Atestados")
            append(parts.joinToString("/ "))
        }

    /** Descanso (Férias + Feriados) formatado */
    val descansoDescricao: String
        get() = buildString {
            val parts = mutableListOf<String>()
            if (quantidadeFerias > 0) parts.add("$quantidadeFerias Férias")
            if (quantidadeFeriados > 0) parts.add("$quantidadeFeriados Feriado")
            append(parts.joinToString("/ "))
        }

    /** Progresso da meta do período em porcentagem */
    val progressoMeta: Float
        get() = if (totalHorasUteisMinutos > 0) {
            val numerador =
                totalMinutosTrabalhados + (totalMinutosAusenciaAbonada - totalMinutosAusenciaNaoAbonada)
            (numerador.toFloat() / totalHorasUteisMinutos.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val porcentagemMeta: String
        get() = String.format(Locale.forLanguageTag("pt-BR"), "%.2f%%", progressoMeta * 100)

    /** Total de dias de faltas (justificadas + injustificadas) */
    val totalDiasFaltas: Int get() = diasFaltaJustificada + diasFaltaInjustificada

    /** Total de descansos (passado + futuro) */
    val totalDescanso: Int get() = diasDescanso + diasDescansoFuturo

    /** Total de feriados (passado + futuro) */
    val totalFeriados: Int get() = diasFeriado + diasFeriadoFuturo

    /** Total de férias (passado + futuro) */
    val totalFerias: Int get() = diasFerias + diasFeriasFuturo

    /** Total de folgas (passado + futuro, exceto day-off) */
    val totalFolgas: Int get() = diasFolgaCompensacao + diasFolgaFuturo

    /** Indica se há previsão de dias futuros */
    val temPrevisaoFutura: Boolean
        get() = diasDescansoFuturo > 0 || diasFeriadoFuturo > 0 ||
                diasFeriasFuturo > 0 || diasFolgaFuturo > 0
}
