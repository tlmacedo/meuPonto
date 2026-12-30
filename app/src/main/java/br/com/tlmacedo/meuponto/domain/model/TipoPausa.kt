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
 * O nome mostrado de cada pausa fica nos recursos da linha do tempo (`tituloDaPausa`), não no domínio (C-88).
 *
 * @author Thiago
 * @since 1.0.0
 */
enum class TipoPausa {
    /** Pausa curta para café ou lanche */
    CAFE,

    /** Pausa principal para almoço ou jantar */
    ALMOCO,

    /** Outras saídas rápidas (ex: banco, farmácia) */
    SAIDA_RAPIDA,

    /** Pausa que recebeu o abono transferido do almoço, ocorrida antes das 16h */
    SAIDA_COM_RETORNO,

    /** Pausa que recebeu o abono transferido do almoço, ocorrida entre 16h e 18h */
    LANCHE,

    /** Pausa que recebeu o abono transferido do almoço, ocorrida a partir das 18h */
    JANTAR
}
