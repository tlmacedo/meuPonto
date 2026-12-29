// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/StatusDia.kt
package br.com.tlmacedo.meuponto.domain.model

/**
 * Enum que representa o status de consistência de um dia de trabalho.
 *
 * Utilizado para identificar se os registros de ponto de um dia
 * estão completos, incompletos ou com alguma inconsistência.
 *
 * O rótulo mostrado à pessoa fica em `RotulosSituacaoDia` (`rotuloRes()`), fora do domínio (C-88).
 *
 * @property isConsistente Indica se o status representa um dia válido
 *
 * @author Thiago
 * @since 1.0.0
 */
enum class StatusDia(
    val isConsistente: Boolean
) {
    /** Dia com 4 pontos na sequência correta e dentro da tolerância */
    COMPLETO(true),

    /** Dia com apenas entrada registrada, aguardando demais pontos */
    EM_ANDAMENTO(true),

    /** Dia com 2 pontos válidos (entrada + saída, sem intervalo) */
    COMPLETO_SEM_INTERVALO(true),

    /** Dia com quantidade ímpar de pontos (falta entrada ou saída) */
    INCOMPLETO(false),

    /** Dia com pontos fora da sequência esperada */
    SEQUENCIA_INVALIDA(false),

    /** Dia com mais de 10 pontos registrados */
    EXCESSO_PONTOS(false),

    /** Dia com intervalo menor que o mínimo permitido */
    INTERVALO_INSUFICIENTE(false),

    /** Dia com jornada excedendo o limite máximo */
    JORNADA_EXCEDIDA(false),

    /** Dia sem nenhum registro de ponto */
    SEM_REGISTRO(false);

    companion object {
        /**
         * Retorna todos os status que indicam inconsistência.
         *
         * @return Lista de status inconsistentes
         */
        fun getStatusInconsistentes(): List<StatusDia> {
            return entries.filter { !it.isConsistente }
        }
    }
}
