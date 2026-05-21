package br.com.tlmacedo.meuponto.presentation.components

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
}
