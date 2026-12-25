package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas dos Gráficos do Ponto padronizados (cartões neutros, paleta por significado): Saldo do dia com valores
 * positivos e negativos, outro tipo (linha única), vazio, carregando e com aviso, em Escuro 1 e Claro, 360dp,
 * fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em `src/test/snapshots/graficos/`.
 * Sem Hilt, sem menu aberto. A janela é alta (h2600dp) para a coluna inteira caber na captura.
 * Os pontos são sintéticos: dezembro de 2026, saldo oscilando em torno de zero.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h2600dp-xxhdpi")
class GraficosCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val inicio = LocalDate.of(2026, 12, 1)

    /** Saldo diário sintético: positivos e negativos, e banco como soma acumulada. */
    private fun pontosSaldo(): List<PontoGraficoUi> {
        val saldos = listOf(
            -30, 45, 20, -65, 0, 0, 55, -25, 35, 80, 0, 0, -40, 15, 60,
            -85, 25, 0, 0, 30, 50, -20, 10, 45, 0, 0, 65, -10, 20, 40
        )
        var banco = 0
        return saldos.mapIndexed { i, saldo ->
            banco += saldo
            PontoGraficoUi(
                data = inicio.plusDays(i.toLong()), valorMinutos = saldo,
                trabalhadoMinutos = 460 + saldo, saldoMinutos = saldo, bancoMinutos = banco
            )
        }
    }

    private fun serieSaldo() =
        SerieGraficoUi(TipoGraficoUi.SALDO_DO_DIA, pontosSaldo(), referenciaPadraoMinutos = 0)

    private fun serieTrabalhado(): SerieGraficoUi {
        val pontos = pontosSaldo().map { it.copy(valorMinutos = it.trabalhadoMinutos, referenciaMinutos = 480) }
        return SerieGraficoUi(TipoGraficoUi.TRABALHADO_NO_DIA, pontos, referenciaPadraoMinutos = 480)
    }

    private fun estado(
        serie: SerieGraficoUi? = serieSaldo(),
        tipo: TipoGraficoUi = TipoGraficoUi.SALDO_DO_DIA,
        selecionar: Boolean = true,
        banco: Boolean = true,
        dadosReais: Boolean = true,
        carregandoTipo: Boolean = false
    ) = GraficosUiState(
        nomeEmprego = "Empresa Exemplo",
        bancoHorasHabilitado = banco,
        tipoGrafico = tipo,
        periodo = PeriodoGraficoUi(inicio, LocalDate.of(2026, 12, 31), ModoPeriodoGraficoUi.MES_RH),
        serie = serie,
        dadosReais = dadosReais,
        pontoSelecionado = if (selecionar) serie?.pontos?.getOrNull(15) else null,
        carregandoTipo = carregandoTipo
    )

    private fun gravarTela(nome: String, fonte: Float, tema: String, estado: GraficosUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    GraficosConteudo(
                        state = estado,
                        onSelecionarTipo = {}, onSelecionarModo = {}, onSelecionarPonto = {},
                        onPontoAnterior = {}, onPontoProximo = {}, onPeriodoAnterior = {}, onProximoPeriodo = {}
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/graficos/$nome.png")
    }

    @Test fun saldo_escuro() = gravarTela("saldo_escuro", 1f, "dark", estado())

    @Test fun saldo_claro() = gravarTela("saldo_claro", 1f, "light", estado())

    @Test fun trabalhado_escuro() =
        gravarTela("trabalhado_escuro", 1f, "dark", estado(serieTrabalhado(), TipoGraficoUi.TRABALHADO_NO_DIA, banco = false))

    @Test fun trabalhado_claro() =
        gravarTela("trabalhado_claro", 1f, "light", estado(serieTrabalhado(), TipoGraficoUi.TRABALHADO_NO_DIA, banco = false))

    @Test fun vazio_aviso_escuro() = gravarTela("vazio_aviso_escuro", 1f, "dark", estado(serie = null, dadosReais = false))

    @Test fun vazio_aviso_claro() = gravarTela("vazio_aviso_claro", 1f, "light", estado(serie = null, dadosReais = false))

    @Test fun carregando_escuro() = gravarTela("carregando_escuro", 1f, "dark", estado(carregandoTipo = true))

    @Test fun carregando_claro() = gravarTela("carregando_claro", 1f, "light", estado(carregandoTipo = true))

    @Test fun saldo_escuro_fonte2x() = gravarTela("saldo_escuro_fonte2x", 2f, "dark", estado())

    @Test fun saldo_claro_fonte2x() = gravarTela("saldo_claro_fonte2x", 2f, "light", estado())

    @Test fun trabalhado_claro_fonte2x() =
        gravarTela("trabalhado_claro_fonte2x", 2f, "light", estado(serieTrabalhado(), TipoGraficoUi.TRABALHADO_NO_DIA))

    @Test fun vazio_aviso_escuro_fonte2x() = gravarTela("vazio_aviso_escuro_fonte2x", 2f, "dark", estado(serie = null, dadosReais = false))

    @Test fun carregando_claro_fonte2x() = gravarTela("carregando_claro_fonte2x", 2f, "light", estado(carregandoTipo = true))
}
