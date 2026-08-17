// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/EstiloResumoDia.kt
package br.com.tlmacedo.meuponto.presentation.components

/**
 * Estilo visual usado para renderizar o card "Resumo do Dia" na Home.
 *
 * Puramente de apresentação: não afeta nenhum cálculo de jornada/banco de horas,
 * apenas quanto de detalhe é exibido no [ResumoCard] (métricas + cabeçalho).
 */
enum class EstiloResumoDia(val key: String) {
    EXPANDIDO(key = "expandido"),
    COMPACTO(key = "compacto"),
    MINIMIZADO(key = "minimizado");

    /** Próximo estilo no ciclo Expandido -> Compacto -> Minimizado -> Expandido. */
    fun proximo(): EstiloResumoDia = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromKey(key: String?): EstiloResumoDia =
            entries.firstOrNull { it.key == key } ?: EXPANDIDO
    }
}
