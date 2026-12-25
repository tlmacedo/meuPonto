package br.com.tlmacedo.meuponto.presentation.screen.settings.update

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.presentation.startup.ManualUpdateCheckUiState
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
 * Capturas da Atualização de software padronizada: nunca verificou, sem atualização, com atualização e
 * verificando, em Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/atualizacao_software/`. Sem Hilt e sem diálogos: usa [AtualizacaoSoftwareConteudo].
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class AtualizacaoSoftwareCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravarTela(nome: String, fonte: Float, tema: String, verificacao: ManualUpdateCheckUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AtualizacaoSoftwareConteudo(
                        versaoInstalada = "1.2.40",
                        buildInstalado = 40,
                        verificacao = verificacao,
                        procurando = verificacao.isChecking,
                        onProcurar = {},
                        onAbrirLoja = {}
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/atualizacao_software/$nome.png")
    }

    private companion object {
        // 21/12/2026 09:14 (valor fixo; o fuso do teste pode deslocar a hora, sem importar para o visual).
        const val MOMENTO = 1_797_840_840_000L
    }

    private val nunca = ManualUpdateCheckUiState()
    private val sem_atualizacao = ManualUpdateCheckUiState(sourceLabel = "Play Store", checkedVersionCode = 40, checkedVersionName = "1.2.40", checkedAtMillis = MOMENTO)
    private val com_atualizacao = ManualUpdateCheckUiState(sourceLabel = "Firebase Remote Config", checkedVersionCode = 41, checkedVersionName = "1.2.41", checkedAtMillis = MOMENTO)
    private val verificando = ManualUpdateCheckUiState(isChecking = true, sourceLabel = "Play Store", checkedVersionCode = 40, checkedVersionName = "1.2.40", checkedAtMillis = MOMENTO)

    @Test fun nunca_escuro() = gravarTela("nunca_escuro", 1f, "dark", nunca)

    @Test fun nunca_escuro_fonte2x() = gravarTela("nunca_escuro_fonte2x", 2f, "dark", nunca)

    @Test fun nunca_claro() = gravarTela("nunca_claro", 1f, "light", nunca)

    @Test fun nunca_claro_fonte2x() = gravarTela("nunca_claro_fonte2x", 2f, "light", nunca)

    @Test fun sem_atualizacao_escuro() = gravarTela("sem_atualizacao_escuro", 1f, "dark", sem_atualizacao)

    @Test fun sem_atualizacao_escuro_fonte2x() = gravarTela("sem_atualizacao_escuro_fonte2x", 2f, "dark", sem_atualizacao)

    @Test fun sem_atualizacao_claro() = gravarTela("sem_atualizacao_claro", 1f, "light", sem_atualizacao)

    @Test fun sem_atualizacao_claro_fonte2x() = gravarTela("sem_atualizacao_claro_fonte2x", 2f, "light", sem_atualizacao)

    @Test fun com_atualizacao_escuro() = gravarTela("com_atualizacao_escuro", 1f, "dark", com_atualizacao)

    @Test fun com_atualizacao_escuro_fonte2x() = gravarTela("com_atualizacao_escuro_fonte2x", 2f, "dark", com_atualizacao)

    @Test fun com_atualizacao_claro() = gravarTela("com_atualizacao_claro", 1f, "light", com_atualizacao)

    @Test fun com_atualizacao_claro_fonte2x() = gravarTela("com_atualizacao_claro_fonte2x", 2f, "light", com_atualizacao)

    @Test fun verificando_escuro() = gravarTela("verificando_escuro", 1f, "dark", verificando)

    @Test fun verificando_escuro_fonte2x() = gravarTela("verificando_escuro_fonte2x", 2f, "dark", verificando)

    @Test fun verificando_claro() = gravarTela("verificando_claro", 1f, "light", verificando)

    @Test fun verificando_claro_fonte2x() = gravarTela("verificando_claro_fonte2x", 2f, "light", verificando)
}
