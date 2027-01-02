package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Capturas da janela de excluir ponto (mockup 5). Dados fictícios.
 *
 * - `meio_*`: o miolo ([ExclusaoConteudo]) a 360dp, numa moldura de teste com a largura aproximada da janela, sem
 *   título nem botões. No Robolectric, AlertDialog com campo de texto não fica ocioso se o menor lado tem menos de 600dp, nem com o
 *   relógio do teste parado (ver DocumentosFeriasCapturaTest).
 * - `janela_*`: a janela real, inteira, em 800dp; a de fonte 2,0× é baixa para mostrar o meio rolando com os
 *   botões à vista.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h760dp-xxhdpi")
class ExcluirPontoCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ponto = Ponto(
        id = 7,
        empregoId = 5,
        dataHora = LocalDateTime.of(2026, 10, 12, 8, 2),
        horaConsiderada = LocalTime.of(8, 2)
    )

    private fun meio(nome: String, tema: String, motivo: String = "", fonte: Float = 1f) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Box(Modifier.padding(24.dp)) {
                        ExclusaoConteudo(ponto, "Entrada", motivo, onMotivoChange = {}, habilitado = true)
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("$DIRETORIO/meio_$nome.png")
    }

    private fun janela(nome: String, tema: String, motivo: String = "", fonte: Float = 1f) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                ExclusaoModal(ponto, "Entrada", onDismiss = {}, onConfirmar = {})
            }
        }
        if (motivo.isNotEmpty()) {
            composeRule.onNode(hasSetTextAction()).performTextInput(motivo)
            // Sem isto a captura sai com o quadro anterior à digitação (campo vazio).
            composeRule.waitForIdle()
            ShadowLooper.idleMainLooper(200, TimeUnit.MILLISECONDS)
        }
        composeRule.onNode(isDialog()).captureRoboImage("$DIRETORIO/janela_$nome.png")
    }

    @Test
    fun meio_vazio_escuro() = meio("vazio_escuro", "dark")

    @Test
    fun meio_vazio_claro() = meio("vazio_claro", "light")

    @Test
    fun meio_motivoCurto_escuro() = meio("motivo_curto_escuro", "dark", "Dup")

    @Test
    fun meio_motivoCurto_claro() = meio("motivo_curto_claro", "light", "Dup")

    @Test
    fun meio_preenchido_escuro() = meio("preenchido_escuro", "dark", MOTIVO)

    @Test
    fun meio_preenchido_escuro_fonte2x() = meio("preenchido_escuro_fonte2x", "dark", MOTIVO, 2f)

    @Test
    @Config(qualifiers = TELA_LARGA)
    fun janela_vazia_escuro() = janela("vazia_escuro", "dark")

    @Test
    @Config(qualifiers = TELA_LARGA)
    fun janela_motivoCurto_claro() = janela("motivo_curto_claro", "light", "Dup")

    @Test
    @Config(qualifiers = TELA_LARGA)
    fun janela_preenchida_escuro() = janela("preenchida_escuro", "dark", MOTIVO)

    @Test
    @Config(qualifiers = "w800dp-h610dp-xhdpi")
    fun janela_baixa_escuro_fonte2x() = janela("baixa_escuro_fonte2x", "dark", MOTIVO_LONGO, 2f)

    private companion object {
        const val DIRETORIO = "src/test/snapshots/excluir-ponto"
        const val TELA_LARGA = "w800dp-h760dp-xhdpi"
        const val MOTIVO = "Registro em duplicidade"
        const val MOTIVO_LONGO = "Registro em duplicidade\nBati duas vezes\nno mesmo horário\npor engano"
    }
}
