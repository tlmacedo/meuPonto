package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.components.input.devePublicarTempoCompacto
import br.com.tlmacedo.meuponto.presentation.components.input.normalizarSegmentoDigitado
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalTime

class TimePickerDialogTest {

    @Test
    fun `parseHoraDigitada aceita formatos com dois pontos e numerico`() {
        assertThat(parseHoraDigitada("22:32")).isEqualTo(LocalTime.of(22, 32))
        assertThat(parseHoraDigitada("2232")).isEqualTo(LocalTime.of(22, 32))
        assertThat(parseHoraDigitada("7:05")).isEqualTo(LocalTime.of(7, 5))
        assertThat(parseHoraDigitada("0705")).isEqualTo(LocalTime.of(7, 5))
    }

    @Test
    fun `parseHoraDigitada rejeita horarios invalidos ou incompletos`() {
        assertThat(parseHoraDigitada("24:00")).isNull()
        assertThat(parseHoraDigitada("12:60")).isNull()
        assertThat(parseHoraDigitada("")).isNull()
        assertThat(parseHoraDigitada("7:")).isNull()
        assertThat(parseHoraDigitada("12")).isNull()
    }

    @Test
    fun `formatarHoraDigitada normaliza com dois digitos`() {
        assertThat(formatarHoraDigitada(LocalTime.of(7, 5))).isEqualTo("07:05")
    }

    @Test
    fun `ajustarHoraPorMinuto incrementa e decrementa um minuto`() {
        assertThat(ajustarHoraPorMinuto(LocalTime.of(22, 32), 1))
            .isEqualTo(LocalTime.of(22, 33))
        assertThat(ajustarHoraPorMinuto(LocalTime.of(22, 32), -1))
            .isEqualTo(LocalTime.of(22, 31))
    }

    @Test
    fun `ajustarHoraPorMinuto faz virada circular de dia`() {
        assertThat(ajustarHoraPorMinuto(LocalTime.of(0, 0), -1))
            .isEqualTo(LocalTime.of(23, 59))
        assertThat(ajustarHoraPorMinuto(LocalTime.of(23, 59), 1))
            .isEqualTo(LocalTime.of(0, 0))
    }

    @Test
    fun `campo de horario nao publica hora parcial enquanto hora esta focada`() {
        assertThat(
            devePublicarTempoCompacto(
                hora = "1",
                minuto = "30",
                maxHora = 23,
                maxMinuto = 59,
                maxDigitosHora = 2,
                horaEstaFocada = true
            )
        ).isFalse()

        assertThat(
            devePublicarTempoCompacto(
                hora = "10",
                minuto = "30",
                maxHora = 23,
                maxMinuto = 59,
                maxDigitosHora = 2,
                horaEstaFocada = true
            )
        ).isTrue()

        assertThat(
            devePublicarTempoCompacto(
                hora = "1",
                minuto = "30",
                maxHora = 23,
                maxMinuto = 59,
                maxDigitosHora = 2,
                horaEstaFocada = false
            )
        ).isTrue()
    }

    @Test
    fun `normalizacao de hora permite segundo digito antes de avancar para minuto`() {
        val primeiroDigito = normalizarSegmentoDigitado(
            texto = "1",
            maxValue = 23,
            maxDigits = 2,
            supportsFourDigitShortcut = true,
            overflowMaxValue = 59
        )

        assertThat(primeiroDigito.segmentText).isEqualTo("1")
        assertThat(primeiroDigito.shouldComplete).isFalse()

        val segundoDigito = normalizarSegmentoDigitado(
            texto = "10",
            maxValue = 23,
            maxDigits = 2,
            supportsFourDigitShortcut = true,
            overflowMaxValue = 59
        )

        assertThat(segundoDigito.segmentText).isEqualTo("10")
        assertThat(segundoDigito.shouldComplete).isTrue()

        val horaSemSegundoDigitoPossivel = normalizarSegmentoDigitado(
            texto = "3",
            maxValue = 23,
            maxDigits = 2,
            supportsFourDigitShortcut = true,
            overflowMaxValue = 59
        )

        assertThat(horaSemSegundoDigitoPossivel.segmentText).isEqualTo("03")
        assertThat(horaSemSegundoDigitoPossivel.shouldComplete).isTrue()
    }

}
