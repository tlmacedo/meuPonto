package br.com.tlmacedo.meuponto

import android.app.Application
import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.glance.GlanceId
import androidx.glance.action.actionParametersOf
import androidx.test.core.app.ApplicationProvider
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.data.local.restauracao.retratoDe
import br.com.tlmacedo.meuponto.data.receiver.GeofenceBroadcastReceiver
import br.com.tlmacedo.meuponto.data.service.MeuPontoFirebaseMessagingService
import br.com.tlmacedo.meuponto.data.service.wear.WearSyncConstants
import br.com.tlmacedo.meuponto.data.service.wear.WearSyncListenerService
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.presentation.MainActivity
import br.com.tlmacedo.meuponto.presentation.widget.WidgetRegistrarPontoActionCallback
import br.com.tlmacedo.meuponto.receiver.AssinaturaTestOverrideReceiver
import br.com.tlmacedo.meuponto.receiver.ChamadoSyncResetReceiver
import br.com.tlmacedo.meuponto.receiver.LembreteAlarmReceiver
import br.com.tlmacedo.meuponto.receiver.ReagendarLembretesReceiver
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.google.firebase.messaging.RemoteMessage
import io.mockk.Called
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Cada entrada do app com a restauração parada, linha a linha da spec §8.3 (C-122, plano Tarefa 3.4; as telas são do PR 4).
 *
 * A aplicação é a vazia do Android, sem grafo do Hilt: quem buscar uma dependência antes de conferir o portão lança. No fim
 * de cada teste, `files/` e `databases/` estão como no começo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class EntradasComPortaoFechadoTest {

    private lateinit var context: Application
    private lateinit var antes: List<Map<String, String>>
    private val workManager = mockk<WorkManagerImpl>(relaxed = true)
    private val relogio = mockk<DataClient>()

    private fun disco() = listOf(context.filesDir, context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME).parentFile!!)
        .map { if (it.exists()) retratoDe(it) else emptyMap() }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        PortaoDaPartida.redefinir()
        mockkStatic(WorkManagerImpl::class, GeofencingEvent::class, Wearable::class)
        every { WorkManagerImpl.getInstance(any<Context>()) } returns workManager
        every { Wearable.getDataClient(any<Context>()) } returns relogio
        antes = disco()
    }

    @After
    fun encerrar() {
        unmockkStatic(WorkManagerImpl::class, GeofencingEvent::class, Wearable::class)
        assertThat(disco()).isEqualTo(antes)
        verify { workManager wasNot Called }
    }

    private fun receber(receptor: BroadcastReceiver, acao: String, extras: Intent.() -> Unit = {}) {
        // Direto, sem o sistema: um erro dentro do receptor chega ao teste.
        receptor.onReceive(context, Intent(acao).apply(extras))
        ShadowLooper.idleMainLooper()
    }

    @Test
    fun `lembrete, reagendamento e os dois receptores de teste retornam sem buscar dependencia`() {
        receber(LembreteAlarmReceiver(), LembreteAlarmScheduler.ACTION_LEMBRETE)
        receber(ReagendarLembretesReceiver(), Intent.ACTION_BOOT_COMPLETED)
        receber(AssinaturaTestOverrideReceiver(), AssinaturaTestOverrideReceiver.ACTION_DEBUG_ASSINATURA) {
            putExtra(AssinaturaTestOverrideReceiver.EXTRA_PLANO, "PRO")
        }
        receber(ChamadoSyncResetReceiver(), ChamadoSyncResetReceiver.ACTION_DEBUG_RESET_SYNC)
    }

    /** O registro sairia na hora em que a tarefa rodasse, e não na da chegada (P9). */
    @Test
    fun `chegar ao local nao enfileira`() {
        every { GeofencingEvent.fromIntent(any()) } returns mockk {
            every { hasError() } returns false
            every { geofenceTransition } returns Geofence.GEOFENCE_TRANSITION_ENTER
        }
        receber(GeofenceBroadcastReceiver(), "")
    }

    /** Remover o widget e mudar o tamanho também gravam em `datastore`, e não passam por `onUpdate`. */
    @Test
    fun `os oito widgets ignoram qualquer aviso do sistema`() {
        val ids = intArrayOf(1)
        for (widget in WIDGETS) {
            val receptor = widget.getDeclaredConstructor().newInstance()
            receber(receptor, AppWidgetManager.ACTION_APPWIDGET_ENABLED)
            receber(receptor, AppWidgetManager.ACTION_APPWIDGET_UPDATE) { putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids) }
            receber(receptor, AppWidgetManager.ACTION_APPWIDGET_DELETED) { putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 1) }
            receber(receptor, AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED) {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 1)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, Bundle())
            }
        }
    }

    @Test
    fun `o botao do widget nao registra e abre o app`() {
        runBlocking { WidgetRegistrarPontoActionCallback().onAction(context, object : GlanceId {}, actionParametersOf()) }
        assertThat(shadowOf(context).nextStartedActivity.component!!.className).isEqualTo(MainActivity::class.java.name)
    }

    /**
     * Trabalhado, saldo do dia e banco vão como `--:--`: ausentes, o relógio os mostraria como zero de verdade. Os dois
     * saldos aparecem em vermelho até a C-152, porque o texto começa com "-". Os outros campos não vão: sem
     * `em_expediente`, o relógio mostra FORA e o botão ENTRADA.
     */
    @Test
    @Config(qualifiers = "pt-rBR")
    fun `o relogio recebe o pedido de abrir o app, sem registrar`() {
        val enviado = slot<PutDataRequest>()
        every { relogio.putDataItem(any()) } returns Tasks.forResult(mockk())
        val servico = Robolectric.buildService(WearSyncListenerService::class.java).create().get()

        servico.onMessageReceived(comando("outro"))
        servico.onMessageReceived(comando(WearSyncConstants.KEY_COMMAND_REGISTER))

        // A captura fica na conferência: no `every`, a chamada já conta antes de o valor ser guardado pela outra thread.
        verify(timeout = 5_000, exactly = 1) { relogio.putDataItem(capture(enviado)) }
        assertThat(enviado.captured.uri.path).isEqualTo(WearSyncConstants.PATH_PONTO_STATUS)
        val dados = DataMap.fromByteArray(enviado.captured.data!!)
        assertThat(dados.getBoolean(WearSyncConstants.KEY_PRECISA_ABRIR_APP)).isTrue()
        assertThat(dados.getString(WearSyncConstants.KEY_MOTIVO_BLOQUEIO))
            .isEqualTo("Abra o Meu Ponto no celular para concluir a restauração.")
        val valores = listOf(
            WearSyncConstants.KEY_TRABALHADO, WearSyncConstants.KEY_SALDO_DIA, WearSyncConstants.KEY_SALDO_ATUAL
        )
        assertThat(valores.associateWith { dados.getString(it) }).isEqualTo(valores.associateWith { "--:--" })
        assertThat(dados.keySet()).containsExactly(
            WearSyncConstants.KEY_PRECISA_ABRIR_APP, WearSyncConstants.KEY_MOTIVO_BLOQUEIO, "timestamp",
            *valores.toTypedArray()
        )
    }

    /** Não muda: só mostra a notificação, sem Hilt nem banco. */
    @Test
    fun `a mensagem do Firebase continua aparecendo`() {
        val servico = Robolectric.buildService(MeuPontoFirebaseMessagingService::class.java).create().get()
        servico.onMessageReceived(RemoteMessage.Builder("teste").addData("titulo", "Título").addData("corpo", "Corpo").build())
        val notificacoes = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications
        assertWithMessage("notificações").that(notificacoes).hasSize(1)
    }
}
