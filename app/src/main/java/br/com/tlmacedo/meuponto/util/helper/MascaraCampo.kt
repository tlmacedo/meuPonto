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

    private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
    private val simbolos = DecimalFormatSymbols(PT_BR)

    /** Mantém só dígitos e descarta o excedente (o dígito recém-digitado é o último). */
    private fun digitos(texto: String, maximo: Int): String =
        texto.filter(Char::isDigit).take(maximo)

    fun centavosDe(texto: String): Long =
        digitos(texto, MAX_DIGITOS_MOEDA).toLongOrNull() ?: 0L

    private val simbolosEnUs = DecimalFormatSymbols(Locale.US)

    /** Idiomas com moeda própria; qualquer outro cai em pt-BR (regra da família de campos, C-87). */
    private fun ehEnUs(locale: Locale): Boolean = locale.language.equals("en", ignoreCase = true)

    /** Símbolo da moeda do idioma: "R$" (pt-BR) ou "$" (en-US). */
    fun simboloMoeda(locale: Locale): String = if (ehEnUs(locale)) "$" else "R$"

    /** Moeda no padrão pt-BR (`R$ 4.250,00`); mantida para as telas que ainda não recebem o idioma. */
    fun formatarMoeda(centavos: Long): String = formatarMoeda(centavos, PT_BR)

    /** Moeda no idioma pedido: pt-BR `R$ 4.250,00`, en-US `$4,250.00`; idioma sem suporte usa pt-BR. */
    fun formatarMoeda(centavos: Long, locale: Locale): String {
        val reais = BigDecimal.valueOf(centavos).movePointLeft(2)
        val simbolosDoIdioma = if (ehEnUs(locale)) simbolosEnUs else simbolos
        val numero = DecimalFormat("#,##0.00", simbolosDoIdioma).format(reais)
        // pt-BR separa o símbolo com espaço ("R$ 4.250,00"); en-US cola ("$4,250.00").
        return if (ehEnUs(locale)) "\$$numero" else "R\$ $numero"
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

    fun formatarPercentual(basisPoints: Int): String = formatarPercentual(basisPoints, PT_BR)

    /** Percentual no idioma pedido: pt-BR `15,50`, en-US `15.50` (sem o "%", que o campo mostra ao lado). */
    fun formatarPercentual(basisPoints: Int, locale: Locale): String =
        DecimalFormat("#,##0.00", if (ehEnUs(locale)) simbolosEnUs else simbolos)
            .format(BigDecimal.valueOf(basisPoints.toLong()).movePointLeft(2))
}
