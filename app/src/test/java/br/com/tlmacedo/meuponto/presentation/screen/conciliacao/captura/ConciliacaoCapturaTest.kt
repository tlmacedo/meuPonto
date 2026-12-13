package br.com.tlmacedo.meuponto.presentation.screen.conciliacao.captura

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ConciliacaoContent
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ConciliacaoUiState
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ReprocessamentoConteudo
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.ReprocessamentoUiState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da tela de conciliação: lista com dias, lista vazia, erro da lista, dia aberto com a divergência
 * de 15/10 (app 01h48, oficial 03h36, diferença 01h48), prévia e dia com movimento aplicado. Cada cenário em
 * telefone claro/escuro, fonte 2.0× e tablet retrato. O dia aberto rola; por isso as capturas dele usam janela
 * alta, para a imagem mostrar o conteúdo inteiro.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class ConciliacaoCapturaTest {
    @get:Rule
    val composeRule = createComposeRule()

    private enum class Janela(val rotulo: String, val altaQualifiers: String, val fonte: Float, val tablet: Boolean = false) {
        TELEFONE("telefone", "w360dp-h2600dp-xxhdpi", 1.0f),
        FONTE_2X("fonte2x", "w360dp-h4800dp-xxhdpi", 2.0f),
        TABLET("tablet_retrato", "w800dp-h2400dp-xhdpi", 1.0f, tablet = true);

        /** Janela normal (lista): mesma largura, altura de aparelho. */
        val normalQualifiers: String
            get() = when (this) {
                TELEFONE -> "w360dp-h800dp-xxhdpi"
                FONTE_2X -> "w360dp-h1600dp-xxhdpi"
                TABLET -> "w800dp-h1280dp-xhdpi"
            }
    }

    private fun capturar(nome: String, janela: Janela, estado: ConciliacaoUiState, tema: String = "light", alta: Boolean = false) =
        capturarTela(nome, janela, tema, alta) { conteudo(estado) }

    private fun capturarReprocessamento(nome: String, janela: Janela, estado: ReprocessamentoUiState, tema: String = "light") =
        capturarTela(nome, janela, tema, alta = false) {
            ReprocessamentoConteudo(estado = estado, onAction = {}, onAbrirDia = {}, onVoltar = {}, empregoNome = "Empresa Exemplo")
        }

    private fun capturarTela(nome: String, janela: Janela, tema: String, alta: Boolean, tela: @androidx.compose.runtime.Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers(if (alta) janela.altaQualifiers else janela.normalQualifiers)
        RuntimeEnvironment.setFontScale(janela.fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema, estiloVisualForcado = "material3") {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (janela.tablet) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.widthIn(max = 840.dp).fillMaxSize()) { tela() }
                        }
                    } else {
                        tela()
                    }
                }
            }
        }
        val arquivo = "$DIRETORIO/conciliacao_${nome}_${janela.rotulo}${if (tema == "dark") "_escuro" else ""}.png"
        composeRule.onRoot().captureRoboImage(arquivo, roborazziOptions = OPCOES)
    }

    @androidx.compose.runtime.Composable
    private fun conteudo(estado: ConciliacaoUiState) =
        ConciliacaoContent(uiState = estado, onAction = {}, onNavigateBack = {}, onReprocessar = {})

    // Lista com dias
    @Test fun lista_telefone() = capturar("lista", Janela.TELEFONE, ConciliacaoFixtures.lista)
    @Test fun lista_telefoneEscuro() = capturar("lista", Janela.TELEFONE, ConciliacaoFixtures.lista, "dark")
    @Test fun lista_fonte2x() = capturar("lista", Janela.FONTE_2X, ConciliacaoFixtures.lista)
    @Test fun lista_tablet() = capturar("lista", Janela.TABLET, ConciliacaoFixtures.lista)

    // Lista vazia
    @Test fun listaVazia_telefone() = capturar("lista_vazia", Janela.TELEFONE, ConciliacaoFixtures.listaVazia)
    @Test fun listaVazia_fonte2x() = capturar("lista_vazia", Janela.FONTE_2X, ConciliacaoFixtures.listaVazia)

    // Erro da lista (inclui o caso "sem emprego", que chega como erro da lista)
    @Test fun listaErro_telefone() = capturar("lista_erro", Janela.TELEFONE, ConciliacaoFixtures.listaComErro)
    @Test fun listaErro_fonte2x() = capturar("lista_erro", Janela.FONTE_2X, ConciliacaoFixtures.listaComErro)

    // Dia aberto com a divergência de 15/10
    @Test fun dia_telefone() = capturar("dia", Janela.TELEFONE, ConciliacaoFixtures.diaAberto, alta = true)
    @Test fun dia_telefoneEscuro() = capturar("dia", Janela.TELEFONE, ConciliacaoFixtures.diaAberto, "dark", alta = true)
    @Test fun dia_fonte2x() = capturar("dia", Janela.FONTE_2X, ConciliacaoFixtures.diaAberto, alta = true)
    @Test fun dia_tablet() = capturar("dia", Janela.TABLET, ConciliacaoFixtures.diaAberto, alta = true)

    // Prévia gerada (aviso de simulação, banco antes → depois, Aplicar habilitado)
    @Test fun previa_telefone() = capturar("previa", Janela.TELEFONE, ConciliacaoFixtures.diaComPrevia, alta = true)
    @Test fun previa_telefoneEscuro() = capturar("previa", Janela.TELEFONE, ConciliacaoFixtures.diaComPrevia, "dark", alta = true)
    @Test fun previa_fonte2x() = capturar("previa", Janela.FONTE_2X, ConciliacaoFixtures.diaComPrevia, alta = true)
    @Test fun previa_tablet() = capturar("previa", Janela.TABLET, ConciliacaoFixtures.diaComPrevia, alta = true)

    // Movimento já aplicado, com a ação Reverter
    @Test fun aplicado_telefone() = capturar("aplicado", Janela.TELEFONE, ConciliacaoFixtures.diaComAplicado, alta = true)
    @Test fun aplicado_fonte2x() = capturar("aplicado", Janela.FONTE_2X, ConciliacaoFixtures.diaComAplicado, alta = true)

    // Simulação de pagamento (estimativa) e divergência com o contracheque
    @Test fun simulacao_telefone() = capturar("simulacao", Janela.TELEFONE, ConciliacaoFixtures.diaComContracheque, alta = true)
    @Test fun simulacao_telefoneEscuro() = capturar("simulacao", Janela.TELEFONE, ConciliacaoFixtures.diaComContracheque, "dark", alta = true)
    @Test fun simulacao_fonte2x() = capturar("simulacao", Janela.FONTE_2X, ConciliacaoFixtures.diaComContracheque, alta = true)
    @Test fun simulacao_tablet() = capturar("simulacao", Janela.TABLET, ConciliacaoFixtures.diaComContracheque, alta = true)
    @Test fun simulacaoPedeSalario_telefone() = capturar("simulacao_pede_salario", Janela.TELEFONE, ConciliacaoFixtures.diaPedeSalario, alta = true)
    @Test fun simulacaoPedeSalario_fonte2x() = capturar("simulacao_pede_salario", Janela.FONTE_2X, ConciliacaoFixtures.diaPedeSalario, alta = true)

    // Prévia de reprocessamento (somente leitura): lista de dias afetados, vazio, carregando e erro
    @Test fun reprocessamento_telefone() = capturarReprocessamento("reprocessamento", Janela.TELEFONE, ConciliacaoFixtures.reprocessamento)
    @Test fun reprocessamento_telefoneEscuro() = capturarReprocessamento("reprocessamento", Janela.TELEFONE, ConciliacaoFixtures.reprocessamento, "dark")
    @Test fun reprocessamento_fonte2x() = capturarReprocessamento("reprocessamento", Janela.FONTE_2X, ConciliacaoFixtures.reprocessamento)
    @Test fun reprocessamentoVazio_telefone() = capturarReprocessamento("reprocessamento_vazio", Janela.TELEFONE, ConciliacaoFixtures.reprocessamentoVazio)
    @Test fun reprocessamentoVazio_fonte2x() = capturarReprocessamento("reprocessamento_vazio", Janela.FONTE_2X, ConciliacaoFixtures.reprocessamentoVazio)
    @Test fun reprocessamentoErro_telefone() = capturarReprocessamento("reprocessamento_erro", Janela.TELEFONE, ConciliacaoFixtures.reprocessamentoErro)
    @Test fun reprocessamentoErro_fonte2x() = capturarReprocessamento("reprocessamento_erro", Janela.FONTE_2X, ConciliacaoFixtures.reprocessamentoErro)
    @Test fun reprocessamentoCarregando_telefone() = capturarReprocessamento("reprocessamento_carregando", Janela.TELEFONE, ConciliacaoFixtures.reprocessamentoCarregando)

    private companion object {
        const val DIRETORIO = "src/test/snapshots/conciliacao"

        // O limite padrão do Roborazzi (1% dos pixels) deixaria passar mudanças pequenas em imagens grandes
        // (um botão, uma linha de texto). Explícito e baixo só para as capturas da conciliação.
        val OPCOES = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.001f))
    }
}
