package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.atomic.AtomicReference

/**
 * Caracterização da C-122, hipótese H1 (spec §2.4): o que o Room faz com uma consulta que chega
 * depois de `database.close()`. Três desfechos possíveis: reabre o banco, lança ou não termina no
 * limite de 5 s.
 *
 * Medido em 2026-12-29 (Room 2.7.0 no Robolectric): a consulta suspensa de um DAO NÃO TERMINA no
 * limite e não recria o arquivo; só a consulta direta pelo `openHelper` reabre o banco. O teste
 * prova "não terminou em 5 s", não "trava para sempre", e não vale como prova do aparelho. Ou seja,
 * H1 não se confirmou para os DAOs da mesma instância: quem recria um banco vazio na janela é uma
 * conexão aberta por fora do DAO (em produção: `DatabaseCheckpointManager` e
 * `ImpressaoDigitalDadosBackup`) ou OUTRA instância do Room (ver `RestauracaoLocalJanelaTest`).
 *
 * O banco é montado como em `di/DatabaseModule.kt` (mesmas migrações e a mesma regra de downgrade),
 * sem `allowMainThreadQueries`. A Application é vazia para que o Room do app não abra o mesmo
 * `meuponto.db` em segundo plano (C-116).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class RoomDepoisDeFecharTest {

    enum class Desfecho { REABRIU, LANCOU, NAO_TERMINOU }

    /** O que a consulta devolveu ([valor]) ou lançou ([erro]), para a mensagem da asserção. */
    data class Medicao(val desfecho: Desfecho, val valor: Any? = null, val erro: Throwable? = null)

    private lateinit var context: Context
    private lateinit var database: MeuPontoDatabase
    private lateinit var arquivoDb: File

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
        // Se a consulta reabriu o banco, a conexão nova pode ter ficado fora do close() do Room.
        runCatching { database.openHelper.close() }
        context.deleteDatabase(MeuPontoDatabase.DATABASE_NAME)
    }

    /**
     * Roda [consulta] em outra thread, com join de 5 s. Se não terminar no limite, registra onde a
     * thread estava parada, interrompe e **espera ela terminar** antes de devolver: sem isso a thread
     * seguiria viva usando o Room enquanto o `@After` fecha e apaga o banco, e vazaria para o
     * próximo teste (apontamento da revisão do Codex).
     * Se nem interrompida ela terminar, o teste falha de forma explícita aqui; não há como matar
     * uma thread na JVM. O banco usa o nome oficial de propósito (é o caminho que a restauração
     * troca) e o Robolectric dá a cada teste um diretório de dados próprio, então os arquivos não
     * são compartilhados com os outros testes.
     */
    private fun medir(consulta: () -> Any?): Medicao {
        val valor = AtomicReference<Any?>()
        val erro = AtomicReference<Throwable?>()
        val thread = Thread({
            try {
                valor.set(consulta())
            } catch (e: Throwable) {
                erro.set(e)
            }
        }, "c122-consulta-depois-de-fechar").apply { isDaemon = true }
        thread.start()
        thread.join(LIMITE_MS)
        return when {
            thread.isAlive -> {
                val ondeParou = thread.stackTrace.take(6).joinToString(" <- ")
                thread.interrupt()
                thread.join(LIMITE_MS)
                assertWithMessage("a thread da consulta terminou depois de interrompida (parada em: %s)", ondeParou)
                    .that(thread.isAlive).isFalse()
                Medicao(Desfecho.NAO_TERMINOU, erro = IllegalStateException("parada em: $ondeParou"))
            }
            erro.get() != null -> Medicao(Desfecho.LANCOU, erro = erro.get())
            else -> Medicao(Desfecho.REABRIU, valor = valor.get())
        }
    }

    private fun auxiliar(sufixo: String) = File(arquivoDb.path + sufixo)

    @Test
    fun `consulta suspensa do DAO depois de fechar nao termina no limite e nao reabre`() {
        database.close()

        val medicao = medir { runBlocking { database.empregoDao().contarTodos() } }

        assertWithMessage("desfecho da consulta do DAO depois de close(): %s", medicao)
            .that(medicao.desfecho).isEqualTo(Desfecho.NAO_TERMINOU)
    }

    @Test
    fun `consulta direta pelo openHelper depois de fechar reabre o banco`() {
        database.close()

        val medicao = medir {
            database.openHelper.writableDatabase.query("SELECT 1").use { it.moveToFirst(); it.getInt(0) }
        }

        assertWithMessage("desfecho da consulta pelo openHelper depois de close(): %s", medicao)
            .that(medicao.desfecho).isEqualTo(Desfecho.REABRIU)
        assertWithMessage("valor lido").that(medicao.valor).isEqualTo(1)
    }

    @Test
    fun `sem arquivo no caminho oficial a consulta do DAO nao termina no limite e nao recria o banco`() {
        database.close()
        listOf(arquivoDb, auxiliar("-wal"), auxiliar("-shm")).forEach { it.delete() }
        assertWithMessage("o banco oficial foi apagado").that(arquivoDb.exists()).isFalse()

        val medicao = medir { runBlocking { database.empregoDao().contarTodos() } }

        val estado = "medição=$medicao db=${arquivoDb.exists()} wal=${auxiliar("-wal").exists()}"
        assertWithMessage(estado).that(medicao.desfecho).isEqualTo(Desfecho.NAO_TERMINOU)
        assertWithMessage(estado).that(arquivoDb.exists()).isFalse()
        assertWithMessage(estado).that(auxiliar("-wal").exists()).isFalse()
    }

    @Test
    fun `sem arquivo no caminho oficial a consulta pelo openHelper cria um banco novo`() {
        database.close()
        listOf(arquivoDb, auxiliar("-wal"), auxiliar("-shm")).forEach { it.delete() }

        val medicao = medir {
            database.openHelper.writableDatabase.query("SELECT COUNT(*) FROM empregos").use { it.moveToFirst(); it.getInt(0) }
        }

        val estado = "medição=$medicao db=${arquivoDb.exists()} (${arquivoDb.length()} bytes)"
        assertWithMessage(estado).that(medicao.desfecho).isEqualTo(Desfecho.REABRIU)
        assertWithMessage(estado).that(medicao.valor).isEqualTo(0)
        assertWithMessage(estado).that(arquivoDb.exists()).isTrue()
    }

    private companion object {
        const val LIMITE_MS = 5_000L
    }
}
