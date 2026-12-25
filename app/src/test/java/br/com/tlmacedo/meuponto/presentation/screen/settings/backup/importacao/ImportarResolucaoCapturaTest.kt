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
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacaoAssistida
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
import java.time.LocalTime

/**
 * Capturas do conteúdo da folha de resolução (sem o ModalBottomSheet): abas Ausência, Adicionar ponto e Aprovar
 * anotação, em Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/importar_ponto_facil/folha/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class ImportarResolucaoCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val data = LocalDate.of(2026, 3, 12)

    private fun pendencia(tipo: TipoPendenciaImportacaoAssistida, descricao: String, duracao: Long? = null) =
        PendenciaImportacaoAssistidaPontoFacil(
            id = "p1", data = data, tipo = tipo, descricao = descricao, duracaoSugeridaMinutos = duracao,
        )

    private fun sessao(pendencia: PendenciaImportacaoAssistidaPontoFacil) = SessaoImportacaoAssistidaPontoFacil(
        id = "s1", empregoId = 1L, appOrigem = "Ponto Fácil", periodoInicio = data, periodoFim = data, geradoEm = null,
        estrategia = EstrategiaConflitoPonto.entries.first(),
        dias = listOf(
            DiaImportacaoAssistidaPontoFacil(
                data = data,
                batidasArquivo = listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(13, 0)),
                eventosArquivo = emptyList(),
                status = StatusDiaImportacaoAssistida.COM_PENDENCIA,
                pendencias = listOf(pendencia),
            ),
        ),
    )

    private fun gravar(nome: String, fonte: Float, tema: String, pendencia: PendenciaImportacaoAssistidaPontoFacil) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    ResolucaoPendenciaConteudo(
                        sessao = sessao(pendencia),
                        pendencia = pendencia,
                        onDismiss = {},
                        onAplicarDecisao = {},
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/importar_ponto_facil/folha/$nome.png")
    }

    private val ajuste get() = pendencia(TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL, "Ajuste manual: atestado 4h", 240L)
    private val ajusteSemDuracao get() = pendencia(TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL, "Ajuste manual: atestado")
    private val batidaImpar get() = pendencia(TipoPendenciaImportacaoAssistida.BATIDA_IMPAR, "Batida ímpar no dia")
    private val bancoZerado get() = pendencia(TipoPendenciaImportacaoAssistida.BANCO_ZERADO, "Banco de horas zerado")

    @Test fun ausencia_escuro() = gravar("ausencia_escuro", 1f, "dark", ajuste)

    @Test fun ausencia_claro() = gravar("ausencia_claro", 1f, "light", ajuste)

    @Test fun ausencia_escuro_fonte2x() = gravar("ausencia_escuro_fonte2x", 2f, "dark", ajuste)

    @Test fun ausencia_claro_fonte2x() = gravar("ausencia_claro_fonte2x", 2f, "light", ajuste)

    @Test fun ausencia_aviso_escuro() = gravar("ausencia_aviso_escuro", 1f, "dark", ajusteSemDuracao)

    @Test fun adicionar_ponto_escuro() = gravar("adicionar_ponto_escuro", 1f, "dark", batidaImpar)

    @Test fun adicionar_ponto_claro_fonte2x() = gravar("adicionar_ponto_claro_fonte2x", 2f, "light", batidaImpar)

    @Test fun aprovar_anotacao_escuro() = gravar("aprovar_anotacao_escuro", 1f, "dark", bancoZerado)

    @Test fun aprovar_anotacao_claro() = gravar("aprovar_anotacao_claro", 1f, "light", bancoZerado)
}
