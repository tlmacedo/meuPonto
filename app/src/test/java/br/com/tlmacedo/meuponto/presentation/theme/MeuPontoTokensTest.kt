package br.com.tlmacedo.meuponto.presentation.theme

import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MeuPontoTokensTest {
    @Test
    fun `escala de raios e exatamente a documentada no DESIGN md`() {
        assertThat(MeuPontoTokens.ESCALA_RAIOS)
            .containsExactly(4.dp, 8.dp, 12.dp, 16.dp, 20.dp, 28.dp).inOrder()
    }

    @Test
    fun `raios nomeados pertencem a escala`() {
        with(MeuPontoTokens.Raio) {
            listOf(Minimo, Pequeno, Medio, Grande, Card, Folha).forEach {
                assertThat(MeuPontoTokens.ESCALA_RAIOS).contains(it)
            }
        }
    }
}
