package br.com.tlmacedo.meuponto.presentation.screen.settings.comprovantes

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.FotoComprovante
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.TipoJornadaDia
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * Capturas dos Comprovantes redesenhados (C-80): lista, seleção e vazio, Escuro 1 e Claro, 360dp, fonte 1.0× e
 * 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em `src/test/snapshots/comprovantes/`. Sem Hilt: usa
 * a tela sem ViewModel. Não captura o diálogo de detalhe nem campos com foco.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class ComprovantesCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun foto(id: Long, dia: Int, hora: LocalTime, indice: Int, obs: String? = null) = FotoComprovante(
        id = id, pontoId = id, empregoId = 1,
        data = LocalDate.of(2026, 12, dia), diaSemana = DayOfWeek.MONDAY, hora = hora,
        indicePontoDia = indice, versaoJornada = 1, tipoJornadaDia = TipoJornadaDia.NORMAL,
        horasTrabalhadasDiaMinutos = 480, saldoDiaMinutos = 0, saldoBancoHorasMinutos = 0,
        fotoPath = "f$id.jpg", fotoTimestamp = Instant.EPOCH, fotoOrigem = FotoOrigem.CAMERA,
        fotoTamanhoBytes = 640_000, fotoHashSha256 = "x", observacao = obs
    )

    private val fotos = listOf(
        foto(1, 23, LocalTime.of(18, 2), 2),
        foto(2, 23, LocalTime.of(12, 1), 2, "Almoço"),
        foto(3, 23, LocalTime.of(8, 0), 1),
        foto(4, 22, LocalTime.of(17, 58), 2),
        foto(5, 22, LocalTime.of(13, 2), 1),
        foto(6, 22, LocalTime.of(8, 3), 1, "Atraso trem"),
        foto(7, 19, LocalTime.of(18, 0), 2),
        foto(8, 19, LocalTime.of(12, 0), 1),
        foto(9, 19, LocalTime.of(7, 59), 1),
    )

    private val base = ComprovantesUiState(
        items = fotos,
        dataInicio = LocalDate.of(2026, 11, 1),
        dataFim = LocalDate.of(2026, 12, 24),
        storageUsageBytes = 25_690_112
    )

    private fun gravarTela(nome: String, fonte: Float, tema: String, estado: ComprovantesUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ComprovantesTela(
                        uiState = estado, onNavigateBack = {}, onAction = {}, onAlterarPeriodoVazio = {}
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/comprovantes/$nome.png")
    }

    private val selecao = base.copy(selectedIds = setOf(2L, 5L))
    private val vazio = base.copy(items = emptyList(), storageUsageBytes = 0)

    @Test fun lista_escuro() = gravarTela("lista_escuro", 1f, "dark", base)
    @Test fun lista_claro() = gravarTela("lista_claro", 1f, "light", base)
    @Test fun selecao_escuro() = gravarTela("selecao_escuro", 1f, "dark", selecao)
    @Test fun selecao_claro() = gravarTela("selecao_claro", 1f, "light", selecao)
    @Test fun vazio_escuro() = gravarTela("vazio_escuro", 1f, "dark", vazio)
    @Test fun vazio_claro() = gravarTela("vazio_claro", 1f, "light", vazio)
    @Test fun lista_escuro_fonte2x() = gravarTela("lista_escuro_fonte2x", 2f, "dark", base)
    @Test fun lista_claro_fonte2x() = gravarTela("lista_claro_fonte2x", 2f, "light", base)
    @Test fun vazio_claro_fonte2x() = gravarTela("vazio_claro_fonte2x", 2f, "light", vazio)
}
