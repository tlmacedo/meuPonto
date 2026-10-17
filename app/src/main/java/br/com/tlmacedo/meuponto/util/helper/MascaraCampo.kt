package br.com.tlmacedo.meuponto.util.helper

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Máscaras de campos numéricos digitadas da direita para a esquerda.
 *
 * O estado do campo é sempre numérico (centavos / pontos-base); o texto é só
 * a apresentação. Os formatos não dependem do locale do aparelho para ficarem
 * previsíveis nos testes.
 */
object MascaraCampo {

    const val MAX_DIGITOS_MOEDA = 12
    const val MAX_DIGITOS_PERCENTUAL = 6

    private val simbolos = DecimalFormatSymbols(Locale.forLanguageTag("pt-BR"))

    /** Mantém só dígitos e descarta o excedente (o dígito recém-digitado é o último). */
    private fun digitos(texto: String, maximo: Int): String =
        texto.filter(Char::isDigit).take(maximo)

    fun centavosDe(texto: String): Long =
        digitos(texto, MAX_DIGITOS_MOEDA).toLongOrNull() ?: 0L

    fun formatarMoeda(centavos: Long): String {
        val reais = BigDecimal.valueOf(centavos).movePointLeft(2)
        return "R$ ${DecimalFormat("#,##0.00", simbolos).format(reais)}"
    }

    /** Percentual em pontos-base: 1550 = 15,50%. */
    fun basisPointsDe(texto: String): Int =
        digitos(texto, MAX_DIGITOS_PERCENTUAL).toIntOrNull() ?: 0

    /**
     * Decide o valor (centavos) após uma edição de texto. Nulo = campo vazio:
     * texto sem dígitos, ou apagar até restar zero.
     */
    fun valorMoedaDigitado(exibido: String, novo: String): Long? {
        val valor = centavosDe(novo)
        val apagando = novo.length < exibido.length
        return if (novo.none(Char::isDigit) || (apagando && valor == 0L)) null else valor
    }

    /** Equivalente de [valorMoedaDigitado] para percentual, em pontos-base. */
    fun basisPointsDigitado(exibido: String, novo: String): Int? {
        val valor = basisPointsDe(novo)
        val apagando = novo.length < exibido.length
        return if (novo.none(Char::isDigit) || (apagando && valor == 0)) null else valor
    }

    fun formatarPercentual(basisPoints: Int): String =
        DecimalFormat("#,##0.00", simbolos).format(BigDecimal.valueOf(basisPoints.toLong()).movePointLeft(2))
}
