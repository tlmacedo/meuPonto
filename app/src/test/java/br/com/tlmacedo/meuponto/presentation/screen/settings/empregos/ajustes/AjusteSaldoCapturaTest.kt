package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.SaldoHoras
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.ListarAjustesUseCase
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
 * Capturas da lista de Ajustes de saldo redesenhada (cartões neutros, menu ⋮, reinícios automáticos agrupados):
 * Escuro 1, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/ajustes-saldo/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class AjusteSaldoCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun ajuste(id: Long, data: LocalDate, minutos: Int, tipo: TipoAjusteSaldo, texto: String) =
        AjusteSaldo(id = id, empregoId = 1, data = data, minutos = minutos, tipo = tipo, justificativa = texto)

    private val manuais = listOf(
        ajuste(1, LocalDate.of(2026, 11, 3), 90, TipoAjusteSaldo.MANUAL, "Horas trabalhadas em viagem a serviço"),
        ajuste(2, LocalDate.of(2026, 9, 14), -120, TipoAjusteSaldo.DESCONTO, "Saída antecipada autorizada pelo gestor"),
    )
    private val reinicios = listOf(
        ajuste(3, LocalDate.of(2026, 7, 1), -2400, TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO, "Fechamento do ciclo de 01/01/2026 a 30/06/2026"),
        ajuste(4, LocalDate.of(2026, 1, 1), -1800, TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO, "Fechamento do ciclo de 01/07/2025 a 31/12/2025"),
    )

    private fun estado(ajustes: List<AjusteSaldo>) = AjusteSaldoEmpregoUiState(
        isLoading = false,
        empregoApelido = "SIDIA",
        ajustes = ajustes,
        resumo = ListarAjustesUseCase.ResumoAjustes(
            totalAjustes = ajustes.size,
            saldoTotal = SaldoHoras(ajustes.sumOf { it.minutos }),
            totalCreditos = SaldoHoras(ajustes.filter { it.minutos > 0 }.sumOf { it.minutos }),
            totalDebitos = SaldoHoras(ajustes.filter { it.minutos < 0 }.sumOf { it.minutos }),
            ajustes = ajustes,
        ),
    )

    private fun gravar(nome: String, fonte: Float, ui: AjusteSaldoEmpregoUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                AjusteSaldoEmpregoContent(
                    uiState = ui, onAction = {}, onNavigateBack = {},
                    snackbarHostState = remember { SnackbarHostState() },
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/ajustes-saldo/$nome.png")
    }

    @Test fun lista() = gravar("lista", 1f, estado(manuais + reinicios))

    @Test fun lista_fonte2x() = gravar("lista_fonte2x", 2f, estado(manuais + reinicios))

    @Test fun vazio() = gravar("vazio", 1f, AjusteSaldoEmpregoUiState(isLoading = false, empregoApelido = "SIDIA"))
}
