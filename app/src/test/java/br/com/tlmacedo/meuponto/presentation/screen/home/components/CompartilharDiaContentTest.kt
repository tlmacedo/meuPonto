package br.com.tlmacedo.meuponto.presentation.screen.home.components

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Comportamento da folha "Compartilhar o dia": caixas, prévia, botão e comprovantes sem fotos. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class CompartilharDiaContentTest {

    @get:Rule
    val compose = createComposeRule()

    private fun mostrar(
        opcoes: OpcoesCompartilhamentoDia = OpcoesCompartilhamentoDia(),
        fotos: Int = 3,
        previa: String = "Ponto de 10/11/2026 (terça)",
        aoAlterar: (OpcoesCompartilhamentoDia) -> Unit = {},
        aoCompartilhar: () -> Unit = {}
    ) {
        compose.setContent {
            MeuPontoTheme(temaForcado = "light", estiloVisualForcado = "material3") {
                CompartilharDiaContent(
                    dataTitulo = "terça, 10 de novembro de 2026",
                    opcoes = opcoes,
                    quantidadeFotos = fotos,
                    previa = previa,
                    aoAlterarOpcoes = aoAlterar,
                    aoCompartilhar = aoCompartilhar
                )
            }
        }
    }

    @Test
    fun `tocar em Saldo do dia liga so essa caixa`() {
        var recebido: OpcoesCompartilhamentoDia? = null
        mostrar(aoAlterar = { recebido = it })
        compose.onNodeWithText("Saldo do dia").performScrollTo().performClick()
        assertThat(recebido).isEqualTo(OpcoesCompartilhamentoDia().copy(saldoDia = true))
    }

    @Test
    fun `botao Compartilhar chama o envio`() {
        var chamou = false
        mostrar(aoCompartilhar = { chamou = true })
        compose.onNodeWithText("Compartilhar").performClick()
        assertThat(chamou).isTrue()
    }

    @Test
    fun `sem fotos a caixa de comprovantes fica desativada e avisa`() {
        var chamou = false
        mostrar(fotos = 0, aoAlterar = { chamou = true })
        compose.onNodeWithText("Comprovantes (sem fotos)").performScrollTo().assertIsNotEnabled()
        assertThat(chamou).isFalse()
    }

    @Test
    fun `com fotos mostra a quantidade e a previa do texto`() {
        mostrar(fotos = 3, previa = "Trabalhado: 04h 32min")
        compose.onNodeWithText("Comprovantes (3 fotos)").assertExists()
        compose.onNodeWithText("Trabalhado: 04h 32min").assertExists()
    }
}
