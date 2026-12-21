package br.com.tlmacedo.meuponto.presentation.screen.home.captura

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ProximoPonto
import br.com.tlmacedo.meuponto.presentation.components.RegistrarPontoModal
import br.com.tlmacedo.meuponto.presentation.screen.home.RegistrarPontoModalState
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

/** Capturas do modal de registro inteiro: hoje, dia anterior e "do dia seguinte". */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class RegistrarPontoModalCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val hoje = LocalDate.of(2026, 10, 12)

    private fun capturar(
        nome: String,
        competencia: LocalDate,
        dataHora: LocalDateTime,
        fonte: Float = 1f,
        campos: Boolean = false
    ) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                RegistrarPontoModal(
                    state = RegistrarPontoModalState(
                        dataHora = dataHora,
                        dataCompetencia = competencia,
                        nsrAutoFilled = campos
                    ),
                    proximoTipo = ProximoPonto(isEntrada = false, descricao = "Saída", indice = 1),
                    nsrHabilitado = campos,
                    tipoNsr = TipoNsr.NUMERICO,
                    fotoHabilitada = true,
                    fotoObrigatoria = false,
                    ocrHabilitado = true,
                    configLocalizacaoHabilitada = false,
                    comentarioHabilitado = campos,
                    comentarioObrigatorio = false,
                    onNsrChange = {},
                    onObservacaoChange = {},
                    onCapturarFoto = {},
                    onRemoverFoto = {},
                    onReprocessarOcr = {},
                    onCapturarLocalizacao = {},
                    onAbrirTimePicker = {},
                    onFecharTimePicker = {},
                    onHoraSelecionada = {},
                    onAjustarHora = {},
                    hoje = hoje,
                    onDiaSeguinteChange = {},
                    onConfirmar = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNode(isDialog()).captureRoboImage("src/test/snapshots/$nome.png")
    }

    private fun as1731(dia: LocalDate) = LocalDateTime.of(dia, LocalTime.of(17, 31))

    @Test
    fun hoje() = capturar("registro_modal_hoje", hoje, as1731(hoje))

    @Test
    fun diaAnterior() = capturar("registro_modal_dia_anterior", hoje.minusDays(1), as1731(hoje.minusDays(1)))

    @Test
    fun diaAnterior_fonteGrande() =
        capturar("registro_modal_dia_anterior_fonte2", hoje.minusDays(1), as1731(hoje.minusDays(1)), 2f)

    @Test
    fun diaSeguinte() = capturar(
        "registro_modal_dia_seguinte", hoje.minusDays(1), LocalDateTime.of(hoje, LocalTime.of(0, 40))
    )

    @Test
    fun comNsrEObservacao() = capturar(
        "registro_modal_campos", hoje, as1731(hoje), campos = true
    )

    @Test
    fun comNsrEObservacao_fonteGrande() = capturar(
        "registro_modal_campos_fonte2", hoje, as1731(hoje), 2f, campos = true
    )
}
