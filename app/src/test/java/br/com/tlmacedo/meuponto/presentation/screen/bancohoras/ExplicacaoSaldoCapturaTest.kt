package br.com.tlmacedo.meuponto.presentation.screen.bancohoras

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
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
 * Capturas da tela "Como foi calculado?" (cartões neutros, ícones neutros, hoje em degrau de superfície),
 * 360dp, Escuro 1 e Claro, fonte 1× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/explicacao_saldo/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h1000dp-xxhdpi")
class ExplicacaoSaldoCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val hoje = LocalDate.of(2026, 12, 16)

    private fun dia(
        d: Int, trab: Int, prev: Int, saldo: Int,
        tipo: TipoAusencia? = null, motivo: String? = null, futuro: Boolean = false
    ) = ExplicacaoDiaUI(
        data = LocalDate.of(2026, 12, d), minutosTrabalhados = trab, minutosPrevistos = prev,
        saldoDiaMinutos = saldo, tipoAusencia = tipo, motivo = motivo, isFuturo = futuro, isDiaUtil = true
    )

    private val dias = listOf(
        dia(11, 501, 480, 21),
        dia(14, 440, 480, -40),
        dia(15, 0, 0, 0, TipoAusencia.Ferias, "Férias"),
        dia(16, 480, 480, 0),
        dia(17, 0, 0, 0, TipoAusencia.Atestado, "Consulta médica"),
        dia(18, 0, 480, 0, futuro = true)
    )

    private fun estado(saldo: Int, carregando: Boolean = false, erro: String? = null, lista: List<ExplicacaoDiaUI> = dias) =
        ExplicacaoSaldoUiState(
            carregando = carregando, dias = lista, saldoTotalMinutos = saldo,
            nomeEmprego = "Sidia Instituto de Ciência e Tecnologia", erro = erro
        )

    private fun gravar(nome: String, fonte: Float, tema: String, ui: ExplicacaoSaldoUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                ExplicacaoSaldoContent(
                    uiState = ui, logo = null, onNavigateBack = {}, onTentarNovamente = {}, hoje = hoje
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/explicacao_saldo/$nome.png")
    }

    @Test fun escuro() = gravar("escuro", 1f, "dark", estado(125))

    @Test fun claro_negativo() = gravar("claro_negativo", 1f, "light", estado(-95))

    @Config(qualifiers = "pt-rBR-w360dp-h2000dp-xxhdpi")
    @Test fun escuro_fonte2x() = gravar("escuro_fonte2x", 2f, "dark", estado(125))

    @Config(qualifiers = "pt-rBR-w360dp-h2000dp-xxhdpi")
    @Test fun claro_fonte2x() = gravar("claro_fonte2x", 2f, "light", estado(-95))

    @Test fun erro_sem_mensagem() =
        gravar("erro_sem_mensagem", 1f, "dark", estado(0, lista = emptyList()))

    @Test fun carregando() = gravar("carregando", 1f, "light", estado(0, carregando = true, lista = emptyList()))
}
