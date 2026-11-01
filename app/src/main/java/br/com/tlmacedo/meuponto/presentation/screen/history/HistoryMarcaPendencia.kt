// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryMarcaPendencia.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto

/** Status de pendência que pedem ação (acima de INFO): acendem a marca do dia. */
private val STATUS_QUE_MARCAM = setOf(
    StatusDiaPonto.COM_PROBLEMAS,
    StatusDiaPonto.PENDENTE_JUSTIFICATIVA,
    StatusDiaPonto.BLOQUEADO
)

/**
 * Regra única da marca de pendência do dia (ponto na grade, cor da descrição na lista, status no
 * painel e "com pendência" no leitor de tela), decidida pelo dono: acende para saldo negativo ou
 * falta ([InfoDiaHistorico.temProblemas]) **ou** divergência de integridade (pendência do dia com
 * status acima de INFO: batidas ímpares, comprovante ausente, fora da área, interjornada, intervalo,
 * jornada acima de 10h…). Dia futuro nunca acende; pendência justificada vira INFO e não acende.
 *
 * Atenção: o número "Pendências" do cabeçalho do mês conta só saldo negativo e falta (vem do
 * resumo do período); por isso pode ser menor que a quantidade de dias marcados.
 */
fun InfoDiaHistorico.temMarcaDePendencia(): Boolean {
    if (resumoCompleto.isFuturo) return false
    if (temProblemas) return true
    // Mesma pendência que o painel mostra (sem as inconsistências cobertas por abono que completa a jornada).
    return pendenciaHistorico(this)?.status in STATUS_QUE_MARCAM
}
