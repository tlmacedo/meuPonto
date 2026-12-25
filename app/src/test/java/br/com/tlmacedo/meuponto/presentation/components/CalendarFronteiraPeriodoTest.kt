package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.tlmacedo.meuponto.presentation.screen.history.MarcaPeriodo
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

/** C-22: moldura de fronteira do período (mês de RH ou ciclo do banco) no calendário. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarFronteiraPeriodoTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `fora do periodo nao desenha nada`() {
        assertEquals(GeometriaFaixa(topo = false, esquerda = false, direita = false, base = false), geometriaDaFaixa(MarcaPeriodo.NENHUMA))
    }

    @Test
    fun `dia dentro do periodo so tem a linha de topo`() {
        assertEquals(GeometriaFaixa(topo = true, esquerda = false, direita = false, base = false), geometriaDaFaixa(MarcaPeriodo.DENTRO))
    }

    @Test
    fun `primeiro dia tem lateral esquerda e base`() {
        assertEquals(GeometriaFaixa(topo = true, esquerda = true, direita = false, base = true), geometriaDaFaixa(MarcaPeriodo.PRIMEIRO))
    }

    @Test
    fun `ultimo dia tem lateral direita e base`() {
        assertEquals(GeometriaFaixa(topo = true, esquerda = false, direita = true, base = true), geometriaDaFaixa(MarcaPeriodo.ULTIMO))
    }

    @Test
    fun `periodo de um dia fecha as duas laterais`() {
        assertEquals(GeometriaFaixa(topo = true, esquerda = true, direita = true, base = true), geometriaDaFaixa(MarcaPeriodo.PRIMEIRO_E_ULTIMO))
    }

    @Test
    fun `fronteira de outro periodo desenha o colchete sem a linha de topo`() {
        // Fim do período anterior (não destacado): só lateral direita e base.
        assertEquals(
            GeometriaFaixa(topo = false, esquerda = false, direita = true, base = true),
            geometriaDaFaixa(MarcaPeriodo.ULTIMO, destacado = false)
        )
        assertEquals(
            GeometriaFaixa(topo = false, esquerda = true, direita = false, base = true),
            geometriaDaFaixa(MarcaPeriodo.PRIMEIRO, destacado = false)
        )
        // Dia do meio de outro período: nada.
        assertEquals(
            GeometriaFaixa(topo = false, esquerda = false, direita = false, base = false),
            geometriaDaFaixa(MarcaPeriodo.DENTRO, destacado = false)
        )
    }

    @Test
    fun `frases das fronteiras dizem o tipo do periodo`() {
        assertEquals(listOf("início do mês de RH"), frasesDasFronteiras(recursos, MarcaPeriodo.PRIMEIRO, periodoEhCiclo = false))
        assertEquals(listOf("fim do mês de RH"), frasesDasFronteiras(recursos, MarcaPeriodo.ULTIMO, periodoEhCiclo = false))
        assertEquals(listOf("início do ciclo do banco"), frasesDasFronteiras(recursos, MarcaPeriodo.PRIMEIRO, periodoEhCiclo = true))
        assertEquals(listOf("fim do ciclo do banco"), frasesDasFronteiras(recursos, MarcaPeriodo.ULTIMO, periodoEhCiclo = true))
        assertEquals(
            listOf("início do ciclo do banco", "fim do ciclo do banco"),
            frasesDasFronteiras(recursos, MarcaPeriodo.PRIMEIRO_E_ULTIMO, periodoEhCiclo = true)
        )
        assertTrue(frasesDasFronteiras(recursos, MarcaPeriodo.DENTRO, periodoEhCiclo = false).isEmpty())
        assertTrue(frasesDasFronteiras(recursos, MarcaPeriodo.NENHUMA, periodoEhCiclo = true).isEmpty())
    }

    @Test
    fun `nome do periodo para legenda`() {
        assertEquals("Mês de RH", nomeDoPeriodo(recursos, periodoEhCiclo = false))
        assertEquals("Ciclo do banco", nomeDoPeriodo(recursos, periodoEhCiclo = true))
    }

    private fun corDistinta(tema: String) {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                val rh = corDoPeriodo(periodoEhCiclo = false)
                val ciclo = corDoPeriodo(periodoEhCiclo = true)
                val cores = MaterialTheme.appColors
                assertEquals("$tema: RH mantém o azul (info) de sempre", cores.info, rh)
                assertNotEquals("$tema: ciclo ≠ RH", rh, ciclo)
                // Não pode ser confundido com as cores de categoria do dia.
                listOf(cores.purple, cores.teal, cores.warning).forEach { assertNotEquals("$tema: ciclo ≠ categoria", it, ciclo) }
                // Visível contra a célula (mesmo piso da cor do RH no tema).
                val superficie = MaterialTheme.colorScheme.surfaceContainerHigh
                val razaoCiclo = razaoContraste(ciclo, superficie)
                val razaoRh = razaoContraste(rh, superficie)
                println("CONTRASTE-PERIODO $tema rh=${"%.2f".format(razaoRh)} ciclo=${"%.2f".format(razaoCiclo)}")
                assertTrue("$tema: ciclo $razaoCiclo menor que o piso 2.5", razaoCiclo >= 2.5f)
            }
        }
    }

    @Test
    fun `ciclo tem cor propria distinta nos dois temas claro`() = corDistinta("light")

    @Test
    fun `ciclo tem cor propria distinta nos dois temas escuro`() = corDistinta("dark")
}
