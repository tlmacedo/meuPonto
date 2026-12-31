// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/ausencia/TipoFolga.kt
package br.com.tlmacedo.meuponto.domain.model.ausencia

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Subtipo de folga que define o impacto no banco de horas.
 *
 * Rótulo e explicação que a pessoa vê ficam em `core/texto/rotulos/RotulosAusencia.kt` (C-88).
 *
 * A constante também é a chave do nome curto, argumento de "Folga (…)" em documento ou frase.
 *
 * @property descricaoCurta Nome curto em português fixo. Só compõe a descrição completa GRAVADA da folga
 * ("Folga (Day-off)", "Folga (Compensação)"), que as telas comparam com `ausencias.descricao`. Não é rótulo
 * de tela e não pode mudar de valor.
 *
 * @author Thiago
 * @since 6.0.0
 */
enum class TipoFolga(
    val descricaoCurta: String,
    val emoji: String,
    val zeraJornada: Boolean
) : ChaveTexto {
    /**
     * Folga concedida pela empresa (day-off).
     * Não desconta do banco de horas.
     *
     * Exemplos:
     * - Day-off por meta atingida
     * - Folga concedida por bom desempenho
     * - Compensação oferecida pela empresa
     */
    DAY_OFF(
        descricaoCurta = "Day-off",
        emoji = "🎁",
        zeraJornada = true
    ),

    /**
     * Folga para compensação de banco de horas.
     * Desconta do saldo positivo do banco.
     *
     * Exemplos:
     * - Compensação de horas extras acumuladas
     * - Redução de saldo antes do fechamento
     * - Emenda de feriado usando banco
     */
    COMPENSACAO(
        descricaoCurta = "Compensação",
        emoji = "⏰",
        zeraJornada = false
    );

    companion object {
        /**
         * Valor padrão para folgas existentes (migração).
         * Assume compensação para manter comportamento anterior.
         */
        val PADRAO = COMPENSACAO
    }
}
