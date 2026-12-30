package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.coroutines.flow.first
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
 * Caracterização da C-122, complemento do `RoomDepoisDeFecharTest` (auditoria dos acessos ao banco
 * que não passam por DAO, PR 2): o que faz `database.withTransaction { }` quando chega depois de
 * `database.close()`. Em produção ele é usado por `LogImportacaoRepositoryImpl` e
 * `ConciliacaoRepositoryImpl`. O PR 1 mediu a consulta suspensa de DAO e o `openHelper` direto, não
 * a transação.
 *
 * Medido em 2026-12-30 (Room 2.7.0 no Robolectric), e é o contrário do que vale para a consulta
 * suspensa de DAO: a transação REABRE o banco fechado, a consulta de DAO dentro dela termina e, sem
 * arquivo no caminho oficial, nasce um banco novo vazio com `-wal` ao lado. Ou seja, durante a troca
 * da restauração estes dois repositórios têm o mesmo risco do acesso direto ao `openHelper` (spec
 * §2.4.1), e o `TrincoTrocaBanco` não os cobre: a abertura acontece dentro do Room.
 *
 * Os testes afirmam o defeito e ficam verdes; não valem como prova do aparelho. O tratamento é
 * decisão do PR 3 (ver o relatório do PR 2).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class TransacaoDepoisDeFecharTest {

    enum class Desfecho { TERMINOU, LANCOU, NAO_TERMINOU }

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
        // Se a transação reabriu o banco, a conexão nova pode ter ficado fora do close() do Room.
        runCatching { database.openHelper.close() }
        context.deleteDatabase(MeuPontoDatabase.DATABASE_NAME)
    }

    /**
     * Roda [bloco] em outra thread, com join de 5 s. Se não terminar, interrompe e espera a thread
     * terminar antes de devolver (nenhuma thread fica viva usando o Room depois do teste).
     */
    private fun medir(bloco: () -> Any?): Medicao {
        val valor = AtomicReference<Any?>()
        val erro = AtomicReference<Throwable?>()
        val thread = Thread({
            try {
                valor.set(bloco())
            } catch (e: Throwable) {
                erro.set(e)
            }
        }, "c122-transacao-depois-de-fechar").apply { isDaemon = true }
        thread.start()
        thread.join(LIMITE_MS)
        return when {
            thread.isAlive -> {
                val ondeParou = thread.stackTrace.take(6).joinToString(" <- ")
                thread.interrupt()
                thread.join(LIMITE_MS)
                assertWithMessage("a thread da transação terminou depois de interrompida (parada em: %s)", ondeParou)
                    .that(thread.isAlive).isFalse()
                Medicao(Desfecho.NAO_TERMINOU, erro = IllegalStateException("parada em: $ondeParou"))
            }
            erro.get() != null -> Medicao(Desfecho.LANCOU, erro = erro.get())
            else -> Medicao(Desfecho.TERMINOU, valor = valor.get())
        }
    }

    private fun auxiliar(sufixo: String) = File(arquivoDb.path + sufixo)

    private fun transacao(): Any? = runBlocking {
        database.withTransaction { database.empregoDao().contarTodos() }
    }

    @Test
    fun `hoje transacao depois de fechar reabre o banco e termina`() {
        database.close()

        val medicao = medir { transacao() }

        assertWithMessage("desfecho de withTransaction depois de close(): %s", medicao)
            .that(medicao.desfecho).isEqualTo(Desfecho.TERMINOU)
        assertWithMessage("empregos lidos dentro da transação").that(medicao.valor).isEqualTo(1)
    }

    @Test
    fun `hoje sem arquivo no caminho oficial a transacao cria um banco novo vazio com wal`() {
        database.close()
        listOf(arquivoDb, auxiliar("-wal"), auxiliar("-shm")).forEach { it.delete() }
        assertWithMessage("o banco oficial foi apagado").that(arquivoDb.exists()).isFalse()

        val medicao = medir { transacao() }

        val estado = "medição=$medicao db=${arquivoDb.exists()} wal=${auxiliar("-wal").exists()}"
        assertWithMessage(estado).that(medicao.desfecho).isEqualTo(Desfecho.TERMINOU)
        // Banco recém-criado: nenhum emprego.
        assertWithMessage(estado).that(medicao.valor).isEqualTo(0)
        assertWithMessage(estado).that(arquivoDb.exists()).isTrue()
        assertWithMessage(estado).that(auxiliar("-wal").exists()).isTrue()
    }

    /**
     * Gravação por DAO fora de transação (o PR 1 mediu só leitura). Medido em 2026-12-30: lança
     * (o Room cancela a corrotina) e não recria o banco. Só `withTransaction` reabre.
     */
    @Test
    fun `gravacao suspensa do DAO depois de fechar e sem arquivo lanca e nao recria o banco`() {
        database.close()
        listOf(arquivoDb, auxiliar("-wal"), auxiliar("-shm")).forEach { it.delete() }

        val medicao = medir { runBlocking { database.empregoDao().inserir(EmpregoEntity(nome = "Na janela")) } }

        val estado = "medição=$medicao db=${arquivoDb.exists()} wal=${auxiliar("-wal").exists()}"
        assertWithMessage(estado).that(medicao.desfecho).isEqualTo(Desfecho.LANCOU)
        assertWithMessage(estado).that(arquivoDb.exists()).isFalse()
        assertWithMessage(estado).that(auxiliar("-wal").exists()).isFalse()
    }

    /**
     * DAO que devolve `Flow` (telas, widget). Medido em 2026-12-30: a coleta lança (o Room cancela a
     * corrotina) e não recria o banco.
     */
    @Test
    fun `flow do DAO coletado depois de fechar e sem arquivo lanca e nao recria o banco`() {
        database.close()
        listOf(arquivoDb, auxiliar("-wal"), auxiliar("-shm")).forEach { it.delete() }

        val medicao = medir { runBlocking { database.empregoDao().listarTodos().first().size } }

        val estado = "medição=$medicao db=${arquivoDb.exists()} wal=${auxiliar("-wal").exists()}"
        assertWithMessage(estado).that(medicao.desfecho).isEqualTo(Desfecho.LANCOU)
        assertWithMessage(estado).that(arquivoDb.exists()).isFalse()
        assertWithMessage(estado).that(auxiliar("-wal").exists()).isFalse()
    }

    private companion object {
        const val LIMITE_MS = 5_000L
    }
}
