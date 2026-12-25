package br.com.tlmacedo.meuponto.presentation.screen.relatorios

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarRelatorioMensalUseCase.TipoRelatorio
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.YearMonth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas do conteúdo de Relatórios (Espelho de Ponto): Período RH, Ciclo e exportando PDF, em Escuro 1 e Claro,
 * 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em `src/test/snapshots/relatorios/`.
 * Sem Hilt, sem launchers e sem diálogos.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class RelatoriosCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val periodoRh = RelatoriosUiState(mesSelecionado = YearMonth.of(2026, 12), empregoNome = "Empresa Exemplo")
    private val ciclo = periodoRh.copy(tipoRelatorio = TipoRelatorio.CICLO_BANCO_HORAS)
    private val exportando = periodoRh.copy(exportandoTipo = TipoExportacaoRelatorio.PDF)

    private fun gravar(nome: String, fonte: Float, tema: String, estado: RelatoriosUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    RelatoriosConteudo(
                        uiState = estado, onTipoSelecionado = {}, onMesAnterior = {}, onMesSeguinte = {},
                        onExportarPdf = {}, onExportarCsv = {}
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/relatorios/$nome.png")
    }

    @Test fun periodo_rh_escuro() = gravar("periodo_rh_escuro", 1f, "dark", periodoRh)
    @Test fun periodo_rh_claro() = gravar("periodo_rh_claro", 1f, "light", periodoRh)
    @Test fun ciclo_escuro() = gravar("ciclo_escuro", 1f, "dark", ciclo)
    @Test fun ciclo_claro() = gravar("ciclo_claro", 1f, "light", ciclo)
    @Test fun exportando_escuro() = gravar("exportando_escuro", 1f, "dark", exportando)
    @Test fun exportando_claro() = gravar("exportando_claro", 1f, "light", exportando)
    @Test fun periodo_rh_escuro_fonte2x() = gravar("periodo_rh_escuro_fonte2x", 2f, "dark", periodoRh)
    @Test fun periodo_rh_claro_fonte2x() = gravar("periodo_rh_claro_fonte2x", 2f, "light", periodoRh)
    @Test fun ciclo_escuro_fonte2x() = gravar("ciclo_escuro_fonte2x", 2f, "dark", ciclo)
    @Test fun ciclo_claro_fonte2x() = gravar("ciclo_claro_fonte2x", 2f, "light", ciclo)
    @Test fun exportando_escuro_fonte2x() = gravar("exportando_escuro_fonte2x", 2f, "dark", exportando)
    @Test fun exportando_claro_fonte2x() = gravar("exportando_claro_fonte2x", 2f, "light", exportando)
}
