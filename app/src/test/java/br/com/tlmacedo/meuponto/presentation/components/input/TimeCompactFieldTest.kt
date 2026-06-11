package br.com.tlmacedo.meuponto.presentation.components.input

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TimeCompactFieldTest {

    @Test
    fun `normalizar segmento mantem digitacao parcial quando ainda nao completou horas`() {
        val resultado = normalizarSegmentoDigitado(
            texto = "1",
            maxValue = 23,
            maxDigits = 2,
            supportsFourDigitShortcut = true,
        )

        assertThat(resultado.segmentText).isEqualTo("1")
        assertThat(resultado.overflowText).isEmpty()
        assertThat(resultado.shouldComplete).isFalse()
    }

    @Test
    fun `normalizar segmento completa horas e sinaliza autoavanco no segundo digito`() {
        val resultado = normalizarSegmentoDigitado(
            texto = "10",
            maxValue = 23,
            maxDigits = 2,
            supportsFourDigitShortcut = true,
        )

        assertThat(resultado.segmentText).isEqualTo("10")
        assertThat(resultado.overflowText).isEmpty()
        assertThat(resultado.shouldComplete).isTrue()
    }

    @Test
    fun `normalizar segmento move overflow para minutos no atalho de quatro digitos`() {
        val resultado = normalizarSegmentoDigitado(
            texto = "1003",
            maxValue = 23,
            maxDigits = 2,
            supportsFourDigitShortcut = true,
        )

        assertThat(resultado.segmentText).isEqualTo("10")
        assertThat(resultado.overflowText).isEqualTo("03")
        assertThat(resultado.shouldComplete).isTrue()
    }

    @Test
    fun `normalizar segmento aplica clamping de horario invalido e preserva overflow de minutos`() {
        val resultado = normalizarSegmentoDigitado(
            texto = "2961",
            maxValue = 23,
            maxDigits = 2,
            supportsFourDigitShortcut = true,
        )

        assertThat(resultado.segmentText).isEqualTo("23")
        assertThat(resultado.overflowText).isEqualTo("59")
        assertThat(resultado.shouldComplete).isTrue()
    }

    @Test
    fun `normalizar segmento nao usa atalho de quatro digitos quando horas aceitam mais de dois digitos`() {
        val resultado = normalizarSegmentoDigitado(
            texto = "1259",
            maxValue = 999,
            maxDigits = 3,
            supportsFourDigitShortcut = false,
        )

        assertThat(resultado.segmentText).isEqualTo("125")
        assertThat(resultado.overflowText).isEmpty()
        assertThat(resultado.shouldComplete).isTrue()
    }
}
