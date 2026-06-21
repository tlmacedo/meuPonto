// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/PendenciaDia.kt
package br.com.tlmacedo.meuponto.domain.model

import java.time.LocalDate

data class PendenciaDia(
    val data: LocalDate,
    val inconsistencias: List<InconsistenciaDetectada>,
    val quantidadePontos: Int,
    val temJustificativa: Boolean = false,
    val justificativa: String? = null,
    val isHoje: Boolean = false
) {
    val status: StatusDiaPonto
        get() = when {
            /*
             * Uma inconsistência justificada deixa de ser pendência ativa.
             * Ela pode continuar disponível para histórico/edição da
             * justificativa, mas não deve contar como pendente nem exibir
             * "Pendente de justificativa".
             */
            temJustificativa -> StatusDiaPonto.INFO
            inconsistencias.any { it.isBloqueante } -> StatusDiaPonto.BLOQUEADO
            inconsistencias.any { it.isPendente } -> StatusDiaPonto.PENDENTE_JUSTIFICATIVA
            isHoje && quantidadePontos % 2 != 0 -> StatusDiaPonto.EM_ANDAMENTO
            inconsistencias.any { it.isInfo } -> StatusDiaPonto.INFO
            else -> StatusDiaPonto.NORMAL
        }

    val totalBloqueantes: Int
        get() = if (temJustificativa) {
            0
        } else {
            inconsistencias.count { it.isBloqueante }
        }

    val totalPendentes: Int
        get() = if (temJustificativa) {
            0
        } else {
            inconsistencias.count { it.isPendente }
        }

    val totalInformativos: Int
        get() = if (temJustificativa) {
            inconsistencias.size
        } else {
            inconsistencias.count { it.isInfo }
        }

    val temPendencias: Boolean
        get() = inconsistencias.isNotEmpty() && !temJustificativa
}
