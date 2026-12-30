package br.com.tlmacedo.meuponto.presentation.screen.home.captura

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ConflitoIntervalo
import br.com.tlmacedo.meuponto.presentation.components.AvisoRegistroDialog
import br.com.tlmacedo.meuponto.presentation.screen.home.AvisoRegistro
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
import java.time.LocalDateTime
import java.time.LocalTime

/** Capturas dos avisos de registro (tema escuro, 360dp, fonte normal e 2.0×). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class AvisoRegistroCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val conflito = ConflitoIntervalo(
        Ponto(
            id = 1, empregoId = 1, dataHora = LocalDateTime.of(2026, 10, 12, 13, 0),
            horaConsiderada = LocalDateTime.of(2026, 10, 12, 13, 0).toLocalTime()
        ),
        TipoPonto.ENTRADA, 3
    )

    private fun capturar(nome: String, aviso: AvisoRegistro, fonte: Float = 1f) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") { AvisoRegistroDialog(aviso, {}, {}, {}) }
        }
        composeRule.onNode(isDialog()).captureRoboImage("src/test/snapshots/$nome.png")
    }

    private val intervalo
        get() = AvisoRegistro.IntervaloMinimo(conflito, LocalDateTime.of(2026, 10, 12, 13, 3))

    @Test
    fun avisoIntervaloMinimo() = capturar("aviso_intervalo_minimo", intervalo)

    @Test
    fun avisoIntervaloMinimo_fonteGrande() = capturar("aviso_intervalo_minimo_fonte2", intervalo, 2f)

    private val tela = LocalDate.of(2026, 10, 11)

    @Test
    fun avisoDataDivergente() = capturar(
        "aviso_data_divergente",
        AvisoRegistro.DataDivergente(tela, tela.plusDays(1), LocalTime.of(17, 31))
    )

    @Test
    fun avisoDiaSeguinte_fonteGrande() = capturar(
        "aviso_dia_seguinte_fonte2",
        AvisoRegistro.DiaSeguinte(tela.plusDays(1), tela, LocalTime.of(0, 40)),
        2f
    )

    @Test
    fun avisoDataFutura() = capturar("aviso_data_futura", AvisoRegistro.DataFutura(tela))

    @Test
    fun avisoDatasNoLote_fonteGrande() = capturar(
        "aviso_datas_no_lote_fonte2",
        AvisoRegistro.DatasNoLote(emptyList(), listOf(tela.minusDays(1), tela), tela.plusDays(1)),
        2f
    )

    @Test
    fun avisoDataDeOutroAno() = capturar(
        "aviso_data_outro_ano",
        AvisoRegistro.DataDivergente(tela.minusYears(1), tela, LocalTime.of(17, 31))
    )
}
