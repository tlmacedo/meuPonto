package br.com.tlmacedo.meuponto.presentation.screen.home

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class TextoNoDiaTest {
    private val hoje = LocalDate.of(2026, 10, 12)

    @Test
    fun `dia passado diz para qual dia o registro vai`() {
        assertThat(textoNoDia(LocalDate.of(2026, 10, 9), hoje)).isEqualTo("no dia 09/10")
    }

    @Test
    fun `de outro ano leva o ano`() {
        assertThat(textoNoDia(LocalDate.of(2025, 12, 14), hoje)).isEqualTo("no dia 14/12/2025")
    }

    @Test
    fun `hoje e futuro mostram o relogio`() {
        assertThat(textoNoDia(hoje, hoje)).isNull()
        assertThat(textoNoDia(hoje.plusDays(1), hoje)).isNull()
    }
}
