package br.com.tlmacedo.meuponto.uitests.validacoes

import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.uitests.Robo
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pendência: "Texto grande: validar telas a 360dp com fonte 2.0×" e "SplitFlapRow com fonte grande
 * ainda não verificado em dispositivo".
 *
 * Automático: o app não fecha, a tela abre, e a régua do painel cresce junto com a fonte sem passar da
 * largura da tela. Visual (revisar as capturas `fonte2x_*.png`): texto cortado, botão quebrando no meio
 * da palavra e sobreposição — o UI Automator não enxerga isso em Compose.
 */
@RunWith(AndroidJUnit4::class)
class ValidacaoFonteGrandeTest {
    private val robo = Robo()
    private val ambiente = AmbienteTela(robo)

    @Before
    fun preparar() = exigirModoValidacao()

    @After
    fun devolverAparelho() = ambiente.restaurar()

    @Test
    fun reguaDoPainelAcompanhaAFonteSemEstourarALargura() {
        ambiente.aplicar(fonte = 1.0f, larguraDp = 360)
        robo.reiniciarApp()
        val normal = robo.painelDaHome().map { it.visibleBounds.height() }
        // O painel (SplitFlapRow) só aparece com o visual "Painel de Embarque" (Aparência).
        assumeTrue("Sem painel na Home: troque o visual para Painel de Embarque e rode de novo", normal.isNotEmpty())
        robo.capturar("fonte1x_home")

        ambiente.aplicar(fonte = 2.0f)
        robo.reiniciarApp()
        val grandes = robo.painelDaHome()
        assertThat(grandes).hasSize(normal.size)
        robo.capturar("fonte2x_home")

        grandes.forEach { assertThat(it.visibleBounds.width()).isAtMost(robo.device.displayWidth) }
        // Cada régua deve crescer entre 1,3× e 2,2× (limite 2× do código + arredondamento).
        // Se a linha encolheu para caber na largura, o crescimento pode ser menor: só avisa pelo piso.
        grandes.zip(normal).forEach { (g, n) ->
            val razao = g.visibleBounds.height().toFloat() / n
            assertThat(razao).isAtLeast(1.2f)
            assertThat(razao).isAtMost(2.3f)
        }
    }

    @Test
    fun telasPrincipaisAbremA360dpComFonte2x() {
        ambiente.aplicar(fonte = 2.0f, larguraDp = 360)
        robo.reiniciarApp()
        val falhas = mutableListOf<String>()
        for (tela in TELAS_PRINCIPAIS) {
            val nome = tela.nome
            runCatching {
                robo.reiniciarApp()
                robo.chegarEm(tela)
                check(robo.appEstaVivo()) { "o app morreu" }
                robo.capturar("fonte2x_$nome")
            }.onFailure { falhas += "$nome: ${it.message?.lineSequence()?.first()}" }
        }
        assertThat(falhas).isEmpty()
    }
}
