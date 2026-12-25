package br.com.tlmacedo.meuponto.presentation.screen.lixeira

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da Lixeira redesenhada (cartão neutro com linhas finas, aviso âmbar, retenção como linha informativa):
 * lista com itens, vazia e modo seleção, em Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/lixeira/`. Sem Hilt e sem diálogos (travam o
 * Robolectric): usa o corpo sem estado [LixeiraCorpo].
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class LixeiraCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravarTela(nome: String, fonte: Float, tema: String, estado: LixeiraUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    LixeiraCorpo(uiState = estado, onAction = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/lixeira/$nome.png")
    }

    private fun item(id: Long, dia: Int, hora: Int, minuto: Int, diasRestantes: Int) = PontoLixeiraItem(
        id = id,
        ponto = Ponto(
            id = id,
            empregoId = 1,
            dataHora = LocalDateTime.of(2026, 12, dia, hora, minuto),
            horaConsiderada = LocalTime.of(hora, minuto)
        ),
        nomeEmprego = "Prefeitura Municipal",
        diasRestantes = diasRestantes,
        expirandoEmBreve = diasRestantes <= 7
    )

    private val itens = listOf(
        item(1, 18, 8, 2, 2),
        item(2, 18, 12, 5, 5),
        item(3, 11, 17, 31, 19),
        item(4, 3, 8, 0, 28)
    )

    private val comItens = LixeiraUiState(pontosNaLixeira = itens)
    private val vazia = LixeiraUiState()
    private val selecao = LixeiraUiState(
        pontosNaLixeira = itens,
        modoSelecao = true,
        pontosSelecionados = setOf(1L, 2L)
    )

    @Test fun lista_escuro() = gravarTela("lista_escuro", 1f, "dark", comItens)

    @Test fun lista_claro() = gravarTela("lista_claro", 1f, "light", comItens)

    @Test fun lista_escuro_fonte2x() = gravarTela("lista_escuro_fonte2x", 2f, "dark", comItens)

    @Test fun lista_claro_fonte2x() = gravarTela("lista_claro_fonte2x", 2f, "light", comItens)

    @Test fun vazio_escuro() = gravarTela("vazio_escuro", 1f, "dark", vazia)

    @Test fun vazio_claro() = gravarTela("vazio_claro", 1f, "light", vazia)

    @Test fun vazio_escuro_fonte2x() = gravarTela("vazio_escuro_fonte2x", 2f, "dark", vazia)

    @Test fun vazio_claro_fonte2x() = gravarTela("vazio_claro_fonte2x", 2f, "light", vazia)

    @Test fun selecao_escuro() = gravarTela("selecao_escuro", 1f, "dark", selecao)

    @Test fun selecao_claro() = gravarTela("selecao_claro", 1f, "light", selecao)

    @Test fun selecao_escuro_fonte2x() = gravarTela("selecao_escuro_fonte2x", 2f, "dark", selecao)

    @Test fun selecao_claro_fonte2x() = gravarTela("selecao_claro_fonte2x", 2f, "light", selecao)
}
