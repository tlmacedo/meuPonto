package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextLayoutResult
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

/** Linha "Retido ... aguardando conciliação": aparece só com retido > 0 e não corta com fonte 2.0x a 360dp. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class RetidoAguardandoConciliacaoTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `texto puro formata 310 minutos e some com zero`() {
        assertEquals("Retido 05h 10min · aguardando conciliação", textoRetidoAguardandoConciliacao(recursos, 310))
        assertNull(textoRetidoAguardandoConciliacao(recursos, 0))
        assertNull(textoRetidoAguardandoConciliacao(recursos, -5))
    }

    @Test
    fun `retido 310 mostra a linha`() {
        composeRule.setContent { MeuPontoTheme { LinhaRetidoAguardandoConciliacao(310) } }
        composeRule.onNodeWithText("Retido 05h 10min · aguardando conciliação").assertIsDisplayed()
    }

    @Test
    fun `retido zero nao mostra nada`() {
        composeRule.setContent { MeuPontoTheme { LinhaRetidoAguardandoConciliacao(0) } }
        composeRule.onNodeWithText("aguardando conciliação", substring = true).assertDoesNotExist()
    }

    @Test
    fun `fonte 2x a 360dp nao corta o texto`() {
        RuntimeEnvironment.setFontScale(2.0f)
        var layout: TextLayoutResult? = null
        composeRule.setContent {
            MeuPontoTheme {
                LinhaRetidoAguardandoConciliacao(310, Modifier.width(328.dp), onTextLayout = { layout = it })
            }
        }
        composeRule.onNodeWithText("Retido 05h 10min · aguardando conciliação").assertIsDisplayed()
        composeRule.runOnIdle {
            val l = checkNotNull(layout)
            assertFalse("texto estourou a altura (cortado)", l.didOverflowHeight)
            assertFalse("texto estourou a largura", l.didOverflowWidth)
            assertTrue("linhas: ${l.lineCount}", l.lineCount <= 2)
            // Nenhuma linha foi truncada com reticências.
            for (i in 0 until l.lineCount) assertFalse(l.isLineEllipsized(i))
        }
    }
}
