package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import java.time.LocalDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da leitura do detalhe do chamado (cabeçalho, solicitação, resposta, anexos, histórico e validação):
 * enviado com resposta e anexos, aguardando validação, validação bloqueada por versão e resolvido, em Escuro 1 e
 * Claro, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/chamado_detalhe/leitura_*`. Sem Hilt e sem diálogos.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class ChamadoDetailLeituraCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val base = Chamado(
        id = 1,
        identificador = "CHM-9A41C0E2",
        titulo = "Intervalo não aparece no espelho",
        descricao = "O intervalo de 1h do dia 15 aparece zerado no Espelho de Ponto, mas no Histórico está correto.",
        passosParaReproduzir = "1. Abri o Espelho de Ponto\n2. Escolhi dezembro/2026",
        categoria = CategoriaChamado.BUG,
        prioridade = PrioridadeChamado.ALTA,
        status = StatusChamado.ENVIADO_PARA_EQUIPE,
        empregoId = null,
        usuarioEmail = "usuario@exemplo.com",
        usuarioNome = "Usuário",
        resposta = "Reproduzimos o problema: o intervalo configurado na jornada não era descontado no Espelho. A correção está na versão 1.2.40.",
        criadoEm = LocalDateTime.of(2026, 12, 16, 10, 21, 7),
        atualizadoEm = LocalDateTime.of(2026, 12, 17, 14, 3, 0),
        syncStatus = "SYNCED",
    )

    private fun historico(ultimo: StatusChamado) = listOf(
        HistoricoChamado(1, 1, null, StatusChamado.ABERTO, "Chamado aberto pelo usuário.", "Aplicativo", LocalDateTime.of(2026, 12, 16, 10, 21, 7)),
        HistoricoChamado(2, 1, StatusChamado.ABERTO, StatusChamado.EM_ANALISE, "Reproduzido em ambiente de teste.", "Equipe MeuPonto", LocalDateTime.of(2026, 12, 17, 9, 12, 0)),
        HistoricoChamado(3, 1, StatusChamado.EM_ANALISE, ultimo, "Correção disponível na versão 1.2.40.", "Equipe MeuPonto", LocalDateTime.of(2026, 12, 17, 14, 3, 0)),
    )

    private fun anexos(): ArrayList<String> {
        val dir = RuntimeEnvironment.getApplication().cacheDir
        val existente = File(dir, "log_antigo.txt").apply { writeText("log de exemplo") }
        return arrayListOf("/inexistente/print_espelho.png", existente.absolutePath, "/inexistente/relatorio.pdf")
    }

    private fun gravar(nome: String, fonte: Float, tema: String, chamado: Chamado) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ChamadoDetailSuccessContent(
                        chamado = chamado,
                        historico = historico(if (chamado.status == StatusChamado.ENVIADO_PARA_EQUIPE) StatusChamado.EM_ANALISE else chamado.status),
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/chamado_detalhe/leitura_$nome.png")
    }

    private val enviado get() = base.copy(anexos = anexos())
    private val validacao get() = base.copy(status = StatusChamado.AGUARDANDO_VALIDACAO_USUARIO, solucaoDisponivelVersionCode = 1)
    private val bloqueado get() = base.copy(
        status = StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
        solucaoDisponivelVersionCode = 99999,
        solucaoDisponivelVersionName = "1.2.40",
    )
    private val resolvido get() = base.copy(status = StatusChamado.RESOLVIDO)

    @Test fun enviado_escuro() = gravar("enviado_escuro", 1f, "dark", enviado)
    @Test fun enviado_claro() = gravar("enviado_claro", 1f, "light", enviado)
    @Test fun validacao_escuro() = gravar("validacao_escuro", 1f, "dark", validacao)
    @Test fun validacao_claro() = gravar("validacao_claro", 1f, "light", validacao)
    @Test fun bloqueado_escuro() = gravar("bloqueado_escuro", 1f, "dark", bloqueado)
    @Test fun bloqueado_claro() = gravar("bloqueado_claro", 1f, "light", bloqueado)
    @Test fun resolvido_escuro() = gravar("resolvido_escuro", 1f, "dark", resolvido)
    @Test fun resolvido_claro() = gravar("resolvido_claro", 1f, "light", resolvido)

    @Test fun enviado_escuro_fonte2x() = gravar("enviado_escuro_fonte2x", 2f, "dark", enviado)
    @Test fun enviado_claro_fonte2x() = gravar("enviado_claro_fonte2x", 2f, "light", enviado)
    @Test fun validacao_escuro_fonte2x() = gravar("validacao_escuro_fonte2x", 2f, "dark", validacao)
    @Test fun bloqueado_escuro_fonte2x() = gravar("bloqueado_escuro_fonte2x", 2f, "dark", bloqueado)
    @Test fun bloqueado_claro_fonte2x() = gravar("bloqueado_claro_fonte2x", 2f, "light", bloqueado)
    @Test fun resolvido_escuro_fonte2x() = gravar("resolvido_escuro_fonte2x", 2f, "dark", resolvido)
    @Test fun resolvido_claro_fonte2x() = gravar("resolvido_claro_fonte2x", 2f, "light", resolvido)
}
