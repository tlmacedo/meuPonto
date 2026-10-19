package br.com.tlmacedo.meuponto.domain.usecase.backup

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import org.robolectric.RuntimeEnvironment
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Testa a impressão digital do conteúdo que o backup guarda: qualquer inclusão,
 * edição ou exclusão em tabela relevante muda o hash; mudanças só em dados
 * descartáveis (chamados, logs, caches, estado de sincronização) não mudam.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImpressaoDigitalDadosBackupTest {

    private lateinit var helper: SupportSQLiteOpenHelper
    private lateinit var db: SupportSQLiteDatabase
    private lateinit var calculadora: ImpressaoDigitalDadosBackup

    @Before
    fun setup() {
        val context = RuntimeEnvironment.getApplication() as Context
        helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE relevante (id INTEGER PRIMARY KEY, nome TEXT, valor REAL, sync INTEGER)")
                        db.execSQL("CREATE TABLE descartavel (id INTEGER PRIMARY KEY, texto TEXT)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, o: Int, n: Int) = Unit
                })
                .build()
        )
        db = helper.writableDatabase
        calculadora = ImpressaoDigitalDadosBackup(
            abrirBanco = { db },
            colunasIgnoradas = mapOf("relevante" to setOf("sync")),
            tabelas = listOf("relevante"),
            diretorioDataStore = { null }
        )
    }

    @After
    fun tearDown() = helper.close()

    @Test
    fun `mesmo conteudo gera o mesmo hash`() = runTest {
        db.execSQL("INSERT INTO relevante VALUES (1, 'a', 1.5, 0)")
        assertEquals(calculadora.calcular(), calculadora.calcular())
    }

    @Test
    fun `inclusao edicao e exclusao mudam o hash`() = runTest {
        val vazio = calculadora.calcular()
        db.execSQL("INSERT INTO relevante VALUES (1, 'a', 1.5, 0)")
        val incluido = calculadora.calcular()
        db.execSQL("UPDATE relevante SET valor = 2.5 WHERE id = 1")
        val editado = calculadora.calcular()
        db.execSQL("DELETE FROM relevante WHERE id = 1")
        val excluido = calculadora.calcular()

        assertNotEquals(vazio, incluido)
        assertNotEquals(incluido, editado)
        assertNotEquals(editado, excluido)
        assertEquals("exclusao volta ao estado vazio", vazio, excluido)
    }

    @Test
    fun `tabela fora da lista e coluna ignorada nao mudam o hash`() = runTest {
        db.execSQL("INSERT INTO relevante VALUES (1, 'a', 1.5, 0)")
        val antes = calculadora.calcular()
        db.execSQL("INSERT INTO descartavel VALUES (1, 'x')")
        db.execSQL("UPDATE relevante SET sync = 1 WHERE id = 1")
        assertEquals(antes, calculadora.calcular())
    }

    @Test
    fun `limites de campo nao geram colisao`() = runTest {
        db.execSQL("INSERT INTO relevante VALUES (1, 'ab', 1.0, 0)")
        val a = calculadora.calcular()
        db.execSQL("UPDATE relevante SET nome = 'a' WHERE id = 1")
        db.execSQL("INSERT INTO relevante VALUES (2, 'b', 1.0, 0)")
        db.execSQL("DELETE FROM relevante WHERE id = 2")
        assertNotEquals(a, calculadora.calcular())
    }

    @Test
    fun `toda tabela do Room esta classificada como incluida ou excluida e as colunas ignoradas existem`() {
        val context = RuntimeEnvironment.getApplication() as Context
        val room = Room.inMemoryDatabaseBuilder(context, MeuPontoDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val sqlite = room.openHelper.writableDatabase
            val existentes = mutableSetOf<String>()
            sqlite.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' " +
                    "AND name NOT LIKE 'android_%' AND name NOT LIKE 'room_%'"
            ).use { while (it.moveToNext()) existentes += it.getString(0) }

            val classificadas = ImpressaoDigitalDadosBackup.TABELAS_INCLUIDAS.toSet() +
                ImpressaoDigitalDadosBackup.TABELAS_EXCLUIDAS.toSet()
            assertEquals("tabelas nao classificadas: ${existentes - classificadas}", existentes, classificadas)
            assertTrue(
                ImpressaoDigitalDadosBackup.TABELAS_INCLUIDAS.intersect(
                    ImpressaoDigitalDadosBackup.TABELAS_EXCLUIDAS.toSet()
                ).isEmpty()
            )
            ImpressaoDigitalDadosBackup.COLUNAS_IGNORADAS.forEach { (tabela, colunas) ->
                val reais = mutableSetOf<String>()
                sqlite.query("PRAGMA table_info($tabela)").use { while (it.moveToNext()) reais += it.getString(1) }
                assertTrue("colunas inexistentes em $tabela", reais.containsAll(colunas))
            }
        } finally {
            room.close()
        }
    }
}
