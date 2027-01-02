package br.com.tlmacedo.meuponto

import android.app.Activity
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Bundle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.data.local.restauracao.ConclusaoDaRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.NotificacaoDeParada
import br.com.tlmacedo.meuponto.data.local.restauracao.PastasRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.data.service.MarcadorExclusaoConta
import br.com.tlmacedo.meuponto.presentation.bloqueio.ControleDeBloqueio
import br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateScheduler
import br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateWorker
import br.com.tlmacedo.meuponto.worker.AgendadorTarefasApp
import com.google.android.gms.ads.MobileAds
import com.google.common.truth.Truth.assertThat
import io.mockk.Called
import io.mockk.clearMocks
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkObject
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import timber.log.Timber
import java.io.File
import java.time.Duration
import java.util.concurrent.TimeUnit

/**
 * Quando a [MeuPontoApplication] de verdade repara as cinco periódicas (P18, spec §8.6, plano Tarefa 3.3).
 *
 * Cada [Processo] tem a aplicação, o relógio virtual e o `ProcessLifecycleOwner` dele. O de verdade é um só na JVM dos
 * testes e chegaria aqui já com telas de outro teste na conta. As peças injetadas são trocadas: o grafo real abriria o
 * Room em segundo plano (C-116).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ReparoDasPeriodicasTest {

    class Tela : Activity()
    class OutraTela : Activity()

    private lateinit var context: Application
    private lateinit var marcador: MarcadorExclusaoConta
    private val workManager = mockk<WorkManagerImpl>(relaxed = true)
    private val processos = mutableListOf<Processo>()
    private val telas = mutableListOf<ActivityController<out Activity>>()

    private inner class Processo(anexada: PartidaSimulada = PartidaSimulada(context).anexar()) {
        val agendador = mockk<AgendadorTarefasApp>(relaxed = true)
        val bloqueio = mockk<ControleDeBloqueio>(relaxed = true)
        val conclusao = mockk<ConclusaoDaRestauracao>(relaxed = true)
        private val relogio = TestCoroutineScheduler()
        private val escopo = CoroutineScope(SupervisorJob() + StandardTestDispatcher(relogio))
        private val dono = ProcessLifecycleOwner::class.java.getDeclaredConstructor().apply { isAccessible = true }.newInstance()

        init {
            processos += this
            ProcessLifecycleOwner::class.java.declaredMethods.single { it.name.startsWith("attach") }
                .apply { isAccessible = true }.invoke(dono, context)
            every { ProcessLifecycleOwner.get() } returns dono
            if (PortaoDaPartida.aberto) anexada.dispensarInjecao()
            anexada.app.apply {
                conclusaoDaRestauracao = conclusao
                assinaturaSyncManager = mockk(relaxed = true)
                assinaturaTestOverrideDataSource = mockk(relaxed = true)
                chamadoSyncScheduler = mockk(relaxed = true)
                controleDeBloqueio = bloqueio
                marcadorExclusao = marcador
                agendadorTarefas = agendador
                MeuPontoApplication::class.java.getDeclaredField("applicationScope")
                    .apply { isAccessible = true }.set(this, escopo)
                onCreate()
            }
            relogio.runCurrent()
        }

        fun avancar(ms: Long) {
            relogio.advanceTimeBy(ms)
            relogio.runCurrent()
        }

        /** Só vale se for no escopo da aplicação: é ele que sobrevive à tela. */
        fun exigirConclusoes(quantas: Int) {
            verify(exactly = quantas) { conclusao.iniciar(escopo) }
            confirmVerified(conclusao)
        }

        fun exigirReparos(quantos: Int) = verify(exactly = quantos) { agendador.repararPeriodicas() }

        fun morrer() = escopo.cancel()
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        marcador = MarcadorExclusaoConta(context)
        mockkObject(ProcessLifecycleOwner.Companion)
        mockkStatic(WorkManagerImpl::class, MobileAds::class)
        every { WorkManagerImpl.getInstance(any<Context>()) } returns workManager
        every { MobileAds.initialize(any(), any()) } returns Unit
    }

    @After
    fun encerrar() {
        telas.forEach { runCatching { it.pause().stop().destroy() } }
        processos.forEach { it.morrer() }
        unmockkStatic(WorkManagerImpl::class, MobileAds::class)
        unmockkObject(ProcessLifecycleOwner.Companion)
        Timber.uprootAll()
        PortaoDaPartida.redefinir()
    }

    private inline fun <reified A : Activity> abrir(salvo: Bundle? = null): ActivityController<A> =
        Robolectric.buildActivity(A::class.java).also { telas += it }.create(salvo).start().resume()

    private fun ActivityController<out Activity>.fechar() {
        pause().stop().destroy()
        telas.remove(this)
    }

    /** O `ON_STOP` do processo só sai 700 ms depois de a última tela parar. */
    private fun sairDoApp(tela: ActivityController<out Activity>) {
        tela.pause().stop()
        ShadowLooper.idleMainLooper(1_000, TimeUnit.MILLISECONDS)
    }

    @Test
    fun `partida sem tela so agenda, e nunca repara`() {
        val processo = Processo()
        processo.avancar(UM_DIA)
        coVerify(exactly = 1) { processo.agendador.agendar(dadosPreservados = true) }
        processo.exigirReparos(0)
    }

    /** C-122: sem esta chamada a restauração aplicada nunca termina nem avisa, e as migrações de dados não rodam. */
    @Test
    fun `a partida com o portao aberto inicia a conclusao da restauracao uma vez, mesmo sem tela`() {
        val processo = Processo()
        processo.exigirConclusoes(1)
        abrir<Tela>()
        processo.avancar(UM_DIA)
        processo.exigirConclusoes(1)
    }

    /** C-122: a restauração que estava parada terminou nesta partida, mesmo sem ninguém abrir o app. */
    @Test
    fun `a partida com o portao aberto cancela o aviso de restauracao parada`() {
        val gerenciador = context.getSystemService(NotificationManager::class.java)
        gerenciador.notify(NotificacaoDeParada.ID, Notification())
        Processo()
        assertThat(shadowOf(gerenciador).allNotifications).isEmpty()
    }

    @Test
    fun `a primeira tela repara uma vez, e so depois da espera`() {
        val processo = Processo()
        processo.avancar(60_000)
        abrir<Tela>()
        processo.avancar(ESPERA - 1)
        processo.exigirReparos(0)
        processo.avancar(1)
        processo.exigirReparos(1)
        processo.avancar(UM_DIA)
        processo.exigirReparos(1)
        coVerify(exactly = 1) { processo.agendador.agendar(any()) }
    }

    @Test
    fun `girar, abrir outra tela por cima e sair e voltar com o processo vivo nao repetem`() {
        val processo = Processo()
        val tela = abrir<Tela>()
        processo.avancar(ESPERA)

        tela.recreate()
        processo.avancar(ESPERA)
        val outra = abrir<OutraTela>()
        processo.avancar(ESPERA)
        outra.fechar()
        sairDoApp(tela)
        tela.restart().start().resume()
        processo.avancar(ESPERA)

        processo.exigirReparos(1)
    }

    /** Confere também que a volta chega mesmo ao observador: sem isso o teste acima passaria à toa. */
    @Test
    fun `sair antes da espera nao cancela o reparo, e voltar nao pede outro`() {
        val processo = Processo()
        val tela = abrir<Tela>()
        processo.avancar(ESPERA / 2)
        sairDoApp(tela)
        tela.restart().start().resume()
        verify(exactly = 2) { processo.bloqueio.aoVoltarAoPrimeiroPlano() }
        processo.avancar(ESPERA)
        processo.exigirReparos(1)
    }

    @Test
    fun `processo novo com estado salvo repara`() {
        val antigo = Processo()
        val tela = abrir<Tela>()
        antigo.avancar(ESPERA)
        val salvo = Bundle()
        tela.pause().stop().saveInstanceState(salvo)
        antigo.morrer()

        val novo = Processo()
        abrir<Tela>(salvo)
        novo.avancar(ESPERA)

        novo.exigirReparos(1)
        antigo.exigirReparos(1)
    }

    @Test
    fun `exclusao de conta pendente na abertura ou marcada durante a espera segura o reparo`() {
        marcador.marcarInicio()
        val pendente = Processo()
        val tela = abrir<Tela>()
        pendente.avancar(ESPERA)
        pendente.exigirReparos(0)
        coVerify(exactly = 1) { pendente.agendador.agendar(dadosPreservados = false) }
        tela.fechar()
        pendente.morrer()

        assertThat(marcador.limpar()).isTrue()
        val durante = Processo()
        abrir<Tela>()
        durante.avancar(ESPERA - 1)
        marcador.marcarInicio()
        durante.avancar(UM_DIA)
        durante.exigirReparos(0)
    }

    @Test
    fun `erro inesperado na partida sem a pasta de trabalho nao impede o onCreate de seguir`() {
        val processo = Processo(PartidaSimulada(context, aoConsultarBanco = { error("de teste") }).anexar())
        coVerify(exactly = 1) { processo.agendador.agendar(any()) }
    }

    @Test
    fun `com o portao fechado o app nao enfileira nada, nem com a tela aberta`() {
        val processo = Processo(PartidaSimulada(context, semBackup = { error("disco ilegível") }).anexar())
        assertThat(PortaoDaPartida.aberto).isFalse()
        abrir<Tela>()
        processo.avancar(UM_DIA)
        confirmVerified(processo.agendador)
        processo.exigirConclusoes(0)
        verify { workManager wasNot Called }
    }

    /** R12: o `scheduleNow` da Parada resolvida (ligado no PR 4) só devolve a si mesmo; as periódicas esperam uma tela. */
    @Test
    fun `parada resolvida em segundo plano nao repara, e redesenhar os widgets so enfileira a propria tarefa`() {
        val trabalho = PastasRestauracao.de(context).trabalho
        val intruso = File(trabalho, "desconhecido").apply { mkdirs() }
        Processo()
        assertThat(PortaoDaPartida.aberto).isFalse()

        check(intruso.delete())
        check(File(trabalho, EstadoRestauracao.PREPARANDO.pasta).mkdirs())
        val resolvida = Processo()
        assertThat(PortaoDaPartida.aberto).isTrue()
        clearMocks(workManager)
        every { workManager.enqueueUniqueWork(any<String>(), any(), any<OneTimeWorkRequest>()) } returns mockk()
        WidgetUpdateScheduler.scheduleNow(context)
        resolvida.avancar(UM_DIA)

        verify(exactly = 1) {
            workManager.enqueueUniqueWork(WidgetUpdateWorker.WORK_NAME, ExistingWorkPolicy.REPLACE, any<OneTimeWorkRequest>())
        }
        confirmVerified(workManager)
        resolvida.exigirReparos(0)
        abrir<Tela>()
        resolvida.avancar(ESPERA)
        resolvida.exigirReparos(1)
    }

    private companion object {
        /** O valor da spec §8.6 (S26), escrito à mão: a constante do app é privada. */
        const val ESPERA = 10_000L
        val UM_DIA: Long = Duration.ofDays(1).toMillis()
    }
}
