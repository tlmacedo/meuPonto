package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da Aparência redesenhada (cartão neutro com seções recolhíveis, LinhaSwitch, CampoTexto, seletor de tema
 * com amostras e barra de prévia): Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/aparencia/`. Sem Hilt: usa [AparenciaConteudo].
 * Não captura diálogos nem campos com foco automático (travam o Robolectric).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class AparenciaCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravarTela(
        nome: String,
        fonte: Float,
        tema: String,
        estado: AparenciaUiState,
        secoes: Set<SecaoAparencia> = setOf(SecaoAparencia.PERSONALIZACAO, SecaoAparencia.SPLASH),
    ) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AparenciaConteudo(
                        uiState = estado, onAction = {}, alvoBusca = null, alvoDestacado = null,
                        materialYouDisponivel = true, secoesIniciais = secoes,
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/aparencia/$nome.png")
    }

    private val base = AparenciaUiState(
        isLoading = false, temaSelecionado = "dark", apelidoUsuario = "thiago", apelidoUsuarioSalvo = "thiago",
    )
    private val temaAberto = base.copy(temaExpandido = true, temaEmPrevia = "light")
    private val outrasSecoes = setOf(SecaoAparencia.TURNOS, SecaoAparencia.MATERIAL_YOU, SecaoAparencia.ACESSIBILIDADE)

    @Test fun escuro_topo() = gravarTela("escuro_topo", 1f, "dark", base)

    @Test fun claro_topo() = gravarTela("claro_topo", 1f, "light", base)

    @Test fun escuro_tema_previa() = gravarTela("escuro_tema_previa", 1f, "dark", temaAberto, emptySet())

    @Test fun claro_tema_previa() = gravarTela("claro_tema_previa", 1f, "light", temaAberto, emptySet())

    @Test fun escuro_turnos_material_acessibilidade() =
        gravarTela("escuro_turnos_material_acessibilidade", 1f, "dark", base, outrasSecoes)

    @Test fun claro_turnos_material_acessibilidade() =
        gravarTela("claro_turnos_material_acessibilidade", 1f, "light", base, outrasSecoes)

    @Test fun escuro_topo_fonte2x() = gravarTela("escuro_topo_fonte2x", 2f, "dark", base)

    @Test fun claro_tema_previa_fonte2x() = gravarTela("claro_tema_previa_fonte2x", 2f, "light", temaAberto, emptySet())
}
