package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Capturas da tela Gerenciar Empregos redesenhada (cartões neutros, menu ⋮, sem arrastar): Escuro 1 (tema "dark"),
 * 360dp, fonte 1.0× e 2.0×, com um emprego em uso, outro ativo e um arquivado com a seção aberta. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/gerenciar-empregos/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class GerenciarEmpregosCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val estado = GerenciarEmpregosUiState(
        isLoading = false,
        empregos = listOf(
            Emprego(
                id = 1, nome = "SIDIA Instituto de Ciência e Tecnologia",
                dataInicioTrabalho = LocalDate.of(2021, 11, 10)
            ),
            Emprego(id = 2, nome = "Acme Consultoria", dataInicioTrabalho = LocalDate.of(2025, 3, 1)),
        ),
        empregoAtivoId = 1,
        mostrarArquivados = true,
        empregosArquivados = listOf(
            Emprego(id = 3, nome = "Empresa Antiga S.A.", arquivado = true, dataInicioTrabalho = LocalDate.of(2018, 2, 5))
        ),
    )

    private fun gravar(nome: String, fonte: Float, ui: GerenciarEmpregosUiState = estado) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                GerenciarEmpregosContent(
                    uiState = ui, onNavigateBack = {}, onNavigateToEmpregoSettings = {},
                    onNavigateToNovoEmprego = {}, onAction = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/gerenciar-empregos/$nome.png")
    }

    @Test fun lista() = gravar("lista", 1f)

    @Test fun lista_fonte2x() = gravar("lista_fonte2x", 2f)

    @Test fun arquivados_recolhidos() = gravar("arquivados_recolhidos", 1f, estado.copy(mostrarArquivados = false))

    @Test fun iniciais_usam_ate_duas_palavras() {
        assertEquals("AC", iniciais("Acme Consultoria"))
        assertEquals("S", iniciais("SIDIA"))
        assertEquals("", iniciais("  "))
    }
}
