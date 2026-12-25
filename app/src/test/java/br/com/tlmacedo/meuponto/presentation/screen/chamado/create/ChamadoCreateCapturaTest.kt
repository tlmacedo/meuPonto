package br.com.tlmacedo.meuponto.presentation.screen.chamado.create

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageResult
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.presentation.screen.chamado.ChamadoUiState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas do Novo chamado padronizado: formulário vazio, preenchido com anexos, erro (aviso âmbar) e sucesso
 * (envio automático e pacote ZIP), em Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/chamado_novo/`. Sem Hilt, sem diálogos e sem
 * campos com foco automático (o formulário real não tem foco automático).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class ChamadoCreateCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val anexos = listOf(Uri.parse("content://exemplo/1"), Uri.parse("content://exemplo/2"))
    private val pacote = ChamadoPackageResult("CHM-9A41C0E2_pacote.zip", Uri.parse("content://exemplo/pacote"))

    private fun gravar(nome: String, fonte: Float, tema: String, estado: ChamadoUiState, preenchido: Boolean) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ChamadoCreateCorpo(
                        uiState = estado,
                        titulo = if (preenchido) "Intervalo não aparece no espelho" else "",
                        onTituloChange = {},
                        descricao = if (preenchido) {
                            "O intervalo de 1h do dia 15 aparece zerado no Espelho de Ponto, mas no Histórico está correto."
                        } else "",
                        onDescricaoChange = {},
                        passos = if (preenchido) "1. Abri o Espelho de Ponto\n2. Escolhi dezembro/2026" else "",
                        onPassosChange = {},
                        categoria = if (preenchido) CategoriaChamado.BUG else CategoriaChamado.SUPORTE,
                        onCategoriaChange = {},
                        prioridade = if (preenchido) PrioridadeChamado.ALTA else PrioridadeChamado.MEDIA,
                        onPrioridadeChange = {},
                        anexos = if (preenchido) anexos else emptyList(),
                        onAnexar = {},
                        onRemoverAnexo = {},
                        onNavigateToChamados = {},
                        onNavigateToDetail = {},
                        onSubmit = {},
                        onCompartilhar = {},
                        onEmail = {},
                        onWhatsApp = {},
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/chamado_novo/$nome.png")
    }

    private val erro = ChamadoUiState(
        envioAutomatico = true,
        erro = "Você já tem chamados aguardando sua validação. Valide-os antes de abrir outro.",
        limiteAguardandoValidacaoAtingido = true,
    )
    private val sucesso = ChamadoUiState(
        envioAutomatico = true,
        sucesso = "Chamado CHM-9A41C0E2 criado e enviado à equipe de suporte.",
        chamadoCriadoId = 7L,
    )
    private val sucessoPacote = ChamadoUiState(
        sucesso = "Pacote gerado. Envie para a equipe de suporte.",
        pacote = pacote,
        chamadoCriadoId = 7L,
    )

    @Test fun vazio_escuro() = gravar("vazio_escuro", 1f, "dark", ChamadoUiState(envioAutomatico = true), false)

    @Test fun vazio_claro() = gravar("vazio_claro", 1f, "light", ChamadoUiState(envioAutomatico = true), false)

    @Test fun preenchido_escuro() = gravar("preenchido_escuro", 1f, "dark", ChamadoUiState(envioAutomatico = true), true)

    @Test fun preenchido_claro() = gravar("preenchido_claro", 1f, "light", ChamadoUiState(envioAutomatico = true), true)

    @Test fun erro_escuro() = gravar("erro_escuro", 1f, "dark", erro, true)

    @Test fun erro_claro() = gravar("erro_claro", 1f, "light", erro, true)

    @Test fun sucesso_escuro() = gravar("sucesso_escuro", 1f, "dark", sucesso, true)

    @Test fun sucesso_claro() = gravar("sucesso_claro", 1f, "light", sucesso, true)

    @Test fun sucesso_pacote_escuro() = gravar("sucesso_pacote_escuro", 1f, "dark", sucessoPacote, true)

    @Test fun sucesso_pacote_claro() = gravar("sucesso_pacote_claro", 1f, "light", sucessoPacote, true)

    @Test fun vazio_escuro_fonte2x() = gravar("vazio_escuro_fonte2x", 2f, "dark", ChamadoUiState(envioAutomatico = true), false)

    @Test fun vazio_claro_fonte2x() = gravar("vazio_claro_fonte2x", 2f, "light", ChamadoUiState(envioAutomatico = true), false)

    @Test fun preenchido_escuro_fonte2x() = gravar("preenchido_escuro_fonte2x", 2f, "dark", ChamadoUiState(envioAutomatico = true), true)

    @Test fun preenchido_claro_fonte2x() = gravar("preenchido_claro_fonte2x", 2f, "light", ChamadoUiState(envioAutomatico = true), true)

    @Test fun erro_escuro_fonte2x() = gravar("erro_escuro_fonte2x", 2f, "dark", erro, true)

    @Test fun erro_claro_fonte2x() = gravar("erro_claro_fonte2x", 2f, "light", erro, true)

    @Test fun sucesso_pacote_escuro_fonte2x() = gravar("sucesso_pacote_escuro_fonte2x", 2f, "dark", sucessoPacote, true)

    @Test fun sucesso_pacote_claro_fonte2x() = gravar("sucesso_pacote_claro_fonte2x", 2f, "light", sucessoPacote, true)
}
