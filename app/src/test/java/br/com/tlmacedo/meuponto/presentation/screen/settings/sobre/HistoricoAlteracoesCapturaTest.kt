package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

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
 * Capturas do Histórico de alterações (seções recolhíveis num cartão neutro), com os dados reais, em Escuro 1
 * e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/historico_alteracoes/`. Sem Hilt.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class HistoricoAlteracoesCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravar(nome: String, fonte: Float, tema: String, abertas: Set<String>? = null) {
        RuntimeEnvironment.setFontScale(fonte)
        val versoes = HistoricoAlteracoesData.versoes
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HistoricoAlteracoesConteudo(
                        versoes = versoes,
                        onNavigateToGuiaRecurso = {},
                        versoesAbertasIniciais = abertas ?: versoes.take(1).map { it.versionName }.toSet()
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/historico_alteracoes/$nome.png")
    }

    // Duas versões abertas ao mesmo tempo (decisão 8: várias podem ficar abertas).
    private val duasAbertas get() = HistoricoAlteracoesData.versoes.take(2).map { it.versionName }.toSet()

    @Test fun recente_aberta_escuro() = gravar("recente_aberta_escuro", 1f, "dark")

    @Test fun recente_aberta_claro() = gravar("recente_aberta_claro", 1f, "light")

    @Test fun duas_abertas_escuro() = gravar("duas_abertas_escuro", 1f, "dark", duasAbertas)

    @Test fun todas_fechadas_claro() = gravar("todas_fechadas_claro", 1f, "light", emptySet())

    @Test fun recente_aberta_escuro_fonte2x() = gravar("recente_aberta_escuro_fonte2x", 2f, "dark")

    @Test fun duas_abertas_claro_fonte2x() = gravar("duas_abertas_claro_fonte2x", 2f, "light", duasAbertas)
}
