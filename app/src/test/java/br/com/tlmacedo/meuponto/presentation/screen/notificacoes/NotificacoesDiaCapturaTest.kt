package br.com.tlmacedo.meuponto.presentation.screen.notificacoes

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.notificacao.NotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.StatusNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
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
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Capturas da tela de notificações do dia (um cartão neutro com linhas finas, status por ícone,
 * aviso de alarme exato com faixa âmbar): Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×.
 * Gravar com `-Proborazzi.test.record=true`; saída em `src/test/snapshots/notificacoes/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class NotificacoesDiaCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val hoje = LocalDate.of(2026, 12, 24)

    private fun item(tipo: TipoNotificacaoDia, hora: LocalTime?, status: StatusNotificacaoDia, motivo: String? = null) =
        NotificacaoDia(
            tipo = tipo, data = hoje, horario = hora?.let { LocalDateTime.of(hoje, it) },
            mensagem = "Lembrete do dia", status = status, motivo = motivo,
        )

    private val lista = listOf(
        item(TipoNotificacaoDia.INICIO, LocalTime.of(8, 0), StatusNotificacaoDia.DISPARADA),
        item(TipoNotificacaoDia.INTERVALO, LocalTime.of(12, 0), StatusNotificacaoDia.AGENDADA),
        item(TipoNotificacaoDia.RETORNO, null, StatusNotificacaoDia.CANCELADA, "Intervalo já registrado"),
        item(TipoNotificacaoDia.SAIDA, null, StatusNotificacaoDia.INDISPONIVEL, "Sem jornada prevista"),
    )

    private fun gravar(
        nome: String, fonte: Float, tema: String = "dark",
        podeAgendarExato: Boolean = false, notificacoes: List<NotificacaoDia> = lista,
    ) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NotificacoesDiaConteudo(
                        podeAgendarExato = podeAgendarExato, carregando = false,
                        notificacoes = notificacoes, onAbrirConfiguracao = {},
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/notificacoes/$nome.png")
    }

    @Test fun lista() = gravar("lista", 1f)

    @Test fun lista_claro() = gravar("lista_claro", 1f, tema = "light")

    @Test fun lista_fonte2x() = gravar("lista_fonte2x", 2f)

    @Test fun vazio_com_aviso() = gravar("vazio_com_aviso", 1f, notificacoes = emptyList())

    @Test fun vazio_sem_aviso_claro() =
        gravar("vazio_sem_aviso_claro", 1f, tema = "light", podeAgendarExato = true, notificacoes = emptyList())
}
