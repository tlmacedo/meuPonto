package br.com.tlmacedo.meuponto.presentation.components.campos

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.height
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class CamposInteracaoTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tocarNoRotuloDoCampoDataAbreOCalendario() {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoData(
                    data = LocalDate.of(2026, 3, 1), onDataChange = {}, rotulo = "Início do cargo",
                    locale = Locale.forLanguageTag("pt-BR"),
                )
            }
        }
        // O rótulo é parte da área clicável (nó mesclado com o valor).
        composeRule.onNodeWithText("Início do cargo", substring = true).performClick()
        composeRule.onNodeWithText("Confirmar").assertIsDisplayed()
        composeRule.onNodeWithText("Março de 2026").assertIsDisplayed()
    }

    @Test
    fun confirmarNoCalendarioDevolveADataEscolhida() {
        var escolhida: LocalDate? = null
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoData(
                    data = LocalDate.of(2026, 3, 1), onDataChange = { escolhida = it }, rotulo = "Data",
                    locale = Locale.forLanguageTag("pt-BR"),
                )
            }
        }
        composeRule.onNodeWithText("Data", substring = true).performClick()
        composeRule.onNodeWithText("Hoje").performClick()
        composeRule.onNodeWithText("Confirmar").performClick()
        assertEquals(LocalDate.now(), escolhida)
    }

    @Test
    fun campoNumeroIgnoraLetras() {
        var valor by mutableStateOf("")
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoNumero(valor = valor, onValorChange = { valor = it }, rotulo = "NSR")
            }
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("a1b2c3")
        composeRule.waitForIdle()
        assertEquals("123", valor)
    }

    @Test
    fun botaoLimparDoCampoTextoTemNoProprioDeAcessibilidade() {
        // O nó mesclado do campo não pode engolir o "Limpar": o TalkBack precisa focar e acionar o botão sozinho.
        var valor by mutableStateOf("Analista")
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoTexto(valor = valor, onValorChange = { valor = it }, rotulo = "Cargo")
            }
        }
        composeRule.onNodeWithContentDescription("Limpar").assertHasClickAction().performClick()
        composeRule.waitForIdle()
        assertEquals("", valor)
    }

    @Test
    fun atalhoForaDoLimiteFicaDesabilitado() {
        // Com máximo = ontem, "Hoje" não pode ser escolhido pelo atalho (a grade já desabilita o dia).
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoData(
                    data = LocalDate.now().minusDays(1), onDataChange = {}, rotulo = "Data",
                    maximo = LocalDate.now().minusDays(1), locale = Locale.forLanguageTag("pt-BR"),
                )
            }
        }
        composeRule.onNodeWithText("Data", substring = true).performClick()
        composeRule.onNodeWithText("Hoje").assertIsNotEnabled()
    }

    @Test
    fun confirmarDesabilitadoQuandoADataAtualEstaForaDoLimite() {
        // Data já salva antes do mínimo: o calendário abre nela, mas não deixa confirmar sem escolher outra.
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoData(
                    data = LocalDate.of(2026, 3, 1), onDataChange = {}, rotulo = "Término",
                    minimo = LocalDate.of(2026, 3, 10), locale = Locale.forLanguageTag("pt-BR"),
                )
            }
        }
        composeRule.onNodeWithText("Término", substring = true).performClick()
        composeRule.onNodeWithText("Confirmar").assertIsNotEnabled()
    }

    @Test
    fun campoTextoPadraoMantemAAlturaDeUmaLinha() {
        // Caixa de 52dp, como sempre foi: nenhuma tela que não peça linhas mínimas pode mudar de altura.
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                Column {
                    CampoTexto("", {}, "Cargo", Modifier.testTag("uma"))
                    CampoTexto("", {}, "Observação", Modifier.testTag("varias"), maxLinhas = 4)
                }
            }
        }
        assertEquals(52f, alturaDaCaixa("uma", "Cargo"), 0.5f)
        assertEquals(52f, alturaDaCaixa("varias", "Observação"), 0.5f)
    }

    @Test
    fun linhasMinimasReservamAlturaEOCampoCresceDepoisDelas() {
        var valor by mutableStateOf("")
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                Column {
                    CampoTexto(valor, { valor = it }, "Motivo", Modifier.testTag("minimo"), maxLinhas = 5, linhasMinimas = 3)
                    CampoTexto("a\nb\nc", {}, "Três linhas", Modifier.testTag("tres"), habilitado = false, maxLinhas = 5)
                }
            }
        }
        val vazio = alturaDaCaixa("minimo", "Motivo")
        assertEquals("vazio, tem a altura de três linhas escritas", alturaDaCaixa("tres", "Três linhas"), vazio, 0.5f)

        valor = "a\nb"
        composeRule.waitForIdle()
        assertEquals("não cresce antes de encher", vazio, alturaDaCaixa("minimo", "Motivo"), 0.5f)

        valor = "a\nb\nc\nd"
        composeRule.waitForIdle()
        assertTrue("cresce na quarta linha", alturaDaCaixa("minimo", "Motivo") > vazio + 10f)
    }

    @Test
    fun comLinhasMinimasADicaComecaNoTopoEDigitarNaoMoveOCampo() {
        var valor by mutableStateOf("")
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoTexto(valor, { valor = it }, "Motivo", dica = "Conte o que houve", maxLinhas = 4, linhasMinimas = 3)
            }
        }
        val editavel = composeRule.onNode(hasSetTextAction(), useUnmergedTree = true)
        val topoDoCampo = editavel.getUnclippedBoundsInRoot().top.value
        val dica = composeRule.onNodeWithText("Conte o que houve", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(topoDoCampo, dica.top.value, 0.5f)

        valor = "Dup"
        composeRule.waitForIdle()
        assertEquals("digitar não move o campo", topoDoCampo, editavel.getUnclippedBoundsInRoot().top.value, 0.5f)
    }

    @Test
    fun linhasMinimasAcimaDoMaximoNaoQuebram() {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                CampoTexto("", {}, "Motivo", Modifier.testTag("minimo"), linhasMinimas = 3)
            }
        }
        assertTrue(alturaDaCaixa("minimo", "Motivo") > 70f)
    }

    @Test
    fun linhasMinimasZeroOuNegativaValemComoUma() {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                Column {
                    CampoTexto("", {}, "Zero", Modifier.testTag("zero"), linhasMinimas = 0)
                    CampoTexto("", {}, "Negativo", Modifier.testTag("negativo"), linhasMinimas = -2)
                }
            }
        }
        assertEquals(52f, alturaDaCaixa("zero", "Zero"), 0.5f)
        assertEquals(52f, alturaDaCaixa("negativo", "Negativo"), 0.5f)
    }

    /** Altura em dp da caixa de um campo sem ajuda: o campo inteiro menos o rótulo e os 6dp abaixo dele. */
    private fun alturaDaCaixa(tag: String, rotulo: String): Float {
        val campo = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        val textoDoRotulo = composeRule.onNodeWithText(rotulo, useUnmergedTree = true).getUnclippedBoundsInRoot()
        return (campo.height - textoDoRotulo.height).value - 6f
    }
}
