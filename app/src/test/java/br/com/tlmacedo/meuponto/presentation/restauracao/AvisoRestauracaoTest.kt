package br.com.tlmacedo.meuponto.presentation.restauracao

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.local.restauracao.AvisoDaRestauracao
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** T2 e T3 (C-122, spec §14): textos, toque e capturas. Saída em `src/test/snapshots/restauracao/`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "pt-rBR-w360dp-h760dp-xxhdpi")
class AvisoRestauracaoTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val andamento = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
    private val t2 = AvisoDaRestauracao(concluida = true)
    private val t3 = AvisoDaRestauracao(concluida = false)
    private var toques = 0

    @Test
    fun `o botao ocupado nao aceita toque e mostra o indicador`() {
        var ocupado by mutableStateOf(false)
        composeRule.setContent { MeuPontoTheme { BotaoPrincipal(texto = "Ação", onClick = { toques++ }, ocupado = ocupado) } }
        composeRule.onNodeWithText("Ação").assertIsEnabled().performClick()
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()

        ocupado = true
        composeRule.onNodeWithText("Ação").assertIsNotEnabled().performClick()
        composeRule.onNode(andamento, useUnmergedTree = true).assertIsDisplayed()
        assertThat(toques).isEqualTo(1)
    }

    /** Os textos finais da spec §14, escritos à mão: trocar um aviso pelo outro, ou a frase no recurso, falha aqui. */
    @Test
    fun `cada aviso mostra o titulo e o texto dele, e nada do outro`() {
        val contexto = RuntimeEnvironment.getApplication()
        val textosDaT2 = listOf(R.string.backup_aviso_restaurado_titulo, R.string.backup_aviso_restaurado_texto).map(contexto::getString)
        val textosDaT3 =
            listOf(R.string.backup_aviso_nao_concluida_titulo, R.string.backup_aviso_nao_concluida_texto).map(contexto::getString)
        assertThat(textosDaT2).containsExactly("Backup restaurado", "O app está com os dados do backup.").inOrder()
        assertThat(textosDaT3).containsExactly(
            "A restauração não foi concluída",
            "Seus dados estão como antes dela. Para usar o backup, repita a restauração."
        ).inOrder()

        var mostrado by mutableStateOf(t2)
        composeRule.setContent { MeuPontoTheme { AvisoRestauracao(mostrado) {} } }
        for ((aviso, dele, doOutro) in listOf(Triple(t2, textosDaT2, textosDaT3), Triple(t3, textosDaT3, textosDaT2))) {
            for (concluindo in listOf(false, true)) {
                mostrado = aviso.copy(concluindo = concluindo)
                composeRule.waitForIdle()
                dele.forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
                doOutro.forEach { composeRule.onNodeWithText(it).assertDoesNotExist() }
            }
        }
    }

    @Test
    fun `o voltar nao fecha, e o segundo toque nao faz nada`() {
        var mostrado by mutableStateOf(t2)
        composeRule.setContent {
            MeuPontoTheme { AvisoRestauracao(mostrado) { toques++; mostrado = mostrado.copy(concluindo = true) } }
        }
        for (aviso in listOf(t2, t3)) {
            toques = 0
            mostrado = aviso
            composeRule.waitForIdle()
            Espresso.pressBack()
            composeRule.onNodeWithText("Entendi").assertIsDisplayed().performClick()
            composeRule.onNodeWithText("Concluindo…").assertIsDisplayed().assertIsNotEnabled().performClick()
            Espresso.pressBack()
            composeRule.onNodeWithText("Concluindo…").assertIsDisplayed()
            assertThat(toques).isEqualTo(1)
        }
    }

    private fun gravar(nome: String, tema: String, aviso: AvisoDaRestauracao, fonte: Float = 1f) {
        RuntimeEnvironment.setFontScale(fonte)
        // Relógio à mão: sozinho, o indicador fica parado no primeiro quadro, que é só um ponto.
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { MeuPontoTheme(temaForcado = tema) { AvisoRestauracao(aviso) {} } }
        composeRule.mainClock.advanceTimeBy(700)
        captureScreenRoboImage("src/test/snapshots/restauracao/$nome.png")
    }

    @Test fun t2_escuro() = gravar("t2_concluida_escuro", "dark", t2)
    @Test fun t2_claro() = gravar("t2_concluida_claro", "light", t2)
    @Test fun t2_fonte2x() = gravar("t2_concluida_escuro_fonte2x", "dark", t2, 2f)
    @Test fun t2_concluindo_escuro() = gravar("t2_concluindo_escuro", "dark", t2.copy(concluindo = true))
    @Test fun t2_concluindo_claro() = gravar("t2_concluindo_claro", "light", t2.copy(concluindo = true))
    @Test fun t2_concluindo_fonte2x() = gravar("t2_concluindo_escuro_fonte2x", "dark", t2.copy(concluindo = true), 2f)
    @Test fun t3_escuro() = gravar("t3_nao_concluida_escuro", "dark", t3)
    @Test fun t3_claro() = gravar("t3_nao_concluida_claro", "light", t3)
    @Test fun t3_fonte2x() = gravar("t3_nao_concluida_escuro_fonte2x", "dark", t3, 2f)
    @Test fun t3_concluindo_escuro() = gravar("t3_concluindo_escuro", "dark", t3.copy(concluindo = true))
    @Test fun t3_concluindo_claro() = gravar("t3_concluindo_claro", "light", t3.copy(concluindo = true))
    @Test fun t3_concluindo_fonte2x() = gravar("t3_concluindo_escuro_fonte2x", "dark", t3.copy(concluindo = true), 2f)
}
