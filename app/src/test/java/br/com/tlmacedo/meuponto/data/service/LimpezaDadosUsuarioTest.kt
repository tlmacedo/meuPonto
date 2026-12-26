package br.com.tlmacedo.meuponto.data.service

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Operation
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.wear.WearSyncService
import com.google.android.gms.tasks.Tasks
import com.google.common.util.concurrent.ListenableFuture
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.util.security.SecureTokenStorage
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import timber.log.Timber
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class LimpezaDadosUsuarioTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val preferencias = mockk<PreferenciasRepository>(relaxed = true)
    private val globais = mockk<PreferenciasGlobaisDataStore>(relaxed = true)
    private val notificacoes = mockk<NotificacaoDiaRepository>(relaxed = true)
    private val tokens = mockk<SecureTokenStorage>(relaxed = true)
    private val chamados = mockk<ChamadoSyncPreferences>(relaxed = true)

    private val alarmes = mockk<LembreteAlarmScheduler>(relaxed = true)
    private val geofence = mockk<GeofenceManager> {
        every { pararMonitoramento() } returns Tasks.forResult(null)
    }
    private val relogio = mockk<WearSyncService>(relaxed = true)
    private val workManager = mockk<WorkManagerImpl>(relaxed = true) {
        every { cancelAllWork() } returns operacao(concluido())
        every { pruneWork() } returns operacao(concluido())
    }

    private val limpeza = LimpezaDadosUsuario(
        context, preferencias, globais, mockk(relaxed = true), notificacoes,
        tokens, chamados, alarmes, geofence, relogio
    )

    private val logs = mutableListOf<String>()
    private val arvore = object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            logs += message
        }
    }

    @Before
    fun preparar() {
        Timber.plant(arvore)
        mockkStatic(WorkManagerImpl::class)
        every { WorkManagerImpl.getInstance(any<Context>()) } returns workManager
    }

    @After
    fun encerrar() {
        Timber.uproot(arvore)
        unmockkStatic(WorkManagerImpl::class)
    }

    private fun concluido(): ListenableFuture<Operation.State.SUCCESS> =
        com.google.common.util.concurrent.Futures.immediateFuture(Operation.SUCCESS)

    private fun operacao(futuro: ListenableFuture<Operation.State.SUCCESS>) =
        mockk<Operation> { every { result } returns futuro }

    @Test
    fun `falha ao cancelar tarefas e devolvida e os demais agendamentos ficam como estao`() = runBlocking {
        every { workManager.cancelAllWork() } throws IllegalStateException("sem work")

        assertThat(limpeza.cancelarAgendamentos()).containsExactly("agendamento.tarefas")
        verify(exactly = 0) { alarmes.cancelarTodos() }
    }

    @Test
    fun `falha na limpeza do historico de tarefas nao aborta a exclusao`() = runBlocking {
        every { workManager.pruneWork() } throws IllegalStateException("x")

        assertThat(limpeza.cancelarAgendamentos()).isEmpty()
        verify { alarmes.cancelarTodos() }
    }

    @Test
    fun `falha assincrona do geofence vai para o log sem mudar o resultado`() = runBlocking {
        every { geofence.pararMonitoramento() } returns Tasks.forException(IllegalStateException("gps"))

        assertThat(limpeza.cancelarAgendamentos()).isEmpty()
        assertThat(logs.any { "agendamento.geofence" in it }).isTrue()
    }

    @Test
    fun `falha do relogio e de melhor esforco`() = runBlocking {
        coEvery {
            relogio.syncPontoStatus(any(), any(), any(), any(), any(), any(), any(), any())
        } throws IllegalStateException("x")

        assertThat(limpeza.apagarDados()).isEmpty()
        assertThat(logs.any { "tela.relogio" in it }).isTrue()
    }

    @Test
    fun `cache que nao pode ser listado e registrado como falha do passo`() = runBlocking {
        context.cacheDir.mkdirs()
        context.cacheDir.setReadable(false)
        try {
            assertThat(limpeza.apagarDados()).isEmpty()
            // O Timber anexa a pilha do erro à mensagem: só a primeira linha é o texto do log.
            assertThat(logs.any { it.lineSequence().first().endsWith("falha em cache") }).isTrue()
        } finally {
            context.cacheDir.setReadable(true)
        }
    }

    private fun arquivo(base: File, caminho: String) =
        File(base, caminho).apply {
            parentFile?.mkdirs()
            writeText(CONTEUDO)
        }

    @Test
    fun `apagarDados remove arquivos, preferencias e tokens`() = runBlocking {
        val apagados = listOf("comprovantes/1/a.jpg", ".trash/b.jpg", "logos/c.png", "chamados/X/d.json")
            .map { arquivo(context.filesDir, it) } + arquivo(context.cacheDir, "temp_camera/e.jpg")
        val log = arquivo(context.filesDir, "logs/app.log")
        val catalogoRemoto = arquivo(context.filesDir, "notificacoes/catalogo.json")

        val falhas = limpeza.apagarDados()

        assertThat(falhas).isEmpty()
        assertThat(apagados.filter { it.exists() }).isEmpty()
        // O logger segue ativo e pode recriar o arquivo; o que importa é o conteúdo antigo sumir.
        assertThat(log.exists() && CONTEUDO in log.readText()).isFalse()
        assertThat(catalogoRemoto.exists()).isTrue()
        coVerify { preferencias.limparTudo() }
        coVerify { globais.limparTudo() }
        coVerify { notificacoes.limparTudo() }
        verify { tokens.clearAll() }
        verify { chamados.resetarEstadoSync() }
    }

    @Test
    fun `apagarDados informa a pasta que nao pode ser apagada e segue com as demais`() = runBlocking {
        val preso = arquivo(context.filesDir, "comprovantes/1/a.jpg")
        val logo = arquivo(context.filesDir, "logos/c.png")
        preso.parentFile!!.setWritable(false)

        try {
            val falhas = limpeza.apagarDados()

            assertThat(falhas).contains("pasta:comprovantes")
            assertThat(logo.exists()).isFalse()
        } finally {
            preso.parentFile!!.setWritable(true)
        }
    }

    private companion object {
        const val CONTEUDO = "registro-anterior-do-usuario"
    }
}
