package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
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
import org.junit.Assert.assertEquals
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

    private val periodicas = listOf(
        TrashCleanupWorker.WORK_NAME,
        "widget_update_periodic",
        AlertaJornadaESaldoWorker.WORK_NAME,
        CheckAppUpdateWorker.WORK_NAME,
        SincronizarMensagensWorker.WORK_NAME
    )

    /**
     * Nas cinco, uma vez cada, e nenhuma com outra política. `KEEP` em [AgendadorTarefasApp.agendar] é o que impede o reparo
     * de voltar à partida do processo, onde ele perdia a própria tarefa (F27).
     */
    private fun verificarPeriodicos(politica: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.KEEP) {
        periodicas.forEach { nome ->
            verify(exactly = 1) { workManager.enqueueUniquePeriodicWork(nome, politica, any()) }
        }
        verify(exactly = periodicas.size) { workManager.enqueueUniquePeriodicWork(any(), any(), any()) }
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
    fun `reparar enfileira as mesmas cinco com UPDATE, e nada alem delas`() {
        agendador.repararPeriodicas()

        verificarPeriodicos(ExistingPeriodicWorkPolicy.UPDATE)
        confirmVerified(workManager, lembretes, chamados, backups, fotos)
    }

    @Test
    fun `falha ao reparar uma nao impede as outras`() {
        for (ruim in periodicas) {
            clearMocks(workManager)
            every { workManager.enqueueUniquePeriodicWork(ruim, any(), any()) } throws IllegalStateException("x")
            agendador.repararPeriodicas()
            verificarPeriodicos(ExistingPeriodicWorkPolicy.UPDATE)
        }
    }

    /** Uma tarefa de cada nome em qualquer ordem: o WorkManager só guarda uma por nome único, e nome, período e condições são os mesmos. */
    @Test
    fun `agendar e reparar fazem os mesmos pedidos, em qualquer ordem`() = runTest {
        for (ordem in listOf<List<suspend () -> Unit>>(
            listOf({ agendador.agendar() }, { agendador.repararPeriodicas() }),
            listOf({ agendador.repararPeriodicas() }, { agendador.agendar() })
        )) {
            clearMocks(workManager)
            val pedidos = mutableListOf<Pair<String, PeriodicWorkRequest>>()
            every { workManager.enqueueUniquePeriodicWork(any(), any(), any()) } answers {
                pedidos += firstArg<String>() to thirdArg()
                mockk()
            }
            ordem.forEach { it() }

            assertEquals(periodicas.toSet(), pedidos.map { it.first }.toSet())
            for ((nome, doNome) in pedidos.groupBy({ it.first }, { it.second.workSpec })) {
                assertEquals(nome, 2, doNome.size)
                assertEquals(nome, 1, doNome.map { listOf(it.workerClassName, it.intervalDuration, it.constraints) }.toSet().size)
            }
        }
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
