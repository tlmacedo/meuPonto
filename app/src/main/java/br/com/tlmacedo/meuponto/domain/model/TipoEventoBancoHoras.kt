package br.com.tlmacedo.meuponto.domain.model

/**
 * Tipos de evento da timeline do banco de horas.
 *
 * A ideia é separar:
 * - registro de jornada (Ponto)
 * - eventos contábeis/históricos do banco
 */
enum class TipoEventoBancoHoras(
    val descricao: String,
    val resetaAcumulado: Boolean
) {
    ZERAMENTO_CICLO(
        descricao = "Zeramento de ciclo",
        resetaAcumulado = true
    ),
    AJUSTE_MANUAL(
        descricao = "Ajuste manual",
        resetaAcumulado = false
    ),
    IMPORTACAO(
        descricao = "Importação",
        resetaAcumulado = false
    ),
    CORRECAO(
        descricao = "Correção",
        resetaAcumulado = false
    );

    companion object {
        fun fromString(value: String): TipoEventoBancoHoras =
            entries.firstOrNull { it.name == value } ?: AJUSTE_MANUAL
    }
}
