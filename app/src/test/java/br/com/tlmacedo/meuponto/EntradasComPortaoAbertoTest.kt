package br.com.tlmacedo.meuponto

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkRequest
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoSyncOutboxDao
import br.com.tlmacedo.meuponto.data.local.datastore.AssinaturaTestOverrideDataSource
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoAbertoRule
import br.com.tlmacedo.meuponto.data.receiver.GeofenceBroadcastReceiver
import br.com.tlmacedo.meuponto.data.service.wear.WearSyncConstants
import br.com.tlmacedo.meuponto.data.service.wear.WearSyncListenerEntryPoint
import br.com.tlmacedo.meuponto.data.service.wear.WearSyncListenerService
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import br.com.tlmacedo.meuponto.domain.model.auditoria.OrigemRegistro
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.LembreteNotificacaoService
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoSemUiUseCase
import br.com.tlmacedo.meuponto.domain.usecase.wear.SyncPontoStatusWithWearUseCase
import br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateWorker
import br.com.tlmacedo.meuponto.receiver.AssinaturaTestOverrideEntryPoint
import br.com.tlmacedo.meuponto.receiver.AssinaturaTestOverrideReceiver
import br.com.tlmacedo.meuponto.receiver.ChamadoSyncResetEntryPoint
import br.com.tlmacedo.meuponto.receiver.ChamadoSyncResetReceiver
import br.com.tlmacedo.meuponto.receiver.LembreteAlarmEntryPoint
import br.com.tlmacedo.meuponto.receiver.LembreteAlarmReceiver
import br.com.tlmacedo.meuponto.receiver.ReagendarLembretesEntryPoint
import br.com.tlmacedo.meuponto.receiver.ReagendarLembretesReceiver
import br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler
import br.com.tlmacedo.meuponto.worker.GeofenceWorker
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.time.LocalDate

/**
 * O que receptores, serviço do relógio e widgets fazem com o portão aberto: escrito antes de eles deixarem de usar
 * `@AndroidEntryPoint`, para a troca não mudar nada no uso normal (C-122, plano Tarefa 3.4).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = AplicacaoComGrafoFalso::class)
class EntradasComPortaoAbertoTest {

    @get:Rule
    val portao = PortaoAbertoRule()

    private lateinit var app: AplicacaoComGrafoFalso
    private val workManager = mockk<WorkManagerImpl>(relaxed = true)

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        app.pontosDeEntrada = PONTOS_DE_ENTRADA
        mockkStatic(WorkManagerImpl::class, GeofencingEvent::class)
        every { WorkManagerImpl.getInstance(any<Context>()) } returns workManager
    }

    @After
    fun encerrar() = unmockkStatic(WorkManagerImpl::class, GeofencingEvent::class)

    /** Pelo sistema, e não chamando `onReceive`: `goAsync` só funciona durante uma entrega de verdade. */
    private fun enviar(receptor: Class<out BroadcastReceiver>, acao: String, extras: Intent.() -> Unit = {}) {
        val instancia = receptor.getDeclaredConstructor().newInstance()
        ContextCompat.registerReceiver(app, instancia, IntentFilter(acao), ContextCompat.RECEIVER_NOT_EXPORTED)
        app.sendBroadcast(Intent(acao).apply(extras))
        ShadowLooper.idleMainLooper()
        app.unregisterReceiver(instancia)
    }

    @Test
    fun `o aparelho que reiniciou reagenda os lembretes, e outra acao nao`() {
        enviar(ReagendarLembretesReceiver::class.java, "outra")
        enviar(ReagendarLembretesReceiver::class.java, Intent.ACTION_BOOT_COMPLETED)
        coVerify(timeout = ESPERA, exactly = 1) { app.peca<AgendarLembretesUseCase>()() }
    }

    @Test
    fun `o lembrete do horario notifica e marca como disparado`() {
        val preferencias = app.peca<PreferenciasRepository>()
        coEvery { preferencias.isNotificacoesHabilitadas() } returns true
        coEvery { preferencias.obterConfiguracaoNotificacoes(7) } returns mockk(relaxed = true) { every { horaComecaAtivo } returns true }
        coEvery { app.peca<ObterResumoDiaCompletoUseCase>()(7, any()) } returns
            mockk(relaxed = true) { every { motivoBloqueioNotificacaoJornada } returns null }
        coEvery { app.peca<PontoRepository>().buscarPorEmpregoEData(7, any()) } returns emptyList()

        enviar(LembreteAlarmReceiver::class.java, LembreteAlarmScheduler.ACTION_LEMBRETE) {
            putExtra(LembreteAlarmScheduler.EXTRA_TIPO, TipoNotificacaoDia.INICIO.name)
            putExtra(LembreteAlarmScheduler.EXTRA_EMPREGO_ID, 7L)
            putExtra(LembreteAlarmScheduler.EXTRA_TIPO_MENSAGEM, TipoNotificacaoPonto.entries.first().name)
        }

        coVerify(timeout = ESPERA, exactly = 1) { app.peca<NotificacaoDiaRepository>().salvar(LocalDate.now(), any()) }
        coVerify(exactly = 1) {
            app.peca<LembreteNotificacaoService>().notificarLembreteHorario(TipoNotificacaoDia.INICIO, any(), any(), any())
        }
    }

    @Test
    fun `os dois receptores de teste do build de debug continuam funcionando`() {
        enviar(AssinaturaTestOverrideReceiver::class.java, AssinaturaTestOverrideReceiver.ACTION_DEBUG_ASSINATURA) {
            putExtra(AssinaturaTestOverrideReceiver.EXTRA_PLANO, "pro")
        }
        coVerify(timeout = ESPERA, exactly = 1) {
            app.peca<AssinaturaTestOverrideDataSource>().salvarPlanoOverride(PlanoAssinatura.PRO)
        }

        enviar(ChamadoSyncResetReceiver::class.java, ChamadoSyncResetReceiver.ACTION_DEBUG_RESET_SYNC)
        verify(timeout = ESPERA, exactly = 1) { app.peca<ChamadoSyncScheduler>().agendarSyncImediato() }
        coVerify(exactly = 1) {
            app.peca<ChamadoDao>().resetarVinculosRemotos()
            app.peca<ChamadoSyncOutboxDao>().limparTodos()
            app.peca<ChamadoSyncPreferences>().resetarEstadoSync()
        }
    }

    @Test
    fun `o relogio registra pelo caso de uso e recebe o estado`() {
        val servico = Robolectric.buildService(WearSyncListenerService::class.java).create().get()
        val registrar = app.peca<RegistrarPontoSemUiUseCase>()
        val sincronizar = app.peca<SyncPontoStatusWithWearUseCase>()
        coEvery { registrar(any(), any()) } returns RegistrarPontoSemUiUseCase.Resultado.Sucesso(mockk(relaxed = true), mockk(relaxed = true))

        servico.onMessageReceived(comando("outro"))
        servico.onMessageReceived(comando(WearSyncConstants.KEY_COMMAND_REGISTER))
        coVerify(timeout = ESPERA, exactly = 1) { sincronizar(false, null) }
        coVerify(exactly = 1) { registrar(false, OrigemRegistro.WEAR) }

        coEvery { registrar(any(), any()) } returns
            RegistrarPontoSemUiUseCase.Resultado.PrecisaAbrirApp(RegistrarPontoSemUiUseCase.Motivo.INTERVALO_MINIMO)
        servico.onMessageReceived(comando(WearSyncConstants.KEY_COMMAND_REGISTER))
        coVerify(timeout = ESPERA, exactly = 1) { sincronizar(true, app.getString(R.string.wear_bloqueio_intervalo_minimo)) }
    }

    @Test
    fun `chegar ao local enfileira o registro`() {
        every { GeofencingEvent.fromIntent(any()) } returns mockk {
            every { hasError() } returns false
            every { geofenceTransition } returns Geofence.GEOFENCE_TRANSITION_ENTER
        }
        GeofenceBroadcastReceiver().onReceive(app, Intent())
        verify(exactly = 1) { workManager.enqueue(match<WorkRequest> { it.workSpec.workerClassName == GeofenceWorker::class.java.name }) }
    }

    @Test
    fun `cada um dos oito widgets pede o redesenho ao ser posto na tela`() {
        assertThat(WIDGETS).hasSize(8)
        for (widget in WIDGETS) enviar(widget, AppWidgetManager.ACTION_APPWIDGET_ENABLED)
        verify(exactly = 8) {
            workManager.enqueueUniqueWork(WidgetUpdateWorker.WORK_NAME, ExistingWorkPolicy.REPLACE, any<OneTimeWorkRequest>())
        }
    }

    private companion object {
        const val ESPERA = 5_000L
        val PONTOS_DE_ENTRADA: List<Class<*>> = listOf(
            AssinaturaTestOverrideEntryPoint::class.java, ChamadoSyncResetEntryPoint::class.java,
            LembreteAlarmEntryPoint::class.java, ReagendarLembretesEntryPoint::class.java, WearSyncListenerEntryPoint::class.java
        )
    }
}
