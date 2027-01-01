package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.room.withTransaction
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import br.com.tlmacedo.meuponto.di.DatabaseModule
import br.com.tlmacedo.meuponto.domain.usecase.backup.ImpressaoDigitalDadosBackup
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** O portão e a barreira do banco, com o Room de verdade montado por `DatabaseModule` (C-122, spec §8 e §8.1). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class PortaoDoBancoTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), MeuPontoDatabase::class.java, emptyList(), FrameworkSQLiteOpenHelperFactory()
    )

    private lateinit var context: Context
    private lateinit var databases: File
    private var banco: MeuPontoDatabase? = null

    private val parada = ResultadoDaPartida.Parada(MotivoParada.FORA_DA_SEQUENCIA, EstadoRestauracao.APLICANDO, null, "teste")

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        databases = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME).parentFile!!
        PortaoDaPartida.redefinir()
    }

    @After
    fun encerrar() {
        banco?.close()
        PortaoDaPartida.redefinir()
    }

    private fun doApp() = DatabaseModule.provideDatabase(context).also { banco = it }

    /** O erro de [acao], que precisa chegar em até 5 s: esperar para sempre também é defeito. */
    private fun erroDe(acao: suspend () -> Unit): Throwable? = runBlocking {
        runCatching { withContext(Dispatchers.IO) { withTimeout(5_000) { acao() } } }.exceptionOrNull()
    }

    @Test
    fun `antes de decidir esta fechado, e cada resultado da partida leva ao estado certo`() {
        assertThat(PortaoDaPartida.estado).isEqualTo(EstadoDoPortao.Fechado(MotivoDoPortao.NaoDecidido))

        for (abre in listOf(ResultadoDaPartida.NadaAFazer, ResultadoDaPartida.Aplicada, ResultadoDaPartida.NaoConcluida)) {
            PortaoDaPartida.redefinir()
            PortaoDaPartida.decidir(abre)
            assertWithMessage("$abre").that(PortaoDaPartida.aberto).isTrue()
        }
        PortaoDaPartida.decidir(parada)
        assertThat(PortaoDaPartida.estado).isEqualTo(EstadoDoPortao.Fechado(MotivoDoPortao.RestauracaoParada(parada)))
        PortaoDaPartida.aguardarDesbloqueio()
        assertThat(PortaoDaPartida.estado).isEqualTo(EstadoDoPortao.Fechado(MotivoDoPortao.AguardandoDesbloqueio))
    }

    @Test
    fun `fechado, montar o Room nao lanca, e todo uso do banco falha na hora sem criar arquivo`() {
        PortaoDaPartida.decidir(parada)
        val antes = retratoDe(databases)
        val db = doApp()

        val usos = mapOf<String, suspend () -> Unit>(
            "DAO" to { db.empregoDao().buscarPorId(1) },
            "transação" to { db.withTransaction { } },
            "Flow" to { db.empregoDao().listarTodos().first() },
            "impressão digital" to { ImpressaoDigitalDadosBackup(db, context).calcular() }
        )
        for ((nome, uso) in usos) assertWithMessage(nome).that(erroDe(uso)).isInstanceOf(BancoBloqueadoException::class.java)

        // O checkpoint engole o erro e responde `false`, como em qualquer falha de hoje.
        assertThat(runBlocking { withTimeout(5_000) { DatabaseCheckpointManager(db).checkpoint() } }).isFalse()
        assertThat(retratoDe(databases)).isEqualTo(antes)
    }

    @Test
    fun `aberto, o Room e o de hoje, em WAL, na versao atual e com a regra de versao maior`() {
        PortaoDaPartida.decidir(ResultadoDaPartida.NadaAFazer)
        val arquivo = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
        BancosReais.criar(context, arquivo, "Atual")
        fun texto(db: MeuPontoDatabase, sql: String) =
            db.openHelper.writableDatabase.query(sql).use { it.moveToFirst(); it.getString(0) }

        doApp().let { db ->
            assertThat(texto(db, "PRAGMA journal_mode")).isEqualTo("wal")
            assertThat(texto(db, "SELECT nome FROM empregos")).isEqualTo("Atual")
            assertThat(db.openHelper.writableDatabase.version).isEqualTo(VERSAO_DO_BANCO)
            db.close()
        }
        BancosReais.versaoMaior(arquivo)
        doApp().let { db -> assertThat(texto(db, "SELECT COUNT(*) FROM empregos")).isEqualTo("0") }
    }

    @Test
    fun `aberto, um banco da versao anterior migra`() {
        PortaoDaPartida.decidir(ResultadoDaPartida.NadaAFazer)
        helper.createDatabase(MeuPontoDatabase.DATABASE_NAME, VERSAO_DO_BANCO - 1).use { BancosReais.preencher(it, "Atual", linhas = 0) }
        val db = doApp().openHelper.writableDatabase
        assertThat(db.version).isEqualTo(VERSAO_DO_BANCO)
        assertThat(db.query("SELECT nome FROM empregos").use { it.moveToFirst(); it.getString(0) }).isEqualTo("Atual")
    }
}
