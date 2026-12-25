package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas das ações do detalhe do chamado (D3): cartão "Envio automático" (sincronizado, com erro e
 * offline, com a seção ZIP recolhida e aberta), cartão "Pacote do chamado" (só local) e o CONTEÚDO
 * dos diálogos de importação e de resposta, sem abrir AlertDialog. Escuro 1 e Claro, 360dp,
 * fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/chamado_detalhe/acoes_*`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class ChamadoDetailAcoesCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun chamado(sync: String, status: StatusChamado = StatusChamado.ENVIADO_PARA_EQUIPE) = Chamado(
        id = 1,
        identificador = "CHM-20261220-ABC12345",
        titulo = "Saldo do dia não fecha",
        descricao = "Descrição de exemplo",
        categoria = CategoriaChamado.BUG,
        prioridade = PrioridadeChamado.MEDIA,
        status = status,
        empregoId = 1,
        usuarioEmail = "usuario@exemplo.com",
        usuarioNome = "Usuário",
        resposta = null,
        criadoEm = LocalDateTime.of(2026, 12, 20, 9, 0),
        atualizadoEm = LocalDateTime.of(2026, 12, 21, 10, 30),
        syncStatus = sync,
        codigoPublico = "SUP-0042",
        recebidoEmRemoto = if (sync == "SYNCED") "2026-12-20T12:05:00Z" else null,
        atualizadoEmRemoto = if (sync == "SYNCED") "2026-12-21T13:30:00Z" else null,
    )

    private val previa = RespostaChamado(
        identificador = "CHM-20261220-ABC12345",
        sequencia = 2,
        supportRevision = 3,
        tokenSync = "t",
        novoStatus = StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
        supportStatus = "RESOLVED",
        mensagem = "Corrigimos o cálculo do saldo na virada do dia. A correção sai na próxima versão.",
        tituloMensagemUsuario = "Correção a caminho",
        proximaAcao = "Atualize o aplicativo pela Play Store.",
        resumoAnalise = "Cálculo duplicava o intervalo.",
        causaRaiz = "Janela de meia-noite sem tratamento.",
        comentarios = listOf("Testado com jornadas noturnas"),
        solicitacoes = emptyList(),
        respondidoPor = "Equipe de suporte",
        processadoEm = LocalDateTime.of(2026, 12, 21, 11, 0),
        solucaoDisponivelVersionName = "1.2.41",
        solucaoDisponivelVersionCode = 41,
        documentoHumano = "Documento da equipe com a explicação completa da correção aplicada.",
    )

    @Composable
    private fun Envio() {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            EnvioAutomaticoCard(chamado("SYNCED"), onSincronizarAgora = {})
            EnvioAutomaticoCard(
                chamado("ERROR"), pendenciasSync = 2, onSincronizarAgora = {},
                conteudoZip = { PacoteChamadoCaptura(StatusChamado.ENVIADO_PARA_EQUIPE, embutido = true) }
            )
            EnvioAutomaticoCard(chamado("PENDING"), sincronizando = true, pendenciasSync = 1, onSincronizarAgora = {})
        }
    }

    @Composable
    private fun Pacote() {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            PacoteChamadoCaptura(StatusChamado.ABERTO, embutido = false)
            PacoteChamadoCaptura(StatusChamado.PACOTE_EXPORTADO, embutido = false)
            PacoteChamadoCaptura(StatusChamado.AGUARDANDO_VALIDACAO_USUARIO, embutido = false)
        }
    }

    @Composable
    private fun Dialogos() {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(Modifier.padding(16.dp)) {
                    ImportacaoConfirmacaoCorpo(previa, "O pacote pertence a outro usuário (Maria).")
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(Modifier.padding(16.dp)) {
                    ExportacaoRespostaCorpo(
                        descricao = "Testei e continua igual.",
                        onDescricaoChange = {},
                        anexos = listOf(Uri.parse("content://x/captura_tela.png")),
                        onAdicionarAnexos = {},
                        onRemoverAnexo = {}
                    )
                }
            }
        }
    }

    private fun gravar(grupo: String, nome: String, fonte: Float, tema: String) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
                    when (grupo) {
                        "envio" -> Envio()
                        "pacote" -> Pacote()
                        else -> Dialogos()
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/chamado_detalhe/acoes_${grupo}_$nome.png")
    }

    @Test fun envio_escuro() = gravar("envio", "escuro", 1f, "dark")
    @Test fun envio_claro() = gravar("envio", "claro", 1f, "light")
    @Test fun envio_escuro_fonte2x() = gravar("envio", "escuro_fonte2x", 2f, "dark")
    @Test fun envio_claro_fonte2x() = gravar("envio", "claro_fonte2x", 2f, "light")

    @Test fun pacote_escuro() = gravar("pacote", "escuro", 1f, "dark")
    @Test fun pacote_claro() = gravar("pacote", "claro", 1f, "light")
    @Test fun pacote_escuro_fonte2x() = gravar("pacote", "escuro_fonte2x", 2f, "dark")
    @Test fun pacote_claro_fonte2x() = gravar("pacote", "claro_fonte2x", 2f, "light")

    @Test fun dialogos_escuro() = gravar("dialogos", "escuro", 1f, "dark")
    @Test fun dialogos_claro() = gravar("dialogos", "claro", 1f, "light")
    @Test fun dialogos_escuro_fonte2x() = gravar("dialogos", "escuro_fonte2x", 2f, "dark")
    @Test fun dialogos_claro_fonte2x() = gravar("dialogos", "claro_fonte2x", 2f, "light")
}
