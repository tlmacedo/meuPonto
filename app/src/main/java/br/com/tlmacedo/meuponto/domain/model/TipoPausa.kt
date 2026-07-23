// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/TipoPausa.kt
package br.com.tlmacedo.meuponto.domain.model

/**
 * Enum que representa os tipos de pausa permitidos durante a jornada.
 *
 * Documentação técnica: o tipo da pausa é usado tanto para cálculo quanto para
 * linguagem visual da timeline. Tipos como SAIDA_COM_RETORNO, LANCHE e JANTAR
 * não significam que o usuário cadastrou manualmente esses nomes; eles podem
 * representar a pausa posterior que recebeu a tolerância transferida do almoço.
 *
 * @property descricao Descrição amigável do tipo de pausa
 *
 * @author Thiago
 * @since 1.0.0
 */
enum class TipoPausa(
    val descricao: String
) {
    /** Pausa curta para café ou lanche */
    CAFE("Café"),

    /** Pausa principal para almoço ou jantar */
    ALMOCO("Almoço"),

    /** Outras saídas rápidas (ex: banco, farmácia) */
    SAIDA_RAPIDA("Saída rápida"),

    /** Pausa que recebeu o abono transferido do almoço, ocorrida antes das 16h */
    SAIDA_COM_RETORNO("Saída com retorno"),

    /** Pausa que recebeu o abono transferido do almoço, ocorrida entre 16h e 18h */
    LANCHE("Lanche"),

    /** Pausa que recebeu o abono transferido do almoço, ocorrida a partir das 18h */
    JANTAR("Jantar")
}
