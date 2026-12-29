// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/TipoFechamento.kt
package br.com.tlmacedo.meuponto.domain.model

/**
 * Tipo de fechamento de período para banco de horas.
 *
 * @author Thiago
 * @since 2.0.0
 * @updated 3.0.0 - Adicionado CICLO_BANCO_AUTOMATICO
 *
 * O rótulo de cada tipo fica nos recursos (`rotuloRes()` em `core/texto/rotulos/RotulosBancoHoras.kt`, C-88).
 */
enum class TipoFechamento(val automatico: Boolean) {
    /** Fechamento semanal */
    SEMANAL(automatico = false),

    /** Fechamento mensal (folha de pagamento/RH) */
    MENSAL(automatico = false),

    /** Fechamento do período de banco de horas (manual) */
    BANCO_HORAS(automatico = false),

    /** Fechamento automático de ciclo do banco de horas */
    CICLO_BANCO_AUTOMATICO(automatico = true);

    companion object {
        fun fromString(value: String): TipoFechamento =
            entries.find { it.name == value } ?: BANCO_HORAS
    }
}
