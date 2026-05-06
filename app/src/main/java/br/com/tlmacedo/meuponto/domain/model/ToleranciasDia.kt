// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/ToleranciasDia.kt
package br.com.tlmacedo.meuponto.domain.model

/**
 * Modelo que representa as tolerâncias efetivas para um dia específico.
 *
 * Fase 1.3A:
 * - A tolerância de intervalo passa a ser governada pela VersaoJornada.
 * - HorarioDiaSemana mantém campos legados temporariamente apenas por compatibilidade
 *   com Room/migrations antigas.
 *
 * @property intervaloMaisMinutos Tolerância para mais no retorno do intervalo.
 */
data class ToleranciasDia(
    val intervaloMaisMinutos: Int
) {
    companion object {
        /** Tolerância de entrada padrão fixa. */
        const val TOLERANCIA_ENTRADA_PADRAO = 10

        /**
         * Cria ToleranciasDia usando a versão de jornada como fonte de verdade.
         *
         * O parâmetro horarioDia é mantido para compatibilidade da assinatura,
         * mas não deve governar regra global de tolerância de intervalo.
         */
        fun criar(
            versaoJornada: VersaoJornada?,
            horarioDia: HorarioDiaSemana?
        ): ToleranciasDia {
            return ToleranciasDia(
                intervaloMaisMinutos = versaoJornada?.toleranciaIntervaloMaisMinutos ?: 0
            )
        }

        /**
         * Overload legado.
         *
         * Não usa mais HorarioDiaSemana.toleranciaIntervaloMaisMinutos para evitar
         * duplicidade funcional com VersaoJornada.
         */
        fun criar(horarioDia: HorarioDiaSemana?): ToleranciasDia {
            return ToleranciasDia(intervaloMaisMinutos = 0)
        }

        /** Tolerâncias padrão quando não há versão/configuração. */
        val PADRAO = ToleranciasDia(intervaloMaisMinutos = 0)
    }

    /** Verifica se há tolerância de intervalo configurada. */
    val temToleranciaIntervalo: Boolean
        get() = intervaloMaisMinutos > 0

    /** Descrição resumida das tolerâncias. */
    val descricao: String
        get() = buildString {
            append("Entrada: ${TOLERANCIA_ENTRADA_PADRAO}min (padrão)")
            if (intervaloMaisMinutos > 0) {
                append(" | Intervalo (+): ${intervaloMaisMinutos}min")
            }
        }
}
