// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/ValidationUtils.kt
package br.com.tlmacedo.meuponto.util

/**
 * Utilitários para validação de documentos brasileiros (PIS, CNPJ).
 *
 * @author Thiago
 * @since 14.2.0
 */
object ValidationUtils {

    /**
     * Valida o dígito verificador do PIS (Programa de Integração Social).
     * Formato: 11 dígitos.
     */
    fun validarPis(pis: String?): Boolean {
        if (pis.isNullOrBlank()) return false
        val numbers = pis.replace(Regex("[^0-9]"), "")
        if (numbers.length != 11) return false
        if (numbers.all { it == numbers[0] }) return false

        val base = numbers.substring(0, 10)
        val weights = intArrayOf(3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
        var sum = 0
        for (i in 0..9) {
            sum += (base[i] - '0') * weights[i]
        }

        val rest = sum % 11
        val digit = if (rest < 2) 0 else 11 - rest

        return (numbers[10] - '0') == digit
    }

    /**
     * Valida o dígito verificador do CNPJ.
     * Formato: 14 dígitos.
     */
    fun validarCnpj(cnpj: String?): Boolean {
        if (cnpj.isNullOrBlank()) return false
        val numbers = cnpj.replace(Regex("[^0-9]"), "")
        if (numbers.length != 14) return false
        if (numbers.all { it == numbers[0] }) return false

        fun calculateDigit(base: String, weights: IntArray): Int {
            var sum = 0
            for (i in base.indices) {
                sum += (base[i] - '0') * weights[i]
            }
            val rest = sum % 11
            return if (rest < 2) 0 else 11 - rest
        }

        val weights1 = intArrayOf(5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
        val weights2 = intArrayOf(6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2)

        val digit1 = calculateDigit(numbers.substring(0, 12), weights1)
        val digit2 = calculateDigit(numbers.substring(0, 13), weights2)

        return (numbers[12] - '0') == digit1 && (numbers[13] - '0') == digit2
    }
}
