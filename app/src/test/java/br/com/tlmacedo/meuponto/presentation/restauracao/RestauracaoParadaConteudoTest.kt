package br.com.tlmacedo.meuponto.presentation.restauracao

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** T1 (C-122, spec §14): texto, rolagem com fonte 2,0× e capturas. Saída em `src/test/snapshots/restauracao/`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "pt-rBR-w360dp-h760dp-xxhdpi")
class RestauracaoParadaConteudoTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val toques = mutableListOf<String>()

    private fun mostrar(tentouAgora: Boolean, tema: String = "dark", fonte: Float = 1f) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                RestauracaoParadaConteudo(tentouAgora, { toques += "tentar" }, { toques += "enviar" })
            }
        }
    }

    private fun gravar(nome: String) = composeRule.onRoot().captureRoboImage("src/test/snapshots/restauracao/$nome.png")

    @Test
    fun `a frase da nova tentativa e anunciada, e os botoes respondem`() {
        mostrar(tentouAgora = true)
        composeRule.onNodeWithText(TENTAMOS)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        composeRule.onNodeWithText("Tentar de novo").performClick()
        composeRule.onNodeWithText("Enviar diagnóstico").performClick()
        assertThat(toques).containsExactly("tentar", "enviar").inOrder()
    }

    @Test fun t1_escuro() { mostrar(false); gravar("t1_escuro") }
    @Test fun t1_claro() { mostrar(false, "light"); gravar("t1_claro") }
    @Test fun t1_tentou_escuro() { mostrar(true); gravar("t1_tentou_escuro") }
    @Test fun t1_tentou_claro() { mostrar(true, "light"); gravar("t1_tentou_claro") }

    /** P36: sem a frase, o aviso inteiro aparece ao abrir. */
    @Test
    fun `fonte 2x sem a frase - o aviso cabe sem rolar`() {
        mostrar(false, fonte = 2f)
        conferirAoAbrir()
        assertThat(fimDe(NAO_DESINSTALE)).isLessThan(inicioDosBotoes())
        gravar("t1_escuro_fonte2x")
        composeRule.onNodeWithText(SUPORTE).performScrollTo().assertIsDisplayed()
        gravar("t1_escuro_fonte2x_rolada")
    }

    @Test fun t1_claro_fonte2x() { mostrar(false, "light", 2f); gravar("t1_claro_fonte2x") }

    /** P36: com a frase, o aviso pode precisar de rolagem; os botões não. */
    @Test
    fun `fonte 2x com a frase - o cartao inteiro e alcancado rolando`() {
        mostrar(true, fonte = 2f)
        conferirAoAbrir()
        gravar("t1_tentou_escuro_fonte2x")
        composeRule.onNodeWithText(NAO_DESINSTALE).performScrollTo()
        assertThat(fimDe(NAO_DESINSTALE)).isAtMost(inicioDosBotoes())
        composeRule.onNodeWithText(SUPORTE).performScrollTo()
        assertThat(fimDe(SUPORTE)).isAtMost(inicioDosBotoes())
        gravar("t1_tentou_escuro_fonte2x_rolada")
    }

    @Test fun t1_tentou_claro_fonte2x() { mostrar(true, "light", 2f); gravar("t1_tentou_claro_fonte2x") }

    /** Os dois botões inteiros à vista, e nenhum texto cortado na lateral. */
    private fun conferirAoAbrir() {
        for (botao in listOf("Tentar de novo", "Enviar diagnóstico")) {
            val limites = composeRule.onNodeWithText(botao).assertIsDisplayed().getBoundsInRoot()
            assertThat(limites.bottom.value).isAtMost(760f)
        }
        for (texto in listOf(TITULO, NAO_DESINSTALE, SUSPENSO, SUPORTE)) {
            val medidas = mutableListOf<TextLayoutResult>()
            composeRule.onNodeWithText(texto).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(medidas) }
            assertThat(medidas.single().hasVisualOverflow).isFalse()
        }
    }

    private fun fimDe(texto: String) = composeRule.onNodeWithText(texto).getBoundsInRoot().bottom.value

    private fun inicioDosBotoes() = composeRule.onNodeWithText("Tentar de novo").getBoundsInRoot().top.value

    private companion object {
        const val TITULO = "A restauração não terminou"
        const val TENTAMOS = "Tentamos agora e ainda não deu certo."
        const val NAO_DESINSTALE = "Não desinstale o app nem limpe os dados dele."
        const val SUSPENSO = "O registro automático, os lembretes e o backup automático ficam parados até isso se resolver. " +
            "Anote seus horários para registrar depois."
        const val SUPORTE = "Se tentar de novo não resolver, envie o diagnóstico ao suporte."
    }
}
