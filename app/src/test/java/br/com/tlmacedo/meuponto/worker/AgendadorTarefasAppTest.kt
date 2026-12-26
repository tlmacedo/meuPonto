package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AgendadorTarefasAppTest {

    private val context = mockk<Context>(relaxed = true)
    private val lembretes = mockk<AgendarLembretesUseCase>(relaxed = true)
    private val chamados = mockk<ChamadoSyncScheduler>(relaxed = true)
    private val backups = mockk<BackupScheduler>(relaxed = true)
    private val fotos = mockk<CloudImageSyncScheduler>(relaxed = true)
    private val workManager = mockk<WorkManagerImpl>(relaxed = true)
    private val agendador = AgendadorTarefasApp(context, lembretes, chamados, backups, fotos)

    @Before
    fun preparar() {
        mockkStatic(WorkManagerImpl::class)
        every { WorkManagerImpl.getInstance(any<Context>()) } returns workManager
    }

    @After
    fun encerrar() = unmockkStatic(WorkManagerImpl::class)

    private fun verificarPeriodicos() {
        listOf(
            TrashCleanupWorker.WORK_NAME,
            "widget_update_periodic",
            AlertaJornadaESaldoWorker.WORK_NAME,
            CheckAppUpdateWorker.WORK_NAME,
            SincronizarMensagensWorker.WORK_NAME
        ).forEach { nome ->
            verify { workManager.enqueueUniquePeriodicWork(nome, any(), any()) }
        }
    }

    @Test
    fun `com os dados preservados agenda tudo`() = runTest {
        agendador.agendar()

        verificarPeriodicos()
        coVerify { lembretes() }
        verify { chamados.agendarSyncImediato() }
        coVerify { chamados.ajustarAgendamentoPeriodico() }
        coVerify { backups.reagendarTodosAtivos() }
        coVerify { fotos.enqueueIfAutomaticBackupEnabled() }
    }

    @Test
    fun `sem os dados do usuario nao agenda backup nem sync de chamados`() = runTest {
        agendador.agendar(dadosPreservados = false)

        verificarPeriodicos()
        coVerify(exactly = 0) { backups.reagendarTodosAtivos() }
        verify(exactly = 0) { chamados.agendarSyncImediato() }
        coVerify(exactly = 0) { chamados.ajustarAgendamentoPeriodico() }
        coVerify(exactly = 0) { fotos.enqueueIfAutomaticBackupEnabled() }
    }

    @Test
    fun `falha em um agendamento nao impede os demais`() = runTest {
        coEvery { lembretes() } throws IllegalStateException("x")

        agendador.agendar()

        verificarPeriodicos()
        coVerify { backups.reagendarTodosAtivos() }
    }

    @Test
    fun `periodicos sao enfileirados sem esperar as etapas suspensas`() = runTest {
        coEvery { lembretes() } coAnswers { awaitCancellation() }

        val job = launch { agendador.agendar() }
        runCurrent()

        verificarPeriodicos()
        job.cancel()
    }
}
