package br.com.tlmacedo.meuponto.data.local.restauracao

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.ListenableWorker.Result
import androidx.work.Worker
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.PartidaSimulada
import br.com.tlmacedo.meuponto.worker.GeofenceWorker
import br.com.tlmacedo.meuponto.worker.LocalBackupWorker
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** O WorkManager numa partida com o portão fechado ou antes da injeção (C-122, spec §8.2, plano Tarefa 3.3). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class FabricaConformePortaoTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private lateinit var context: Application
    private val parametros = mockk<WorkerParameters>(relaxed = true)
    private val fechado = EstadoDoPortao.Fechado(MotivoDoPortao.NaoDecidido)
    private val instancia = WorkManagerImpl::class.java.getDeclaredField("sDefaultInstance").apply { isAccessible = true }
    private var instanciaAnterior: Any? = null

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        // É do processo, e o dos testes é um só: sem isto `getInstance` nem leria a configuração.
        instanciaAnterior = instancia.get(null)
        instancia.set(null, null)
    }

    @After
    fun encerrar() {
        instancia.set(null, instanciaAnterior)
        PortaoDaPartida.redefinir()
    }

    private fun WorkerFactory.criar(classe: String): ListenableWorker? = createWorker(context, classe, parametros)

    private fun resposta(tarefa: ListenableWorker?): Result = (tarefa as Worker).doWork()

    private fun partidaParada(estado: EstadoRestauracao, estragar: (PastasRestauracao) -> Unit): PartidaSimulada {
        val pastas = PastasRestauracao.de(context)
        pastas.trabalho.deleteRecursively()
        CenarioRestauracao(raiz = temporaria.root, auxiliaresAntigos = emptyMap(), pastas = pastas)
            .montar(estado, app = BuildConfig.VERSION_CODE)
        estragar(pastas)
        return PartidaSimulada(context).anexar().also {
            assertWithMessage("$estado").that(PortaoDaPartida.aberto).isFalse()
            it.app.onCreate()
        }
    }

    /** F11: o WorkManager lê a configuração ao ser acordado pelo sistema, e o `lateinit` nunca foi preenchido. */
    @Test
    fun `com a restauracao parada, ler a configuracao nao lanca e as tarefas so pedem nova tentativa`() {
        val paradas = mapOf<EstadoRestauracao, (PastasRestauracao) -> Unit>(
            // Nem aplicável nem recusável: há conteúdo em `antigo/` antes de a troca começar.
            EstadoRestauracao.PRONTO to { File(it.antigo(EstadoRestauracao.PRONTO), "banco/algo").writeText("x") },
            EstadoRestauracao.APLICANDO to { check(it.lista(EstadoRestauracao.APLICANDO).delete()) }
        )
        for ((estado, estragar) in paradas) {
            val fabrica = partidaParada(estado, estragar).app.workManagerConfiguration.workerFactory
            assertWithMessage("$estado").that(resposta(fabrica.criar(LocalBackupWorker::class.java.name))).isEqualTo(Result.retry())
            assertWithMessage("$estado").that(resposta(fabrica.criar(GeofenceWorker::class.java.name))).isEqualTo(Result.failure())
        }
    }

    @Test
    fun `o WorkManager inicia com o portao fechado`() {
        val app = partidaParada(EstadoRestauracao.APLICANDO) { check(it.lista(EstadoRestauracao.APLICANDO).delete()) }.app
        val iniciado = WorkManager.getInstance(app) as WorkManagerImpl
        val fabrica = iniciado.configuration.workerFactory
        assertThat(resposta(fabrica.criar("biblioteca.Tarefa"))).isEqualTo(Result.retry())
    }

    @Test
    fun `fechado, toda tarefa pede nova tentativa, menos a do local, que e descartada`() {
        val doHilt = mockk<WorkerFactory>()
        val fabrica = FabricaConformePortao({ fechado }, { doHilt })
        for (classe in listOf(LocalBackupWorker::class.java.name, "androidx.glance.session.SessionWorker")) {
            assertWithMessage(classe).that(resposta(fabrica.criar(classe))).isEqualTo(Result.retry())
        }
        assertThat(resposta(fabrica.criar(GeofenceWorker::class.java.name))).isEqualTo(Result.failure())
        verify(exactly = 0) { doHilt.createWorker(any<Context>(), any(), any()) }
    }

    @Test
    fun `aberto, espera a injecao e depois repassa, tambem com a configuracao lida antes`() {
        val daTarefa = mockk<ListenableWorker>()
        val doHilt = mockk<WorkerFactory>()
        every { doHilt.createWorker(any(), LocalBackupWorker::class.java.name, any()) } returns daTarefa
        every { doHilt.createWorker(any(), "biblioteca.Tarefa", any()) } returns null
        var injetada: WorkerFactory? = null
        val fabrica = FabricaConformePortao({ EstadoDoPortao.Aberto }, { injetada })

        assertThat(resposta(fabrica.criar(LocalBackupWorker::class.java.name))).isEqualTo(Result.retry())
        // Aberto, o registro por local não é descartado (spec §8.2): só o portão fechado o faz.
        assertThat(resposta(fabrica.criar(GeofenceWorker::class.java.name))).isEqualTo(Result.retry())

        injetada = doHilt
        assertThat(fabrica.criar(LocalBackupWorker::class.java.name)).isSameInstanceAs(daTarefa)
        // Nulo faz o WorkManager usar a criação padrão, como hoje com Glance e bibliotecas.
        assertThat(fabrica.criar("biblioteca.Tarefa")).isNull()
    }

    @Test
    fun `a configuracao do app lida antes da injecao nao lanca e serve depois dela`() {
        val app = PartidaSimulada(context).anexar().app
        assertThat(PortaoDaPartida.aberto).isTrue()
        val fabrica = app.workManagerConfiguration.workerFactory
        assertThat(resposta(fabrica.criar(LocalBackupWorker::class.java.name))).isEqualTo(Result.retry())

        app.workerFactory = mockk { every { createWorker(any(), any(), any()) } returns null }
        assertThat(fabrica.criar(LocalBackupWorker::class.java.name)).isNull()
    }
}
