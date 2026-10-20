package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class Migration75To76Test {
    private val banco = "migracao-documentos-ferias-test"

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

    private fun inserirAusencia(db: SupportSQLiteDatabase, id: Long, tipo: String, periodoId: Long?) {
        db.execSQL(
            "INSERT INTO ausencias (id, empregoId, tipo, dataInicio, dataFim, dataInicioPeriodoAquisitivo, " +
                "dataFimPeriodoAquisitivo, periodoAquisitivoId, exibirContadorFerias, ativo, criadoEm, atualizadoEm) " +
                "VALUES ($id, 1, '$tipo', '2025-07-01', '2025-07-14', '2024-03-15', '2025-03-14', " +
                "${periodoId ?: "NULL"}, 0, 1, '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
        )
    }

    private fun contar(db: SupportSQLiteDatabase, sql: String): Int =
        db.query(sql).use { c -> c.moveToFirst(); c.getInt(0) }

    // Todas as ausências, linha completa (todas as colunas), ordenadas por id, como lista de textos.
    private fun linhasAusencias(db: SupportSQLiteDatabase): List<List<String?>> =
        db.query("SELECT * FROM ausencias ORDER BY id").use { c ->
            buildList {
                while (c.moveToNext()) add((0 until c.columnCount).map { i -> if (c.isNull(i)) null else c.getString(i) })
            }
        }

    private fun colunas(db: SupportSQLiteDatabase, tabela: String): Set<String> =
        db.query("PRAGMA table_info(`$tabela`)").use { c ->
            val i = c.getColumnIndexOrThrow("name")
            buildSet { while (c.moveToNext()) add(c.getString(i)) }
        }

    private fun inserirDocumento(db: SupportSQLiteDatabase, ausenciaId: Long, arquivo: String) {
        db.execSQL(
            "INSERT INTO documentos_ferias (ausenciaId, tipo, nome, arquivoPath, mimeType, tamanhoBytes, hash, criadoEm) " +
                "VALUES ($ausenciaId, 'AVISO_FERIAS', NULL, '$arquivo', 'application/pdf', 10, NULL, '2026-10-18T09:00:00')"
        )
    }

    @Test
    fun `migra criando a tabela vazia e preservando ausencias e vinculo`() {
        var antes: List<List<String?>> = emptyList()
        helper.createDatabase(banco, 75).use { db ->
            assertThat(
                contar(db, "SELECT COUNT(*) FROM sqlite_master WHERE name = 'documentos_ferias'")
            ).isEqualTo(0)
            inserirEmprego(db, 1)
            db.execSQL(
                "INSERT INTO periodos_aquisitivos (id, empregoId, dataInicio, dataFim, dataFimConcessivo, criadoEm, atualizadoEm) " +
                    "VALUES (1, 1, '2024-03-15', '2025-03-14', '2026-03-14', '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
            )
            inserirAusencia(db, 10, "FERIAS", 1)
            inserirAusencia(db, 11, "ATESTADO", null)
            antes = linhasAusencias(db)
        }

        val db = helper.runMigrationsAndValidate(banco, 76, true, MIGRATION_75_76)

        assertThat(antes).hasSize(2)
        assertThat(linhasAusencias(db)).isEqualTo(antes)

        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias")).isEqualTo(2)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias WHERE id = 10 AND tipo = 'FERIAS' AND periodoAquisitivoId = 1")).isEqualTo(1)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias WHERE id = 11 AND tipo = 'ATESTADO' AND periodoAquisitivoId IS NULL")).isEqualTo(1)
        assertThat(contar(db, "SELECT COUNT(*) FROM documentos_ferias")).isEqualTo(0)
        assertThat(colunas(db, "documentos_ferias")).containsExactly(
            "id", "ausenciaId", "tipo", "nome", "arquivoPath", "mimeType", "tamanhoBytes", "hash", "criadoEm"
        )
        assertThat(
            contar(db, "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name = 'index_documentos_ferias_ausenciaId'")
        ).isEqualTo(1)
    }

    @Test
    fun `apagar a ausencia remove so os documentos dela`() {
        helper.createDatabase(banco, 75).use { db ->
            inserirEmprego(db, 1)
            inserirAusencia(db, 10, "FERIAS", null)
            inserirAusencia(db, 11, "FERIAS", null)
        }
        val db = helper.runMigrationsAndValidate(banco, 76, true, MIGRATION_75_76)
        db.execSQL("PRAGMA foreign_keys=ON")
        inserirDocumento(db, 10, "a.pdf")
        inserirDocumento(db, 10, "b.pdf")
        inserirDocumento(db, 11, "c.pdf")

        db.execSQL("DELETE FROM ausencias WHERE id = 10")

        assertThat(contar(db, "SELECT COUNT(*) FROM documentos_ferias")).isEqualTo(1)
        assertThat(contar(db, "SELECT COUNT(*) FROM documentos_ferias WHERE ausenciaId = 11")).isEqualTo(1)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias")).isEqualTo(1)
    }
}
