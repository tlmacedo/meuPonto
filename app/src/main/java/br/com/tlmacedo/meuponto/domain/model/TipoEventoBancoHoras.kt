package br.com.tlmacedo.meuponto.domain.model

/**
 * Tipos de evento da timeline do banco de horas.
 *
 * A ideia é separar:
 * - registro de jornada (Ponto)
 * - eventos contábeis/históricos do banco
 *
 * O rótulo de cada tipo fica nos recursos (`rotuloRes()` em `core/texto/rotulos/RotulosBancoHoras.kt`, C-88).
 */
enum class TipoEventoBancoHoras(
    val resetaAcumulado: Boolean
) {
    ZERAMENTO_CICLO(
        resetaAcumulado = true
    ),
    AJUSTE_MANUAL(
        resetaAcumulado = false
    ),
    IMPORTACAO(
        resetaAcumulado = false
    ),
    CORRECAO(
        resetaAcumulado = false
    );

    companion object {
        fun fromString(value: String): TipoEventoBancoHoras =
            entries.firstOrNull { it.name == value } ?: AJUSTE_MANUAL
    }
}
