package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.MensagemNotificacaoRenderizada
import br.com.tlmacedo.meuponto.domain.model.notificacao.SeveridadeNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteNotificacaoService
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos da orquestração dos lembretes do dia (C-88, PR 27): o rótulo de cada ação da notificação
 * é igual, caractere a caractere, ao literal que estava em `AcaoNotificacao.label` antes da migração (copiado de
 * `tools/check_textos.sh --listar domain/model/notificacao/NotificacaoDia.kt`, linhas 55 a 64).
 * São 10 literais em 10 recursos, lidos direto com `context.getString`; por isso não há tabela aqui.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosNotificacoesOrquestracaoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun rotulo(acao: AcaoNotificacao): String = context.getString(acao.rotuloRes())

    @Test
    fun `AcaoNotificacao - rotulos dos botoes`() {
        assertEquals("Registrar entrada", rotulo(AcaoNotificacao.REGISTRAR_ENTRADA))
        assertEquals("Registrar saída intervalo", rotulo(AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO))
        assertEquals("Registrar volta intervalo", rotulo(AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO))
        assertEquals("Registrar saída", rotulo(AcaoNotificacao.REGISTRAR_SAIDA))
        assertEquals("Ver resumo do dia", rotulo(AcaoNotificacao.VER_RESUMO_DIA))
        assertEquals("Ver banco de horas", rotulo(AcaoNotificacao.VER_BANCO_HORAS))
        assertEquals("Ver jornada", rotulo(AcaoNotificacao.VER_JORNADA))
        assertEquals("Ver regras", rotulo(AcaoNotificacao.VER_REGRAS))
        assertEquals("Justificar", rotulo(AcaoNotificacao.JUSTIFICAR))
        assertEquals("Adiar lembrete", rotulo(AcaoNotificacao.ADIAR_LEMBRETE))
    }

    @Test
    fun `a ordem das acoes nao mudou`() {
        // A constante é gravada e lida pelo nome; a ordem fica registrada para acusar qualquer troca acidental.
        assertEquals(
            listOf(
                "REGISTRAR_ENTRADA", "REGISTRAR_SAIDA_INTERVALO", "REGISTRAR_VOLTA_INTERVALO", "REGISTRAR_SAIDA",
                "VER_RESUMO_DIA", "VER_BANCO_HORAS", "VER_JORNADA", "VER_REGRAS", "JUSTIFICAR", "ADIAR_LEMBRETE"
            ),
            AcaoNotificacao.entries.map { it.name }
        )
    }

    @Test
    fun `os botoes da notificacao do lembrete saem com o rotulo de antes`() = runTest {
        // Ponto de uso: LembreteNotificacaoService monta até dois botões com o rótulo da ação.
        val preferencias = mockk<PreferenciasRepository>().also {
            coEvery { it.isNotificacoesHabilitadas() } returns true
            coEvery { it.obterConfiguracaoNotificacoes() } returns mockk<ConfiguracaoNotificacoes>(relaxed = true)
        }
        val manager = context.getSystemService(NotificationManager::class.java)

        LembreteNotificacaoService(context, preferencias).notificarLembreteHorario(
            tipo = TipoNotificacaoDia.INICIO,
            mensagem = MensagemNotificacaoRenderizada(
                tipo = TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
                titulo = "Título",
                corpo = "Corpo",
                severidade = SeveridadeNotificacao.LEMBRETE,
                acaoPrincipal = AcaoNotificacao.REGISTRAR_ENTRADA,
                acaoSecundaria = AcaoNotificacao.ADIAR_LEMBRETE
            )
        )

        val notificacao: Notification = shadowOf(manager).allNotifications.single()
        assertEquals(
            listOf("Registrar entrada", "Adiar lembrete"),
            notificacao.actions.map { it.title.toString() }
        )
    }
}
