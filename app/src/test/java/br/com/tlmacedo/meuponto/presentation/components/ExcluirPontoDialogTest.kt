package br.com.tlmacedo.meuponto.presentation.components

import android.content.res.Configuration
import android.content.res.Resources
import android.view.WindowManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.height
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Regras da janela de excluir ponto: motivo mínimo depois do `trim`, bloqueio durante a exclusão e C-149
 * (girar a tela não apaga o motivo; o contador não conta espaços das pontas).
 *
 * Janela larga de propósito: no Robolectric, AlertDialog com campo de texto não fica ocioso se o menor lado
 * tem menos de 600dp (ver DocumentosFeriasCapturaTest).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // mede o texto de verdade: a rolagem com fonte grande depende disso
@Config(sdk = [35], qualifiers = "w800dp-h1280dp-xhdpi")
class ExcluirPontoDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val ponto = Ponto(
        id = 7,
        empregoId = 5,
        dataHora = LocalDateTime.of(2026, 10, 12, 8, 2),
        horaConsiderada = LocalTime.of(8, 2)
    )

    private fun abrir(excluindo: Boolean = false, onConfirmar: (String) -> Unit = {}) = compose.setContent {
        MeuPontoTheme(temaForcado = "light") {
            ExclusaoModal(ponto, "Entrada", onDismiss = {}, onConfirmar = onConfirmar, isDeleting = excluindo)
        }
    }

    @Test
    fun `girar a tela mantem o motivo digitado`() {
        val restauracao = StateRestorationTester(compose)
        restauracao.setContent {
            MeuPontoTheme(temaForcado = "light") {
                ExclusaoModal(ponto, "Entrada", onDismiss = {}, onConfirmar = {})
            }
        }
        compose.onNode(hasSetTextAction()).performTextInput("Registro em duplicidade")

        restauracao.emulateSavedInstanceStateRestore()

        compose.onNode(hasSetTextAction()).assertTextContains("Registro em duplicidade")
        compose.onNodeWithText("Mover").assertIsEnabled()
    }

    @Test
    fun `motivo guardado de um ponto nao aparece na exclusao de outro`() {
        var aberto by mutableStateOf<Ponto?>(ponto)
        val restauracao = StateRestorationTester(compose)
        restauracao.setContent {
            // Como no processo encerrado: a janela não volta aberta, e a pessoa abre a de outro ponto depois.
            val atual = aberto
            MeuPontoTheme(temaForcado = "light") {
                if (atual != null) ExclusaoModal(atual, "Entrada", onDismiss = {}, onConfirmar = {})
            }
            DisposableEffect(Unit) { onDispose { aberto = ponto.copy(id = 8) } }
        }
        compose.onNode(hasSetTextAction()).performTextInput("Registro em duplicidade")

        restauracao.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Registro em duplicidade").assertDoesNotExist()
        compose.onNodeWithText("Mover").assertIsNotEnabled()
    }

    @Test
    fun `campo do motivo vazio tem a altura do mockup`() {
        abrir()

        // Texto do campo mais os 16dp de margem da caixa; o mockup aprovado pede cerca de 84dp.
        val texto = compose.onNode(hasSetTextAction(), useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(84f, texto.height.value + 16f, 5f)
    }

    @Test
    fun `durante a exclusao os botoes e o campo ficam desligados`() {
        abrir(excluindo = true)

        compose.onNodeWithText("Mover").assertIsNotEnabled()
        compose.onNodeWithText("Cancelar").assertIsNotEnabled()
        // Campo desligado não aceita digitação.
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w800dp-h610dp-xhdpi")
    fun `em janela baixa com fonte grande o meio rola e os botoes continuam a vista`() {
        RuntimeEnvironment.setFontScale(2f)
        abrir()
        compose.onNode(hasSetTextAction()).performTextInput("linha 1\nlinha 2\nlinha 3\nlinha 4")

        val meio = compose.onNode(hasScrollAction() and hasAnyDescendant(hasText("Entrada"))).fetchSemanticsNode()
        assertTrue("o meio deveria rolar", meio.config[SemanticsProperties.VerticalScrollAxisRange].maxValue() > 0f)
        compose.onNode(hasSetTextAction()).assertIsDisplayed()
        compose.onNodeWithText("Mover para a Lixeira?").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        compose.onNodeWithText("Mover").assertIsDisplayed()
    }

    @Suppress("DEPRECATION") // ADJUST_RESIZE: ver JanelaEncolheComTeclado
    @Test
    fun `a janela encolhe com o teclado, mesmo depois de digitar`() {
        // O Robolectric não tem teclado: aqui se prova o pedido ao Android (encolher, não deslocar). O efeito na tela
        // (título e botões acima do teclado a 360dp e fonte 2,0×) se confere no aparelho.
        abrir()
        assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE, ajusteDoTeclado())

        // Cada letra recompõe a janela, e o Compose reaplica os parâmetros dele; o pedido tem de continuar valendo.
        compose.onNode(hasSetTextAction()).performTextInput("Registro em duplicidade")
        compose.waitForIdle()

        assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE, ajusteDoTeclado())
    }

    @Test
    fun `em tela baixa a janela abre com o modo padrao, que desloca`() {
        // Só a altura informada muda: com um qualificador de paisagem de celular (menor lado abaixo de 600dp) o campo
        // de texto nunca fica ocioso no Robolectric, nem com o relógio parado.
        var aberta by mutableStateOf(false)
        var recursos: Resources? = null
        compose.setContent {
            recursos = LocalContext.current.resources
            MeuPontoTheme(temaForcado = "light") {
                if (aberta) ExclusaoModal(ponto, "Entrada", onDismiss = {}, onConfirmar = {})
            }
        }
        compose.runOnIdle {
            val tela = checkNotNull(recursos)
            @Suppress("DEPRECATION")
            tela.updateConfiguration(Configuration(tela.configuration).apply { screenHeightDp = 411 }, null)
            aberta = true
        }
        compose.waitForIdle()

        compose.onNodeWithText("Mover para a Lixeira?").assertIsDisplayed()
        assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN, ajusteDoTeclado())
    }

    @Suppress("DEPRECATION") // ADJUST_RESIZE: ver JanelaEncolheComTeclado
    @Test
    fun `se a janela sobrevive ao giro, o modo acompanha a altura nova`() {
        abrir()
        assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE, ajusteDoTeclado())

        mudarAlturaDaTela(479)
        assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN, ajusteDoTeclado())

        mudarAlturaDaTela(480)
        assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE, ajusteDoTeclado())
    }

    /** Avisa a janela aberta da configuração nova, sem recriá-la. */
    private fun mudarAlturaDaTela(alturaDp: Int) {
        compose.runOnIdle {
            val raiz = checkNotNull(ShadowDialog.getLatestDialog().window).decorView
            val nova = Configuration(raiz.resources.configuration).apply { screenHeightDp = alturaDp }
            raiz.dispatchConfigurationChanged(nova)
        }
        compose.waitForIdle()
    }

    private fun ajusteDoTeclado(): Int = compose.runOnIdle {
        val janela = checkNotNull(ShadowDialog.getLatestDialog().window)
        janela.attributes.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST
    }

    @Test
    fun `contador ignora os espacos das pontas, como a validacao`() {
        abrir()
        compose.onNode(hasSetTextAction()).performTextInput("  ab  ")

        compose.onNodeWithText("Mínimo de 5 caracteres (2/5)", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Mover").assertIsNotEnabled()
    }

    @Test
    fun `o motivo confirmado chega sem espacos nas pontas`() {
        var recebido: String? = null
        abrir(onConfirmar = { recebido = it })
        compose.onNode(hasSetTextAction()).performTextInput("  motivo válido  ")

        compose.onNodeWithText("Mover").performClick()

        assertEquals("motivo válido", recebido)
    }

    @Test
    fun `motivo para em 500 caracteres`() {
        var recebido: String? = null
        abrir(onConfirmar = { recebido = it })
        compose.onNode(hasSetTextAction()).performTextInput("a".repeat(499) + "bcd")

        compose.onNodeWithText("Mover").performClick()

        assertEquals("a".repeat(499) + "b", recebido)
    }

    @Test
    fun `inserir no meio do motivo cheio mantem 500 e corta o fim`() {
        // Caracterização do comportamento atual: quem perde a letra é o fim do texto, não o que foi inserido.
        var recebido: String? = null
        abrir(onConfirmar = { recebido = it })
        val campo = compose.onNode(hasSetTextAction())
        campo.performTextInput("a".repeat(250) + "b".repeat(249) + "z")

        campo.performTextInputSelection(TextRange(250))
        campo.performTextInput("X")
        compose.onNodeWithText("Mover").performClick()

        assertEquals("a".repeat(250) + "X" + "b".repeat(249), recebido)
        assertEquals(500, recebido?.length)
    }

    @Test
    fun `o corte do motivo nao deixa meio emoji no fim`() {
        var recebido: String? = null
        abrir(onConfirmar = { recebido = it })
        // O emoji ocupa duas posições: a 500ª cairia no meio dele.
        compose.onNode(hasSetTextAction()).performTextInput("a".repeat(499) + "\uD83D\uDE00")

        compose.onNodeWithText("Mover").performClick()

        assertEquals("a".repeat(499), recebido)
    }

    @Test
    fun `mover liga com cinco letras e nao com quatro`() {
        abrir()
        compose.onNode(hasSetTextAction()).performTextInput("dupl")
        compose.onNodeWithText("Mover").assertIsNotEnabled()

        compose.onNode(hasSetTextAction()).performTextReplacement("dupla")
        compose.onNodeWithText("Mover").assertIsEnabled()
    }
}
