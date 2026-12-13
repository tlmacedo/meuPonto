package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** C-63: a data que abriu a Home só vale na primeira vez; depois manda o dia escolhido. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AplicarDataInicialTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `ao recompor a tela a data inicial nao e reaplicada`() {
        val aplicadas = mutableListOf<String>()
        val restauracao = StateRestorationTester(composeRule)
        restauracao.setContent { AplicarDataInicial("2026-12-09") { aplicadas.add(it.toString()) } }
        composeRule.waitForIdle()

        restauracao.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        assertEquals(listOf("2026-12-09"), aplicadas)
    }
}
