package br.com.tlmacedo.meuponto.worker

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** A troca das duas filas avulsas depois de uma restauração (C-122, P18), com o WorkManager de verdade. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TrocaDasFilasAvulsasTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val filas = listOf(ChamadoSyncWorker.WORK_NAME, CloudSyncQueueWorker.WORK_NAME)

    @Before
    fun setup() = mockkStatic(WorkManagerImpl::class)

    @After
    fun desfazer() = unmockkStatic(WorkManagerImpl::class)

    private fun naFila(nome: String): List<WorkInfo> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(nome).get().filterNot { it.state.isFinished }

    private fun ids(): List<UUID> = filas.map { naFila(it).single().id }

    /** O agendamento de toda partida roda em paralelo com o passo 4: a ordem entre eles não pode importar. */
    @Test
    fun `a ordem entre o agendamento da partida e a troca nao muda o resultado`() = runBlocking {
        // Um só deste teste: o da biblioteca é único no processo e pode ter ficado de outro, com a pasta já apagada.
        val gerenciador = WorkManagerImpl(context, Configuration.Builder().build())
        every { WorkManagerImpl.getInstance(any<Context>()) } returns gerenciador
        val sync = mockk<ChamadoSyncRepository> { every { habilitado } returns true }
        val preferencias = mockk<PreferenciasGlobaisDataStore> {
            every { preferenciasGlobais } returns flowOf(PreferenciasGlobais(backupNuvemAtivo = true))
        }
        val chamados = ChamadoSyncScheduler(context, sync)
        val fotos = CloudImageSyncScheduler(context, preferencias)
        suspend fun agendar() {
            chamados.agendarSyncImediato()
            fotos.enqueueIfAutomaticBackupEnabled()
        }
        suspend fun trocar() {
            chamados.trocarSyncImediato()!!.await()
            fotos.trocarFilaSeHaBackup()!!.await()
        }

        agendar()
        val antigas = ids()
        agendar()
        assertWithMessage("no uso normal a fila não muda").that(ids()).isEqualTo(antigas)

        agendar(); trocar()
        val depoisDeTrocar = ids()
        assertThat(depoisDeTrocar).containsNoneIn(antigas)
        trocar(); agendar()
        assertThat(ids()).containsNoneIn(antigas + depoisDeTrocar)
    }
}
