package br.com.tlmacedo.meuponto.domain.service

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.domain.model.TipoFechamento
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.banco.NotificarTransicaoCicloUseCase
import br.com.tlmacedo.meuponto.util.Constants
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Confere o texto no ponto de uso (C-88, PR 26): nome e descrição dos canais e título e corpo das notificações
 * com argumento saem iguais aos de antes da migração para recurso. O teste de fidelidade prova o recurso; este
 * prova a ordem dos argumentos e que o id do canal não mudou.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class NotificacoesServicosTextoNaNotificacaoTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(NotificationManager::class.java)

    private fun canal(id: String): Pair<String, String?> =
        manager.getNotificationChannel(id).let { it.name.toString() to it.description }

    /** Título e corpo da única notificação no ar; limpa em seguida, porque a lista do Robolectric não tem ordem. */
    private fun ultima(): Pair<String, String> = shadowOf(manager).allNotifications.single().let {
        manager.cancelAll()
        it.extras.getCharSequence(Notification.EXTRA_TITLE).toString() to
            it.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
    }

    private fun preferencias(apelido: String?): PreferenciasRepository = mockk<PreferenciasRepository>().also {
        coEvery { it.isNotificacoesHabilitadas() } returns true
        coEvery { it.obterApelidoUsuario() } returns apelido
        coEvery { it.obterConfiguracaoNotificacoes() } returns
            mockk<ConfiguracaoNotificacoes>(relaxed = true)
    }

    private fun fechamento(inicio: LocalDate, fim: LocalDate, saldoMinutos: Int) = FechamentoPeriodo(
        empregoId = 1L,
        dataFechamento = fim,
        dataInicioPeriodo = inicio,
        dataFimPeriodo = fim,
        saldoAnteriorMinutos = saldoMinutos,
        tipo = TipoFechamento.CICLO_BANCO_AUTOMATICO
    )

    @Test
    fun `SistemaNotificacaoService cria os canais com o nome e a descricao de antes`() {
        SistemaNotificacaoService(context)

        assertEquals(
            "Alertas do Sistema" to "Alertas críticos sobre o funcionamento do aplicativo",
            canal("sistema_alertas")
        )
        assertEquals(
            "Progresso do Backup na Nuvem" to "Indica que um backup na nuvem está em andamento em segundo plano",
            canal("backup_progresso")
        )
    }

    @Test
    fun `SistemaNotificacaoService monta falha de backup, status de chamado e progresso`() {
        val servico = SistemaNotificacaoService(context)

        servico.notificarErroBackup("sem rede")
        assertEquals(
            "Falha no Backup na Nuvem" to
                "Não foi possível realizar o backup: sem rede. Verifique sua conexão ou conta Google.",
            ultima()
        )

        servico.notificarMudancaStatusChamado("CHM-1A2B3C4D", StatusChamado.ABERTO, StatusChamado.EM_ANALISE)
        assertEquals("Atualização de Chamado" to "Chamado CHM-1A2B3C4D: ABERTO → EM_ANALISE", ultima())

        val progresso = servico.criarNotificacaoBackupProgresso("Enviando…")
        assertEquals("Meu Ponto", progresso.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        assertEquals("Enviando…", progresso.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
    }

    @Test
    fun `LembreteNotificacaoService cria os canais com o nome e a descricao de antes`() {
        LembreteNotificacaoService(context, preferencias(apelido = null))

        assertEquals(
            "Lembretes de Ponto" to "Lembretes para registrar ponto no horário certo",
            canal(Constants.NotificationChannels.CHANNEL_LEMBRETES)
        )
        assertEquals(
            "Alertas de Jornada" to "Alertas sobre jornada, saldo e metas",
            canal(Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO)
        )
    }

    @Test
    fun `LembreteNotificacaoService usa o apelido e, sem ele, Tudo bem`() = runTest {
        LembreteNotificacaoService(context, preferencias(apelido = "Thi")).notificarHoraComeca()
        assertEquals("Hora de começar" to "Bom dia Thi, vamos começar a trabalhar!", ultima())

        LembreteNotificacaoService(context, preferencias(apelido = " ")).notificarHoraIntervalo()
        assertEquals(
            "Hora do intervalo" to "Olá Tudo bem, lembrando você, para não esquecer de se alimentar",
            ultima()
        )
    }

    @Test
    fun `LembreteNotificacaoService usa a reserva quando o catalogo nao traz a mensagem`() = runTest {
        val servico = LembreteNotificacaoService(context, preferencias(apelido = null))

        servico.notificarBancoHorasPositivo(null)
        assertEquals("Banco de horas positivo" to "O banco de horas ficou positivo.", ultima())

        servico.notificarTurnoMaximoExcedido(minutosAntecedencia = 15)
        assertEquals(
            "Turno máximo de trabalho" to "Faltam 15 minutos para atingir o turno máximo de trabalho.",
            ultima()
        )
        servico.notificarTurnoMaximoExcedido(minutosAntecedencia = 0)
        assertEquals("Turno máximo de trabalho" to "O turno máximo de trabalho foi excedido.", ultima())

        servico.notificarJornadaMaximaExcedida(minutosAntecedencia = 1)
        assertEquals(
            "Jornada máxima excedida" to "Faltam 1 minutos para atingir a jornada máxima diária.",
            ultima()
        )
        servico.notificarJornadaMaximaExcedida(minutosAntecedencia = 0)
        assertEquals("Jornada máxima excedida" to "A jornada máxima de trabalho foi excedida.", ultima())
    }

    @Test
    fun `NotificarTransicaoCicloUseCase cria o canal e monta o aviso de um e de varios ciclos`() {
        val notificar = NotificarTransicaoCicloUseCase(context)
        assertEquals(
            "Ciclo do Banco de Horas" to "Notificações sobre fechamentos de ciclo do banco de horas",
            canal("banco_horas_ciclo")
        )

        val primeiro = fechamento(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), saldoMinutos = 330)
        notificar(listOf(primeiro))
        assertEquals(
            "Ciclo do Banco de Horas Fechado" to "Período: 01/01/2026 ~ 30/06/2026\nSaldo final: +05:30",
            ultima()
        )

        val segundo = fechamento(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31), saldoMinutos = -135)
        notificar(listOf(primeiro, segundo))
        assertEquals(
            "2 Ciclos do Banco de Horas Fechados" to
                "Foram realizados 2 fechamentos automáticos.\nToque para ver detalhes.",
            ultima()
        )
    }
}
