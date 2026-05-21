package br.com.tlmacedo.meuponto.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationUtilsTest {

    @Test
    fun `validarPis deve aceitar PIS valido com ou sem mascara`() {
        assertTrue(ValidationUtils.validarPis("120.44592.58-6"))
        assertTrue(ValidationUtils.validarPis("12044592586"))
    }

    @Test
    fun `validarPis deve rejeitar valores nulos incompletos repetidos ou com digito invalido`() {
        assertFalse(ValidationUtils.validarPis(null))
        assertFalse(ValidationUtils.validarPis(""))
        assertFalse(ValidationUtils.validarPis("1204459258"))
        assertFalse(ValidationUtils.validarPis("11111111111"))
        assertFalse(ValidationUtils.validarPis("12044592580"))
    }

    @Test
    fun `validarCnpj deve aceitar CNPJ valido com ou sem mascara`() {
        assertTrue(ValidationUtils.validarCnpj("11.222.333/0001-81"))
        assertTrue(ValidationUtils.validarCnpj("11222333000181"))
    }

    @Test
    fun `validarCnpj deve rejeitar valores nulos incompletos repetidos ou com digito invalido`() {
        assertFalse(ValidationUtils.validarCnpj(null))
        assertFalse(ValidationUtils.validarCnpj(""))
        assertFalse(ValidationUtils.validarCnpj("1122233300018"))
        assertFalse(ValidationUtils.validarCnpj("00000000000000"))
        assertFalse(ValidationUtils.validarCnpj("11.222.333/0001-80"))
    }
}
