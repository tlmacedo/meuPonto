// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/ModoLimiteExcedente.kt
package br.com.tlmacedo.meuponto.domain.model

/**
 * Modo de aplicação do teto diário de horas que vão ao banco (chamado CHM-20261130-3F748AF8).
 *
 * HIPÓTESE NÃO CONFIRMADA: a regra "por categoria" (diurna e noturna com limites
 * independentes) ainda não foi confirmada pelo dono; o padrão é [GLOBAL], que
 * equivale ao teto único de hoje.
 */
enum class ModoLimiteExcedente {
    /** Um único teto sobre o total convertido do dia (padrão). */
    GLOBAL,

    /** Cada categoria (diurna e noturna) tem o próprio limite: teto − carga. */
    POR_CATEGORIA
}
