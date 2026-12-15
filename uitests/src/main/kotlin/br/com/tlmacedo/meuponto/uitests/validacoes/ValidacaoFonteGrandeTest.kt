package br.com.tlmacedo.meuponto.uitests.validacoes

import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.uitests.Robo
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pendência: "Texto grande: validar telas a 360dp com fonte 2.0×".
 *
 * Automático: o app não fecha e as telas principais abrem. Visual (revisar as capturas `fonte2x_*.png`):
 * texto cortado, botão quebrando no meio da palavra e sobreposição, que o UI Automator não vê em Compose.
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
