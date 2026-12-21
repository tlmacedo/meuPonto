package br.com.tlmacedo.meuponto.presentation.modais

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ModoLote
import br.com.tlmacedo.meuponto.presentation.screen.pendencias.LoteConteudo
import br.com.tlmacedo.meuponto.presentation.screen.pendencias.LoteState
import br.com.tlmacedo.meuponto.presentation.screen.settings.main.components.TrocarEmpregoConteudo
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Capturas das folhas "Trocar emprego ativo" e "Resolver em lote" no padrão dos modais, 360dp, escuro, fonte 1.0× e
 * 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em `src/test/snapshots/modais/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h1000dp-xxhdpi")
class ModaisCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val empregos = listOf(
        Emprego(id = 1, nome = "Sidia", razaoSocial = "Instituto de Ciência e Tecnologia"),
        Emprego(id = 2, nome = "Consultoria TM", razaoSocial = "Meio período"),
        Emprego(id = 3, nome = "Empresa AB")
    )

    private val lote = LoteState(
        inicio = LocalDate.of(2026, 12, 1),
        fim = LocalDate.of(2026, 12, 20),
        motivo = "",
        modo = ModoLote.JUSTIFICATIVA
    )

    @Composable
    private fun Folha(conteudo: @Composable () -> Unit) {
        MeuPontoTheme(temaForcado = "dark") {
            // Mesma superfície e cor de conteúdo que a ThemedModalBottomSheet entrega à folha.
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(Modifier.padding(top = 16.dp)) { conteudo() }
            }
        }
    }

    private fun gravar(nome: String, fonte: Float, conteudo: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent { Folha(conteudo) }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/modais/$nome.png")
    }

    private val trocar: @Composable () -> Unit = {
        TrocarEmpregoConteudo(empregos, 1L, {}, {}, {})
    }
    private val resolver: @Composable () -> Unit = { LoteConteudo(lote, false, {}) }

    @Test fun trocar_emprego_escuro() = gravar("trocar_emprego_escuro", 1f, trocar)

    @Config(qualifiers = "pt-rBR-w360dp-h1800dp-xxhdpi")
    @Test fun trocar_emprego_escuro_fonte2x() = gravar("trocar_emprego_escuro_fonte2x", 2f, trocar)

    @Test fun trocar_emprego_vazio_escuro() =
        gravar("trocar_emprego_vazio_escuro", 1f) { TrocarEmpregoConteudo(emptyList(), null, {}, {}, {}) }

    @Test fun resolver_lote_escuro() = gravar("resolver_lote_escuro", 1f, resolver)

    @Config(qualifiers = "pt-rBR-w360dp-h1800dp-xxhdpi")
    @Test fun resolver_lote_escuro_fonte2x() = gravar("resolver_lote_escuro_fonte2x", 2f, resolver)
}
