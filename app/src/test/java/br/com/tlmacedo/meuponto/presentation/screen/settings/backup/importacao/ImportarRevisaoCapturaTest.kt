package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.importacao.DiaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.SessaoImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusDiaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusPendenciaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacaoAssistida
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da fase de revisão da importação do Ponto Fácil (central, filtro, dia pendente e dia revisado):
 * Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`;
 * saída em `src/test/snapshots/importar_ponto_facil/revisao/`. Sem a folha de resolução (ModalBottomSheet).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class ImportarRevisaoCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val pendencia = PendenciaImportacaoAssistidaPontoFacil(
        id = "p1",
        data = LocalDate.of(2026, 11, 10),
        tipo = TipoPendenciaImportacaoAssistida.BATIDA_IMPAR,
        descricao = "Batida ímpar às 08:00",
        horarioReferencia = LocalTime.of(8, 0),
    )

    private val diaPendente = DiaImportacaoAssistidaPontoFacil(
        data = LocalDate.of(2026, 11, 10),
        batidasArquivo = listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(13, 0)),
        eventosArquivo = emptyList(),
        status = StatusDiaImportacaoAssistida.COM_PENDENCIA,
        pendencias = listOf(pendencia),
    )

    private val diaRevisado = DiaImportacaoAssistidaPontoFacil(
        data = LocalDate.of(2026, 11, 9),
        batidasArquivo = listOf(LocalTime.of(8, 0), LocalTime.of(17, 0)),
        eventosArquivo = emptyList(),
        status = StatusDiaImportacaoAssistida.RESOLVIDO_MANUALMENTE,
        pendencias = listOf(pendencia.copy(id = "p2", status = StatusPendenciaImportacaoAssistida.RESOLVIDA)),
    )

    private val sessao = SessaoImportacaoAssistidaPontoFacil(
        id = "s1",
        empregoId = 1L,
        appOrigem = "Ponto Fácil",
        periodoInicio = LocalDate.of(2026, 11, 1),
        periodoFim = LocalDate.of(2026, 11, 30),
        geradoEm = null,
        estrategia = EstrategiaConflitoPonto.MANTER_ADICIONANDO,
        dias = listOf(diaPendente, diaRevisado),
    )

    private fun gravar(nome: String, fonte: Float, tema: String) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    TelaRevisao(
                        uiState = ImportarPontoFacilUiState(sessaoAssistida = sessao),
                        pendenciaSelecionada = null,
                        onAbrirPendencia = { _, _ -> },
                        onFecharPendencia = {},
                        onAplicarDecisao = {},
                        onConcluir = {},
                        onCancelar = {},
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/importar_ponto_facil/revisao/$nome.png")
    }

    @Test fun escuro() = gravar("escuro", 1f, "dark")

    @Test fun claro() = gravar("claro", 1f, "light")

    @Test fun escuro_fonte2x() = gravar("escuro_fonte2x", 2f, "dark")

    @Test fun claro_fonte2x() = gravar("claro_fonte2x", 2f, "light")
}
