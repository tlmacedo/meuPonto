package br.com.tlmacedo.meuponto.domain.model

/**
 * Representa o estado consolidado de um dia de registros de ponto.
 *
 * Mapeamento de regras:
 * - Sem problemas -> NORMAL
 * - Dia atual com ponto aberto -> EM_ANDAMENTO
 * - Somente INFO -> INFO
 * - Tem PENDENTE_JUSTIFICATIVA -> PENDENTE_JUSTIFICATIVA
 * - Tem BLOQUEANTE -> BLOQUEADO
 *
 * O rótulo não fica no domínio (C-88): a tela usa `rotuloRes()`.
 *
 * @author Thiago
 * @since 14.0.0
 */
enum class StatusDiaPonto {
    NORMAL,
    EM_ANDAMENTO,
    INFO,
    COM_PROBLEMAS, // Reservado para inconsistências genéricas
    PENDENTE_JUSTIFICATIVA,
    BLOQUEADO
}
