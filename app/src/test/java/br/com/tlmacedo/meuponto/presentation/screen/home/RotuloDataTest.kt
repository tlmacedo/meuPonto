package br.com.tlmacedo.meuponto.presentation.screen.home

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RotuloDataTest {
    private val hoje = LocalDate.of(2026, 10, 12)

    // Os espaços dentro do complemento não quebram linha; o teste compara com espaço comum.
    private fun texto(data: LocalDate) = rotuloData(recursos, data, hoje).texto.replace(' ', ' ')

    @Test
    fun `hoje ontem e amanha levam o nome e a data curta`() {
        assertEquals("Hoje · seg, 12 out", texto(hoje))
        assertEquals("Ontem · dom, 11 out", texto(hoje.minusDays(1)))
        assertEquals("Amanhã · ter, 13 out", texto(hoje.plusDays(1)))
    }

    @Test
    fun `outro dia mostra o dia da semana e o ano so quando nao e o corrente`() {
        assertEquals("Sex, 9 out", texto(LocalDate.of(2026, 10, 9)))
        assertEquals("Sáb, 12 dez", texto(LocalDate.of(2026, 12, 12)))
        assertEquals("Dom, 14 dez 2025", texto(LocalDate.of(2025, 12, 14)))
    }

    @Test
    fun `ontem de outro ano tambem leva o ano`() {
        val ano = LocalDate.of(2027, 1, 1)
        assertEquals("Ontem · qui, 31 dez 2026", rotuloData(recursos, ano.minusDays(1), ano).texto.replace(' ', ' '))
    }

    @Test
    fun `leitor de tela ouve a data por extenso`() {
        assertEquals("Hoje, segunda-feira, 12 de outubro de 2026", rotuloData(recursos, hoje, hoje).porExtenso)
        assertEquals("Sexta-feira, 09 de outubro de 2026", rotuloData(recursos, LocalDate.of(2026, 10, 9), hoje).porExtenso)
    }
}
