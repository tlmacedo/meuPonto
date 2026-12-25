package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.importacao.AuditoriaDecisaoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.ErroImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacaoAssistida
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
 * Capturas das fases simples da importação do Ponto Fácil (início, carregando, prévia, relatório e erro) em
 * Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/importar_ponto_facil/fases/`. Sem Hilt, sem diálogos e sem menus abertos.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class ImportarFasesCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val preview = PreviewInfo(
        diasEncontrados = 214, pontosEncontrados = 836, eventosEspeciais = 12, pendencias = 9,
        periodoFormatado = "01/03/2026 a 30/09/2026", appOrigem = "Ponto Fácil", geradoEm = "02/10/2026 18:40",
        diasComBatidas = 168, ausenciasImportaveis = 14,
        pendenciasBancoZerado = 2, pendenciasAjusteManual = 4, pendenciasBatidaImpar = 3,
    )

    private val estadoPreview = ImportarPontoFacilUiState(
        empregos = listOf(Emprego(id = 1, nome = "Empresa Exemplo Ltda", apelido = "Empresa Exemplo")),
        empregoSelecionadoId = 1,
        previewInfo = preview,
        fase = FaseImportacao.PREVIEW,
    )

    private val resultadoOk = ResultadoImportacaoPontoFacil(
        diasProcessados = 214, pontosImportados = 836, pontosIgnorados = 4, ausenciasImportadas = 14,
        ausenciasIgnoradas = 0, eventosBancoImportados = 6, anotacoesImportadas = 3, pendenciasResolvidas = 9,
        pendencias = emptyList(), erros = emptyList(),
        auditoria = listOf(
            AuditoriaDecisaoImportacaoPontoFacil(
                sessaoId = "s1", data = LocalDate.of(2026, 5, 12), pendenciaId = "p1",
                tipoPendencia = TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL, acao = "Ajuste manual aplicado",
                valorOriginal = "+01:00", valorAplicado = "+00:45", observacao = "Conferido com o holerite",
            ),
        ),
        periodoInicio = LocalDate.of(2026, 3, 1), periodoFim = LocalDate.of(2026, 9, 30),
        appOrigem = "Ponto Fácil", geradoEm = "02/10/2026 18:40",
        diasRecalculados = 168, pontosRecalculados = 836, pontosComHoraConsideradaAtualizada = 41,
    )

    private val resultadoErro = resultadoOk.copy(
        diasProcessados = 0, pontosImportados = 0, ausenciasImportadas = 0, eventosBancoImportados = 0,
        anotacoesImportadas = 0, auditoria = emptyList(), diasRecalculados = 0,
        erros = listOf(ErroImportacao(LocalDate.of(2026, 5, 3), "Dia fora do período do emprego")),
    )

    private fun gravar(nome: String, fonte: Float, tema: String, conteudo: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { conteudo() }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/importar_ponto_facil/fases/$nome.png")
    }

    private val idle: @Composable () -> Unit = { TelaIdle(onSelecionarArquivo = {}) }
    private val carregando: @Composable () -> Unit = { TelaCarregando("Processando arquivo…") }
    private val telaPreview: @Composable () -> Unit = {
        TelaPreview(estadoPreview, onAlterarEmprego = {}, onAlterarEstrategia = {}, onIniciarRevisao = {}, onCancelar = {})
    }
    private val relatorioOk: @Composable () -> Unit = {
        TelaRelatorio(resultadoOk, logSalvo = true, onConcluir = {}, onNovaImportacao = {}, onCompartilhar = { "" })
    }
    private val relatorioErro: @Composable () -> Unit = {
        TelaRelatorio(resultadoErro, logSalvo = false, onConcluir = {}, onNovaImportacao = {}, onCompartilhar = { "" })
    }
    private val erro: @Composable () -> Unit = {
        TelaErro("Planilha sem a aba de extrato.", onTentarNovamente = {}, onVoltar = {})
    }

    @Test fun idle_escuro() = gravar("idle_escuro", 1f, "dark", idle)
    @Test fun idle_claro() = gravar("idle_claro", 1f, "light", idle)
    @Test fun carregando_escuro() = gravar("carregando_escuro", 1f, "dark", carregando)
    @Test fun preview_escuro() = gravar("preview_escuro", 1f, "dark", telaPreview)
    @Test fun preview_claro() = gravar("preview_claro", 1f, "light", telaPreview)
    @Test fun relatorio_escuro() = gravar("relatorio_escuro", 1f, "dark", relatorioOk)
    @Test fun relatorio_claro() = gravar("relatorio_claro", 1f, "light", relatorioOk)
    @Test fun relatorio_erro_escuro() = gravar("relatorio_erro_escuro", 1f, "dark", relatorioErro)
    @Test fun erro_escuro() = gravar("erro_escuro", 1f, "dark", erro)
    @Test fun erro_claro() = gravar("erro_claro", 1f, "light", erro)

    @Test fun idle_escuro_fonte2x() = gravar("idle_escuro_fonte2x", 2f, "dark", idle)
    @Test fun preview_escuro_fonte2x() = gravar("preview_escuro_fonte2x", 2f, "dark", telaPreview)
    @Test fun preview_claro_fonte2x() = gravar("preview_claro_fonte2x", 2f, "light", telaPreview)
    @Test fun relatorio_escuro_fonte2x() = gravar("relatorio_escuro_fonte2x", 2f, "dark", relatorioOk)
    @Test fun erro_escuro_fonte2x() = gravar("erro_escuro_fonte2x", 2f, "dark", erro)
}
