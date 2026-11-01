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

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class Migration76To77Test {
    private val banco = "migracao-justificativas-dia-test"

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

    private fun inserirPonto(db: SupportSQLiteDatabase, id: Long) {
        db.execSQL(
            "INSERT INTO pontos (id, empregoId, dataHora, data, hora, horaConsiderada, isEditadoManualmente, " +
                "foto_origem, nsr_auto_filled, hora_auto_filled, data_auto_filled, origem_registro, criadoEm, atualizadoEm, " +
                "is_deleted, updated_at) VALUES ($id, 1, '2026-10-01T08:00:00', '2026-10-01', '08:00:00', '08:00:00', 0, " +
                "0, 0, 0, 0, 'MANUAL', '2026-10-01T08:00:00', '2026-10-01T08:00:00', 0, 0)"
        )
    }

    private fun inserirAusencia(db: SupportSQLiteDatabase, id: Long) {
        db.execSQL(
            "INSERT INTO ausencias (id, empregoId, tipo, dataInicio, dataFim, dataInicioPeriodoAquisitivo, " +
                "dataFimPeriodoAquisitivo, periodoAquisitivoId, exibirContadorFerias, ativo, criadoEm, atualizadoEm) " +
                "VALUES ($id, 1, 'ATESTADO', '2025-07-01', '2025-07-14', NULL, NULL, NULL, 0, 1, " +
                "'2026-01-01T00:00:00', '2026-01-01T00:00:00')"
        )
    }

    private fun inserirJustificativa(db: SupportSQLiteDatabase, empregoId: Long, data: String) {
        db.execSQL(
            "INSERT INTO justificativas_dia (empregoId, data, motivo, criadoEm) " +
                "VALUES ($empregoId, '$data', 'Consulta', '2026-10-18T09:00:00')"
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
    fun `migra criando a tabela vazia, com indice unico, preservando pontos e ausencias`() {
        var pontosAntes: List<List<String?>> = emptyList()
        var ausenciasAntes: List<List<String?>> = emptyList()
        helper.createDatabase(banco, 76).use { db ->
            assertThat(contar(db, "SELECT COUNT(*) FROM sqlite_master WHERE name = 'justificativas_dia'")).isEqualTo(0)
            inserirEmprego(db, 1)
            inserirPonto(db, 1)
            inserirPonto(db, 2)
            inserirAusencia(db, 10)
            pontosAntes = linhas(db, "pontos")
            ausenciasAntes = linhas(db, "ausencias")
        }

        val db = helper.runMigrationsAndValidate(banco, 77, true, MIGRATION_76_77)

        assertThat(pontosAntes).hasSize(2)
        assertThat(ausenciasAntes).hasSize(1)
        assertThat(linhas(db, "pontos")).isEqualTo(pontosAntes)
        assertThat(linhas(db, "ausencias")).isEqualTo(ausenciasAntes)
        assertThat(contar(db, "SELECT COUNT(*) FROM justificativas_dia")).isEqualTo(0)
        assertThat(colunas(db, "justificativas_dia"))
            .containsExactly("id", "empregoId", "data", "motivo", "criadoEm")
        assertThat(
            contar(
                db,
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND " +
                    "name = 'index_justificativas_dia_empregoId_data' AND sql LIKE 'CREATE UNIQUE INDEX%'"
            )
        ).isEqualTo(1)
    }

    @Test
    fun `duas justificativas no mesmo emprego e data violam o indice unico`() {
        helper.createDatabase(banco, 76).use { db -> inserirEmprego(db, 1) }
        val db = helper.runMigrationsAndValidate(banco, 77, true, MIGRATION_76_77)
        inserirJustificativa(db, 1, "2026-10-05")
        assertThrows(SQLiteConstraintException::class.java) { inserirJustificativa(db, 1, "2026-10-05") }
        inserirJustificativa(db, 1, "2026-10-06")
        assertThat(contar(db, "SELECT COUNT(*) FROM justificativas_dia")).isEqualTo(2)
    }

    @Test
    fun `apagar o emprego remove so as justificativas dele`() {
        helper.createDatabase(banco, 76).use { db ->
            inserirEmprego(db, 1)
            inserirEmprego(db, 2)
        }
        val db = helper.runMigrationsAndValidate(banco, 77, true, MIGRATION_76_77)
        db.execSQL("PRAGMA foreign_keys=ON")
        inserirJustificativa(db, 1, "2026-10-05")
        inserirJustificativa(db, 2, "2026-10-05")

        db.execSQL("DELETE FROM empregos WHERE id = 1")

        assertThat(contar(db, "SELECT COUNT(*) FROM justificativas_dia")).isEqualTo(1)
        assertThat(contar(db, "SELECT COUNT(*) FROM justificativas_dia WHERE empregoId = 2")).isEqualTo(1)
    }
}
