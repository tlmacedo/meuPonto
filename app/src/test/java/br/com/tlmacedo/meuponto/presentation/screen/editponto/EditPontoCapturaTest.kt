package br.com.tlmacedo.meuponto.presentation.screen.editponto

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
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

/**
 * Capturas da tela Editar ponto no padrão das telas refeitas: campos da família (Data, Hora, Observação), cartão
 * neutro do comprovante com etiquetas do OCR, 360dp, escuro e fonte 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/editponto/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h1000dp-xxhdpi")
class EditPontoCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val emprego = Emprego(id = 1, nome = "Sidia Instituto de Ciência e Tecnologia", apelido = "Sidia")

    private fun ponto(foto: String?) = Ponto(
        id = 7,
        empregoId = 1,
        dataHora = LocalDateTime.of(2026, 12, 15, 9, 1),
        horaConsiderada = LocalTime.of(9, 1),
        observacao = "Entrada",
        fotoComprovantePath = foto
    )

    private fun base(foto: String?) = EditPontoUiState(
        ponto = ponto("comprovantes/7.jpg"),
        empregos = listOf(emprego),
        empregoSelecionado = emprego,
        empregoApelido = "Sidia",
        data = LocalDate.of(2026, 12, 15),
        hora = LocalTime.of(9, 1),
        observacao = "Entrada",
        fotoRelativePath = foto
    )

    private fun gravar(nome: String, fonte: Float, ui: EditPontoUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                EditPontoContent(
                    uiState = ui,
                    snackbarHostState = SnackbarHostState(),
                    onVoltar = {},
                    onExcluir = {},
                    onAction = {}
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/editponto/$nome.png")
    }

    @Test fun escuro_sem_foto() = gravar("escuro_sem_foto", 1f, base(null).copy(ponto = ponto(null)))

    @Test fun escuro_com_foto_ocr_e_divergencia() = gravar(
        "escuro_com_foto_ocr_e_divergencia", 1f,
        base("comprovantes/7.jpg").copy(
            hora = LocalTime.of(9, 4),
            ocrCamposDestacados = setOf("hora", "nsr"),
            ocrDivergenciaMinutos = 3
        )
    )

    @Test fun escuro_foto_removida() = gravar(
        "escuro_foto_removida", 1f,
        base("comprovantes/7.jpg").copy(fotoRemovida = true)
    )

    @Config(qualifiers = "pt-rBR-w360dp-h1500dp-xxhdpi")
    @Test fun escuro_fonte2x() = gravar(
        "escuro_fonte2x", 2f,
        base("comprovantes/7.jpg").copy(
            hora = LocalTime.of(9, 4),
            ocrCamposDestacados = setOf("hora", "nsr"),
            ocrDivergenciaMinutos = 3
        )
    )
}
