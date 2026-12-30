package br.com.tlmacedo.meuponto.data.local.database.util

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager.CheckpointMode
import br.com.tlmacedo.meuponto.domain.usecase.backup.ImpressaoDigitalDadosBackup
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Trinco que barra o acesso direto ao banco (`openHelper`) depois que ele é fechado para troca
 * (C-122, spec §2.4.1, "Exigência nova"). O `RoomDepoisDeFecharTest` mostra o defeito: sem o
 * trinco, `openHelper.writableDatabase` depois de `close()` reabre o banco e, sem arquivo, cria um
 * banco novo. Aqui os dois componentes de produção que usam esse caminho são montados pelo
 * construtor interno, com a abertura passando pelo trinco, sobre um Room real.
 *
 * A ligação de produção (construtores `@Inject`) e o teste com a restauração real são do PR 3.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class TrincoTrocaBancoTest {

    private lateinit var context: Context
    private lateinit var database: MeuPontoDatabase
    private lateinit var arquivoDb: File
    private val trinco = TrincoTrocaBanco()

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.databaseBuilder(context, MeuPontoDatabase::class.java, MeuPontoDatabase.DATABASE_NAME)
            .addMigrations(*MeuPontoDatabase.MIGRATIONS)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()
        arquivoDb = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
        runBlocking { database.empregoDao().inserir(EmpregoEntity(nome = "Atual")) }
    }

    @After
    fun limpar() {
        runCatching { database.close() }
        // Se alguma abertura escapou do trinco, a conexão nova ficou fora do close() do Room.
        runCatching { database.openHelper.close() }
        context.deleteDatabase(MeuPontoDatabase.DATABASE_NAME)
    }

    private fun auxiliar(sufixo: String) = File(arquivoDb.path + sufixo)

    private fun gerenciador() = DatabaseCheckpointManager { trinco.seLiberado { database.openHelper.writableDatabase } }

    private fun impressaoDigital() = ImpressaoDigitalDadosBackup(
        abrirBanco = { trinco.seLiberado { database.openHelper.readableDatabase } },
        colunasIgnoradas = ImpressaoDigitalDadosBackup.COLUNAS_IGNORADAS,
        tabelas = ImpressaoDigitalDadosBackup.TABELAS_INCLUIDAS,
        diretorioDataStore = { null }
    )

    /** O que a restauração fará: arma o trinco, fecha o banco e deixa o caminho oficial sem arquivo. */
    private fun armarFecharEApagar() {
        trinco.armar()
        database.close()
        listOf(arquivoDb, auxiliar("-wal"), auxiliar("-shm"), auxiliar("-journal")).forEach { it.delete() }
        assertWithMessage("o banco oficial foi apagado").that(arquivoDb.exists()).isFalse()
    }

    private fun assertBancoNaoFoiRecriado() {
        assertWithMessage("o .db foi recriado no caminho oficial").that(arquivoDb.exists()).isFalse()
        assertWithMessage("um -wal apareceu no caminho oficial").that(auxiliar("-wal").exists()).isFalse()
    }

    @Test
    fun `liberado roda a abertura e devolve o que ela devolveu`() {
        var aberturas = 0

        val valor = trinco.seLiberado { aberturas++; "conexao" }

        assertThat(valor).isEqualTo("conexao")
        assertThat(aberturas).isEqualTo(1)
        assertThat(trinco.fechadoParaTroca).isFalse()
    }

    @Test
    fun `armado barra na hora sem rodar a abertura e nao desarma`() {
        var aberturas = 0
        trinco.armar()
        trinco.armar()

        repeat(3) {
            val erro = runCatching { trinco.seLiberado { aberturas++ } }.exceptionOrNull()
            assertThat(erro).isInstanceOf(BancoFechadoParaTrocaException::class.java)
        }

        assertThat(aberturas).isEqualTo(0)
        assertThat(trinco.fechadoParaTroca).isTrue()
    }

    @Test
    fun `falha da abertura sai como veio e nao arma o trinco`() {
        val erro = runCatching { trinco.seLiberado<Unit> { throw IllegalStateException("abertura falhou") } }
            .exceptionOrNull()

        assertThat(erro).hasMessageThat().isEqualTo("abertura falhou")
        assertThat(trinco.fechadoParaTroca).isFalse()
        assertThat(trinco.seLiberado { 1 }).isEqualTo(1)
    }

    @Test
    fun `checkpoint real com o trinco armado falha sem reabrir nem recriar o banco`() = runBlocking {
        val gerenciador = gerenciador()
        // Antes de armar o componente real funciona pelo trinco.
        assertThat(gerenciador.checkpointWithStats(CheckpointMode.TRUNCATE).success).isTrue()

        armarFecharEApagar()

        val resultado = gerenciador.checkpointWithStats(CheckpointMode.TRUNCATE)
        assertThat(resultado.success).isFalse()
        // Não é "ocupado" (sem erro): é erro, e a mensagem é a do trinco.
        assertThat(resultado.error).contains("Banco fechado para troca")
        assertThat(gerenciador.checkpoint()).isFalse()
        assertThat(gerenciador.checkpointSync()).isFalse()
        val ocupadosAntes = gerenciador.checkpointsDeBackupOcupados
        assertThat(gerenciador.prepareForBackup()).isFalse()
        // O backup que tentar rodar agora não pode ser dado como confirmado.
        assertThat(gerenciador.checkpointsDeBackupOcupados).isEqualTo(ocupadosAntes + 1)
        assertBancoNaoFoiRecriado()
    }

    @Test
    fun `impressao digital real com o trinco armado falha sem reabrir nem recriar o banco`() {
        val impressaoDigital = impressaoDigital()
        assertThat(runBlocking { impressaoDigital.calcular() }).hasLength(64)

        armarFecharEApagar()

        val erro = runCatching { runBlocking { impressaoDigital.calcular() } }.exceptionOrNull()
        assertThat(erro).isInstanceOf(BancoFechadoParaTrocaException::class.java)
        assertBancoNaoFoiRecriado()
    }

    @Test
    fun `conexao obtida antes de armar nao serve mais depois de o banco fechar`() {
        // Quem abriu um instante antes de o trinco armar fica com a conexão na mão.
        val conexao = trinco.seLiberado { database.openHelper.writableDatabase }

        armarFecharEApagar()

        val uso = runCatching { conexao.query("SELECT COUNT(*) FROM empregos").use { it.moveToFirst() } }
        assertWithMessage("a conexão antiga ainda funcionou: %s", uso).that(uso.isFailure).isTrue()
        assertBancoNaoFoiRecriado()
    }

    @Test
    fun `nenhuma abertura comeca nem esta em curso depois de armar`() {
        val emAbertura = AtomicInteger(0)
        val aberturas = AtomicInteger(0)
        val aberturasComTrincoArmado = AtomicInteger(0)
        val inesperado = AtomicReference<Throwable?>()
        val aquecidas = CountDownLatch(ABERTURAS_DE_AQUECIMENTO)

        val threads = List(THREADS) { indice ->
            Thread({
                try {
                    while (true) {
                        trinco.seLiberado {
                            emAbertura.incrementAndGet()
                            // Dá chance de o armar() entrar no meio, se a trava não segurasse.
                            Thread.yield()
                            if (trinco.fechadoParaTroca) aberturasComTrincoArmado.incrementAndGet()
                            aberturas.incrementAndGet()
                            emAbertura.decrementAndGet()
                        }
                        aquecidas.countDown()
                    }
                } catch (e: BancoFechadoParaTrocaException) {
                    // Fim esperado: barrada depois de armar.
                } catch (e: Throwable) {
                    inesperado.compareAndSet(null, e)
                }
            }, "c122-trinco-$indice").apply { isDaemon = true }
        }
        threads.forEach { it.start() }
        assertWithMessage("as threads abriram o banco antes de armar")
            .that(aquecidas.await(LIMITE_MS, TimeUnit.MILLISECONDS)).isTrue()

        trinco.armar()
        val emCursoAoArmar = emAbertura.get()
        val aberturasAoArmar = aberturas.get()

        threads.forEach { it.join(LIMITE_MS) }
        threads.forEach { thread ->
            if (thread.isAlive) thread.interrupt()
            thread.join(LIMITE_MS)
            assertWithMessage("a thread %s terminou", thread.name).that(thread.isAlive).isFalse()
        }
        assertWithMessage("erro inesperado numa thread").that(inesperado.get()).isNull()
        assertWithMessage("aberturas em curso quando armar() devolveu").that(emCursoAoArmar).isEqualTo(0)
        assertWithMessage("aberturas que viram o trinco armado no meio").that(aberturasComTrincoArmado.get()).isEqualTo(0)
        assertWithMessage("aberturas depois de armar").that(aberturas.get()).isEqualTo(aberturasAoArmar)
    }

    @Test
    fun `checkpoints reais em paralelo com o fechamento nao recriam o banco`() {
        val gerenciador = gerenciador()
        val parar = AtomicBoolean(false)
        val tentativasDepoisDeApagar = AtomicInteger(0)
        val apagou = AtomicBoolean(false)
        val inesperado = AtomicReference<Throwable?>()
        val aquecidas = CountDownLatch(THREADS)

        // O backup automático e os envios para a nuvem pedindo checkpoint enquanto a restauração fecha.
        val threads = List(THREADS) { indice ->
            Thread({
                try {
                    var primeira = true
                    while (!parar.get()) {
                        gerenciador.checkpointSync(CheckpointMode.PASSIVE)
                        if (primeira) { aquecidas.countDown(); primeira = false }
                        if (apagou.get()) tentativasDepoisDeApagar.incrementAndGet()
                    }
                } catch (e: Throwable) {
                    inesperado.compareAndSet(null, e)
                }
            }, "c122-checkpoint-$indice").apply { isDaemon = true }
        }
        threads.forEach { it.start() }
        try {
            assertWithMessage("as threads fizeram checkpoint antes de armar")
                .that(aquecidas.await(LIMITE_MS, TimeUnit.MILLISECONDS)).isTrue()

            armarFecharEApagar()
            apagou.set(true)

            // Só afirma depois de as threads terem tentado de verdade com o caminho oficial vazio.
            val prazo = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(LIMITE_MS)
            while (tentativasDepoisDeApagar.get() < TENTATIVAS_DEPOIS_DE_APAGAR && System.nanoTime() < prazo) {
                Thread.sleep(5)
            }
        } finally {
            parar.set(true)
            threads.forEach { it.join(LIMITE_MS) }
            threads.forEach { thread ->
                if (thread.isAlive) thread.interrupt()
                thread.join(LIMITE_MS)
            }
        }
        threads.forEach { assertWithMessage("a thread %s terminou", it.name).that(it.isAlive).isFalse() }
        assertWithMessage("erro inesperado numa thread").that(inesperado.get()).isNull()
        assertWithMessage("tentativas de checkpoint com o caminho oficial vazio")
            .that(tentativasDepoisDeApagar.get()).isAtLeast(TENTATIVAS_DEPOIS_DE_APAGAR)
        assertBancoNaoFoiRecriado()
    }

    private companion object {
        const val THREADS = 4
        const val ABERTURAS_DE_AQUECIMENTO = 200
        const val TENTATIVAS_DEPOIS_DE_APAGAR = 200
        const val LIMITE_MS = 10_000L
    }
}
