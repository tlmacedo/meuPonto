package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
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
 * Capturas das Notificações redesenhadas (cartão mestre, aviso neutro, cartão único com seções recolhíveis):
 * Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/notificacoes_config/`. Sem Hilt: usa o corpo sem estado. Não captura menus abertos
 * (DropdownMenu) para não travar o Robolectric.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h1600dp-xxhdpi")
class NotificacoesCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravar(
        nome: String,
        fonte: Float,
        tema: String,
        secoes: Set<String>,
        sistemaHabilitado: Boolean = true,
    ) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NotificacoesConteudo(
                        uiState = estado,
                        sistemaHabilitado = sistemaHabilitado,
                        alvoBusca = null,
                        alvoDestacado = null,
                        acoes = NotificacoesAcoes(),
                        secoesAbertasInicial = secoes,
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/notificacoes_config/$nome.png")
    }

    private val estado = NotificacoesUiState(
        isLoading = false,
        config = ConfiguracaoNotificacoes().copy(
            horaComecaAtivo = true,
            horaIntervaloAtivo = true,
            turnoMaximoExcedidoAtivo = true,
        ),
        podeAgendarExato = true,
        permitirVerAgendadas = true,
        tomMensagens = TomMensagensNotificacao.SARCASTICAS,
    )

    private val permissoes = setOf("permissoes")
    private val lembretes = setOf("lembretes")
    private val alertasEEstilo = setOf("alertas", "estilo")

    @Test fun escuro_permissoes_com_aviso() = gravar("escuro_permissoes_aviso", 1f, "dark", permissoes, sistemaHabilitado = false)

    @Test fun escuro_lembretes() = gravar("escuro_lembretes", 1f, "dark", lembretes)

    @Test fun escuro_alertas_estilo() = gravar("escuro_alertas_estilo", 1f, "dark", alertasEEstilo)

    @Test fun claro_permissoes_com_aviso() = gravar("claro_permissoes_aviso", 1f, "light", permissoes, sistemaHabilitado = false)

    @Test fun claro_lembretes() = gravar("claro_lembretes", 1f, "light", lembretes)

    @Test fun claro_alertas_estilo() = gravar("claro_alertas_estilo", 1f, "light", alertasEEstilo)

    @Test fun escuro_fonte2x() = gravar("escuro_fonte2x", 2f, "dark", permissoes + lembretes + alertasEEstilo, sistemaHabilitado = false)

    @Test fun claro_fonte2x() = gravar("claro_fonte2x", 2f, "light", permissoes + lembretes + alertasEEstilo, sistemaHabilitado = false)
}
