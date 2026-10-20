package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onAllNodesWithText
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class AusenciaBannerDocumentosTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun ausencia(tipo: TipoAusencia) = Ausencia(
        id = 7,
        empregoId = 1,
        tipo = tipo,
        dataInicio = LocalDate.of(2026, 10, 19),
        dataFim = LocalDate.of(2026, 10, 30)
    )

    private fun mostrar(
        tipo: TipoAusencia,
        quantidade: Int = 0,
        aoAbrir: (() -> Unit)? = null
    ) {
        composeRule.setContent {
            MeuPontoTheme {
                AusenciaBanner(
                    ausencia = ausencia(tipo),
                    quantidadeDocumentos = quantidade,
                    onAbrirDocumentos = aoAbrir
                )
            }
        }
    }

    @Test
    fun `ferias com documentos mostra o icone e o contador`() {
        mostrar(TipoAusencia.Ferias, quantidade = 2, aoAbrir = {})

        composeRule.onNodeWithContentDescription("Documentos das férias, 2 documentos").assertIsDisplayed()
        composeRule.onAllNodesWithText("2").assertCountEquals(1)
    }

    @Test
    fun `ferias com um documento fala no singular`() {
        mostrar(TipoAusencia.Ferias, quantidade = 1, aoAbrir = {})
        composeRule.onNodeWithContentDescription("Documentos das férias, 1 documento").assertIsDisplayed()
    }

    @Test
    fun `ferias sem documentos mostra o icone sem contador`() {
        mostrar(TipoAusencia.Ferias, quantidade = 0, aoAbrir = {})

        composeRule.onNodeWithContentDescription("Documentos das férias, nenhum documento").assertIsDisplayed()
        composeRule.onAllNodesWithText("0").assertCountEquals(0)
    }

    @Test
    fun `tocar no icone chama onAbrirDocumentos`() {
        var abriu = 0
        mostrar(TipoAusencia.Ferias, quantidade = 2, aoAbrir = { abriu++ })

        composeRule.onNodeWithContentDescription("Documentos das férias, 2 documentos").performClick()

        assertThat(abriu).isEqualTo(1)
    }

    @Test
    fun `sem onAbrirDocumentos nao mostra icone de documentos`() {
        mostrar(TipoAusencia.Ferias, quantidade = 2, aoAbrir = null)
        composeRule.onAllNodesWithContentDescription("Documentos das férias", substring = true)
            .assertCountEquals(0)
    }

    @Test
    fun `outros tipos de ausencia nao ganham icone de documentos`() {
        mostrar(TipoAusencia.Folga, quantidade = 2, aoAbrir = {})
        composeRule.onAllNodesWithContentDescription("Documentos das férias", substring = true)
            .assertCountEquals(0)
    }
}
