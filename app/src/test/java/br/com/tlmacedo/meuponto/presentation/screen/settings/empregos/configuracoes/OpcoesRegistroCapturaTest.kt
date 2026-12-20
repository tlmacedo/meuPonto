package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.presentation.components.campos.TemaDeCaptura
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas das Opções de registro (cartões por grupo, interruptores padrão, linha "Local de trabalho" e tolerância
 * como campo): Escuro 1 (tema "dark"), 360dp, fonte 1.0× e 2.0×, fechada, aberta e com 1 alteração não salva.
 * Gravar com `-Proborazzi.test.record=true`; saída em `src/test/snapshots/opcoes-registro/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h2800dp-xxhdpi")
class OpcoesRegistroCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val valores = OpcoesRegistroValores(
        habilitarNsr = true, nsrObrigatorio = true,
        habilitarLocalizacao = true, localizacaoAutomatica = true, exibirLocalizacaoDetalhes = true,
        fotoHabilitada = true,
        comentarioHabilitado = true, comentarioObrigatorioHoraExtra = true, limiteHoraExtraSemComentario = 15,
    )

    private val base = OpcoesRegistroUiState(
        nomeEmprego = "SIDIA", valores = valores, salvo = valores,
        latitude = -3.1, longitude = -60.0, raioGeofencing = 200,
    )

    private val todasAbertas = base.copy(secoesAbertas = SecaoOpcoes.entries.toSet())

    private fun gravar(nome: String, fonte: Float = 1f, ui: OpcoesRegistroUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            TemaDeCaptura("dark") { Conteudo(ui) }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/opcoes-registro/$nome.png")
    }

    @Composable
    private fun Conteudo(ui: OpcoesRegistroUiState) = OpcoesRegistroContent(uiState = ui, onAction = {})

    @Test fun fechada() = gravar("fechada", ui = base)

    @Test fun aberta() = gravar("aberta", ui = todasAbertas)

    @Test fun aberta_fonte2x() = gravar("aberta_fonte2x", fonte = 2f, ui = todasAbertas)

    @Test
    fun uma_alteracao() = gravar(
        "uma_alteracao",
        ui = todasAbertas.copy(valores = valores.copy(limiteHoraExtraSemComentario = 30)),
    )

    @Test
    fun uma_alteracao_fonte2x() = gravar(
        "uma_alteracao_fonte2x", fonte = 2f,
        ui = todasAbertas.copy(valores = valores.copy(limiteHoraExtraSemComentario = 30)),
    )
}
