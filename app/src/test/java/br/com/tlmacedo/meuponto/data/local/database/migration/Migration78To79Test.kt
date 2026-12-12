package br.com.tlmacedo.meuponto.data.local.database.migration

import android.database.sqlite.SQLiteConstraintException
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Conciliação de excedentes: cria `extrato_oficial_evento` e `conciliacao_movimento` sem tocar nos dados. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class Migration78To79Test {
    private val banco = "migracao-conciliacao-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MeuPontoDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    private fun inserirEmprego(db: SupportSQLiteDatabase, id: Long) {
        db.execSQL(
            "INSERT INTO empregos (id, nome, ativo, arquivado, ordem, criadoEm, atualizadoEm) " +
                "VALUES ($id, 'E$id', 1, 0, 0, '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
        )
    }

    private fun inserirJustificativa(db: SupportSQLiteDatabase, id: Long, empregoId: Long) {
        db.execSQL(
            "INSERT INTO justificativas_dia (id, empregoId, data, motivo, criadoEm) " +
                "VALUES ($id, $empregoId, '2026-10-05', 'Consulta', '2026-10-18T09:00:00')"
        )
    }

    private fun inserirMovimento(db: SupportSQLiteDatabase, empregoId: Long, chave: String) {
        db.execSQL(
            "INSERT INTO conciliacao_movimento (empregoId, dataReferencia, categoria, tipo, minutos, " +
                "chaveIdempotencia, extratoEventoId, competencia, justificativa, ajusteSaldoId, criadoEm, revertidoEm) " +
                "VALUES ($empregoId, '2026-10-05', 'DIURNA', 'PAGO', 30, '$chave', NULL, NULL, 'x', NULL, " +
                "'2026-10-18T09:00:00', NULL)"
        )
    }

    private fun contar(db: SupportSQLiteDatabase, sql: String): Int =
        db.query(sql).use { c -> c.moveToFirst(); c.getInt(0) }

    private fun linhas(db: SupportSQLiteDatabase, tabela: String): List<List<String?>> =
        db.query("SELECT * FROM $tabela ORDER BY id").use { c ->
            buildList {
                while (c.moveToNext()) add((0 until c.columnCount).map { i -> if (c.isNull(i)) null else c.getString(i) })
            }
        }

    private fun colunas(db: SupportSQLiteDatabase, tabela: String): Set<String> =
        db.query("PRAGMA table_info(`$tabela`)").use { c ->
            val i = c.getColumnIndexOrThrow("name")
            buildSet { while (c.moveToNext()) add(c.getString(i)) }
        }

    @Test
    fun `migra criando as duas tabelas vazias com indice unico e preservando dados`() {
        var antes: List<List<String?>> = emptyList()
        helper.createDatabase(banco, 78).use { db ->
            assertThat(contar(db, "SELECT COUNT(*) FROM sqlite_master WHERE name IN ('extrato_oficial_evento','conciliacao_movimento')")).isEqualTo(0)
            inserirEmprego(db, 1)
            inserirJustificativa(db, 1, 1)
            antes = linhas(db, "justificativas_dia")
        }

        val db = helper.runMigrationsAndValidate(banco, 79, true, MIGRATION_78_79)

        assertThat(antes).hasSize(1)
        assertThat(linhas(db, "justificativas_dia")).isEqualTo(antes)
        assertThat(contar(db, "SELECT COUNT(*) FROM extrato_oficial_evento")).isEqualTo(0)
        assertThat(contar(db, "SELECT COUNT(*) FROM conciliacao_movimento")).isEqualTo(0)
        assertThat(colunas(db, "extrato_oficial_evento")).containsExactly(
            "id", "empregoId", "data", "codigoEvento", "descricao", "minutosCredito", "minutosDebito",
            "saldoOficialMin", "statusOficial", "criadoEm"
        )
        assertThat(colunas(db, "conciliacao_movimento")).containsExactly(
            "id", "empregoId", "dataReferencia", "categoria", "tipo", "minutos", "chaveIdempotencia",
            "extratoEventoId", "competencia", "justificativa", "ajusteSaldoId", "criadoEm", "revertidoEm"
        )
        assertThat(
            contar(
                db,
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND " +
                    "name = 'index_conciliacao_movimento_chaveIdempotencia' AND sql LIKE 'CREATE UNIQUE INDEX%'"
            )
        ).isEqualTo(1)
    }

    @Test
    fun `chave de idempotencia repetida viola o indice unico`() {
        helper.createDatabase(banco, 78).use { db -> inserirEmprego(db, 1) }
        val db = helper.runMigrationsAndValidate(banco, 79, true, MIGRATION_78_79)
        inserirMovimento(db, 1, "k1")
        assertThrows(SQLiteConstraintException::class.java) { inserirMovimento(db, 1, "k1") }
        inserirMovimento(db, 1, "k2")
        assertThat(contar(db, "SELECT COUNT(*) FROM conciliacao_movimento")).isEqualTo(2)
    }

    @Test
    fun `apagar o emprego remove em cascata extrato e movimentos dele`() {
        helper.createDatabase(banco, 78).use { db ->
            inserirEmprego(db, 1)
            inserirEmprego(db, 2)
        }
        val db = helper.runMigrationsAndValidate(banco, 79, true, MIGRATION_78_79)
        db.execSQL("PRAGMA foreign_keys=ON")
        for (e in 1..2) {
            inserirMovimento(db, e.toLong(), "k$e")
            db.execSQL(
                "INSERT INTO extrato_oficial_evento (empregoId, data, codigoEvento, descricao, minutosCredito, " +
                    "minutosDebito, saldoOficialMin, statusOficial, criadoEm) VALUES ($e, '2026-10-05', '001', 'HE', " +
                    "30, 0, NULL, 'OK', '2026-10-18T09:00:00')"
            )
        }

        db.execSQL("DELETE FROM empregos WHERE id = 1")

        assertThat(contar(db, "SELECT COUNT(*) FROM conciliacao_movimento")).isEqualTo(1)
        assertThat(contar(db, "SELECT COUNT(*) FROM extrato_oficial_evento WHERE empregoId = 2")).isEqualTo(1)
        assertThat(contar(db, "SELECT COUNT(*) FROM extrato_oficial_evento")).isEqualTo(1)
    }
}
