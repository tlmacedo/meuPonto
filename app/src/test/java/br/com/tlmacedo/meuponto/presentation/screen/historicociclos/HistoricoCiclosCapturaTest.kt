package br.com.tlmacedo.meuponto.presentation.screen.historicociclos

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.CicloBancoHoras
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.domain.model.TipoFechamento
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
 * Capturas do Histórico de ciclos redesenhado (cartões neutros, linhas finas): lista, ciclo atual aberto,
 * ciclo fechado aberto e vazio, em Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/historico_ciclos/`. Sem Hilt e sem diálogos.
 * Datas fixas no passado: o aviso "Faltam N dias" depende do relógio e por isso não aparece nas capturas.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class HistoricoCiclosCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun fechado(inicio: LocalDate, fim: LocalDate, saldo: Int, obs: String? = null) = CicloBancoHoras(
        dataInicio = inicio, dataFim = fim, saldoAtualMinutos = saldo,
        fechamento = FechamentoPeriodo(
            empregoId = 1, dataFechamento = fim, dataInicioPeriodo = inicio, dataFimPeriodo = fim,
            saldoAnteriorMinutos = saldo, tipo = TipoFechamento.BANCO_HORAS, observacao = obs,
        ),
    )

    private val ciclos = listOf(
        CicloBancoHoras(LocalDate.of(2020, 10, 1), LocalDate.of(2021, 3, 31), saldoAtualMinutos = 760, isCicloAtual = true),
        fechado(LocalDate.of(2020, 4, 1), LocalDate.of(2020, 9, 30), 495, "Horas pagas na folha"),
        fechado(LocalDate.of(2019, 10, 1), LocalDate.of(2020, 3, 31), -150),
        fechado(LocalDate.of(2019, 4, 1), LocalDate.of(2019, 9, 30), 0),
    )

    private val extremos = ExtremosSaldoCiclo(
        dataMaisNegativo = LocalDate.of(2020, 6, 8), saldoMaisNegativoMinutos = -130,
        dataMaisPositivo = LocalDate.of(2020, 8, 21), saldoMaisPositivoMinutos = 165,
    )

    private fun estado(expandido: Int? = null, lista: List<CicloBancoHoras> = ciclos) = HistoricoCiclosUiState(
        ciclos = lista, cicloExpandido = expandido, isLoading = false, empregoNome = "Empresa Exemplo",
        extremosPorCiclo = mapOf(0 to extremos, 1 to extremos),
    )

    private fun gravarTela(nome: String, fonte: Float, tema: String, estado: HistoricoCiclosUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HistoricoCiclosCorpo(uiState = estado, onToggleCiclo = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/historico_ciclos/$nome.png")
    }

    @Test fun lista_escuro() = gravarTela("lista_escuro", 1f, "dark", estado())

    @Test fun lista_claro() = gravarTela("lista_claro", 1f, "light", estado())

    @Test fun atual_aberto_escuro() = gravarTela("atual_aberto_escuro", 1f, "dark", estado(expandido = 0))

    @Test fun atual_aberto_claro() = gravarTela("atual_aberto_claro", 1f, "light", estado(expandido = 0))

    @Test fun fechado_aberto_escuro() = gravarTela("fechado_aberto_escuro", 1f, "dark", estado(expandido = 1))

    @Test fun fechado_aberto_claro() = gravarTela("fechado_aberto_claro", 1f, "light", estado(expandido = 1))

    @Test fun vazio_escuro() = gravarTela("vazio_escuro", 1f, "dark", estado(lista = emptyList()))

    @Test fun vazio_claro() = gravarTela("vazio_claro", 1f, "light", estado(lista = emptyList()))

    @Test fun lista_escuro_fonte2x() = gravarTela("lista_escuro_fonte2x", 2f, "dark", estado())

    @Test fun lista_claro_fonte2x() = gravarTela("lista_claro_fonte2x", 2f, "light", estado())

    @Test fun atual_aberto_escuro_fonte2x() = gravarTela("atual_aberto_escuro_fonte2x", 2f, "dark", estado(expandido = 0))

    @Test fun fechado_aberto_claro_fonte2x() = gravarTela("fechado_aberto_claro_fonte2x", 2f, "light", estado(expandido = 1))

    @Test fun vazio_escuro_fonte2x() = gravarTela("vazio_escuro_fonte2x", 2f, "dark", estado(lista = emptyList()))
}
