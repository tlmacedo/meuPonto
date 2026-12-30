// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/feriado/TipoFeriado.kt
package br.com.tlmacedo.meuponto.domain.model.feriado

import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia

/**
 * Tipos de feriado disponíveis no sistema.
 *
 * O rótulo mostrado fica fora do domínio: `rotuloRes()` em `core/texto/rotulos/RotulosFeriado.kt` (C-88).
 *
 * @author Thiago
 * @since 3.0.0
 */
enum class TipoFeriado(
    val emoji: String
) {
    /**
     * Feriado nacional - aplicado em todo o país.
     * Ex: Natal, Ano Novo, Independência
     */
    NACIONAL("🇧🇷"),

    /**
     * Feriado estadual - aplicado apenas no estado específico.
     * Ex: Data Magna do estado
     */
    ESTADUAL("🏛️"),

    /**
     * Feriado municipal - aplicado apenas no município específico.
     * Ex: Aniversário da cidade, padroeiro
     */
    MUNICIPAL("🏙️"),

    /**
     * Ponto facultativo - não é feriado oficial, mas pode ser folga.
     * Ex: Carnaval, Quarta-feira de Cinzas
     */
    FACULTATIVO("📋"),

    /**
     * Feriado ponte - dia útil entre feriado e fim de semana.
     * A carga horária é distribuída ao longo do ano.
     */
    PONTE("🌉");

    /**
     * Converte o tipo de feriado para o tipo de dia especial usado nos cálculos.
     */
    fun toTipoDiaEspecial(): TipoAusencia? = when (this) {
        NACIONAL,
        ESTADUAL,
        MUNICIPAL -> TipoAusencia.Feriado.Oficial

        PONTE -> TipoAusencia.Feriado.DiaPonte
        FACULTATIVO -> TipoAusencia.Feriado.Facultativo
    }

    companion object {
        /**
         * Retorna tipos que representam dias de folga efetiva (jornada zerada).
         * Inclui feriados oficiais, pontes e facultativos.
         *
         * Regra: Todos esses tipos zeram a jornada.
         * - Sem registro: saldo = 0, banco inalterado
         * - Com registro: saldo = trabalhado (hora extra)
         */
        fun tiposFeriados(): List<TipoFeriado> = listOf(
            NACIONAL,
            ESTADUAL,
            MUNICIPAL,
            FACULTATIVO,
            PONTE
        )

        /**
         * Retorna tipos que podem ser opcionais dependendo da empresa.
         * @deprecated Use tiposFeriado() - todos os feriados agora zeram jornada
         */
        @Deprecated("Todos os tipos de feriado agora zeram a jornada")
        fun tiposOpcionais(): List<TipoFeriado> = listOf(FACULTATIVO, PONTE)
    }
}
