package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * C-21: só o dia ATUAL tem borda cheia de 2 dp; dia especial (categoria) fica só com o fundo tingido
 * (sem contorno); os demais dias mantêm o contorno neutro de 1 dp.
 */
class CalendarDiaBordaTest {

    @Test
    fun `hoje tem borda de 2dp`() {
        assertEquals(2.dp, espessuraBordaDaCelula(hoje = true, sobreFundoDaCategoria = false))
    }

    @Test
    fun `hoje com categoria mantem a borda de 2dp`() {
        assertEquals(2.dp, espessuraBordaDaCelula(hoje = true, sobreFundoDaCategoria = true))
    }

    @Test
    fun `dia especial sem ser hoje nao tem borda`() {
        assertEquals(0.dp, espessuraBordaDaCelula(hoje = false, sobreFundoDaCategoria = true))
    }

    @Test
    fun `dia comum mantem o contorno neutro de 1dp`() {
        assertEquals(1.dp, espessuraBordaDaCelula(hoje = false, sobreFundoDaCategoria = false))
    }
}
