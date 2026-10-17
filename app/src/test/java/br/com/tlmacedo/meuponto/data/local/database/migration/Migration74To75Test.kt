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
class Migration74To75Test {
    private val banco = "migracao-ferias-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MeuPontoDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    // Colunas NOT NULL reais de `empregos` no 74.json: id, nome, ativo, arquivado, ordem, criadoEm, atualizadoEm.
    private fun inserirEmprego(db: SupportSQLiteDatabase, id: Long) {
        db.execSQL(
            "INSERT INTO empregos (id, nome, ativo, arquivado, ordem, criadoEm, atualizadoEm) " +
                "VALUES ($id, 'E$id', 1, 0, 0, '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
        )
    }

    // Colunas NOT NULL reais de `ausencias` no 74.json: inclui exibirContadorFerias (sem default).
    private fun inserirFerias(
        db: SupportSQLiteDatabase, empregoId: Long, inicio: String, fim: String,
        paInicio: String?, paFim: String?, ativo: Int = 1
    ) {
        db.execSQL(
            "INSERT INTO ausencias (empregoId, tipo, dataInicio, dataFim, dataInicioPeriodoAquisitivo, " +
                "dataFimPeriodoAquisitivo, exibirContadorFerias, ativo, criadoEm, atualizadoEm) " +
                "VALUES ($empregoId, 'FERIAS', '$inicio', '$fim', ${paInicio?.let { "'$it'" }}, " +
                "${paFim?.let { "'$it'" }}, 0, $ativo, '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
        )
    }

    private fun contar(db: SupportSQLiteDatabase, sql: String): Int =
        db.query(sql).use { c -> c.moveToFirst(); c.getInt(0) }

    @Test
    fun `migra ligando as ferias existentes ao ciclo e sem apagar nada`() {
        helper.createDatabase(banco, 74).use { db ->
            inserirEmprego(db, 1)
            inserirEmprego(db, 2)
            inserirFerias(db, 1, "2025-07-01", "2025-07-14", "2024-03-15", "2025-03-14")
            inserirFerias(db, 1, "2025-12-01", "2025-12-10", "2024-03-15", "2025-03-14")      // mesmo ciclo
            inserirFerias(db, 1, "2026-01-05", "2026-01-12", null, null)                        // sem datas de PA
            inserirFerias(db, 1, "2026-02-01", "2026-02-05", "2025-03-15", "2024-03-14")       // PA invertido
            inserirFerias(db, 1, "2026-03-01", "2026-03-05", "2025-03-15", "2026-03-14", ativo = 0) // inativa
            inserirFerias(db, 2, "2025-08-01", "2025-08-10", "2024-03-15", "2025-03-14")      // outro emprego, mesmas datas
        }

        val db = helper.runMigrationsAndValidate(banco, 75, true, MIGRATION_74_75)

        assertThat(contar(db, "SELECT COUNT(*) FROM periodos_aquisitivos")).isEqualTo(2)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias")).isEqualTo(6)
        assertThat(contar(db, "SELECT COUNT(*) FROM empregos")).isEqualTo(2)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias WHERE periodoAquisitivoId IS NOT NULL")).isEqualTo(3)
        db.query("SELECT dataFimConcessivo FROM periodos_aquisitivos WHERE empregoId = 1").use { c ->
            c.moveToFirst(); assertThat(c.getString(0)).isEqualTo("2026-03-14")
        }
        // as duas férias do emprego 1 no mesmo ciclo apontam para o mesmo período
        assertThat(
            contar(db, "SELECT COUNT(DISTINCT periodoAquisitivoId) FROM ausencias WHERE empregoId = 1 AND periodoAquisitivoId IS NOT NULL")
        ).isEqualTo(1)
        // inativa, sem datas e invertida ficam sem vínculo
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias WHERE periodoAquisitivoId IS NULL")).isEqualTo(3)
        // dados originais das ausências permanecem intactos
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias WHERE dataInicio = '2026-03-01' AND ativo = 0")).isEqualTo(1)
        assertThat(contar(db, "SELECT COUNT(*) FROM configuracao_ferias")).isEqualTo(0)
    }

    @Test
    fun `banco sem ferias migra com tabelas vazias`() {
        helper.createDatabase(banco, 74).close()
        val db = helper.runMigrationsAndValidate(banco, 75, true, MIGRATION_74_75)
        assertThat(contar(db, "SELECT COUNT(*) FROM periodos_aquisitivos")).isEqualTo(0)
        assertThat(contar(db, "SELECT COUNT(*) FROM configuracao_ferias")).isEqualTo(0)
    }

    @Test
    fun `mesmo inicio de PA com fins diferentes gera um periodo com o maior fim`() {
        helper.createDatabase(banco, 74).use { db ->
            inserirEmprego(db, 1)
            inserirFerias(db, 1, "2025-07-01", "2025-07-14", "2024-03-15", "2025-03-14")
            inserirFerias(db, 1, "2025-12-01", "2025-12-10", "2024-03-15", "2025-03-15")
        }
        val db = helper.runMigrationsAndValidate(banco, 75, true, MIGRATION_74_75)
        assertThat(contar(db, "SELECT COUNT(*) FROM periodos_aquisitivos")).isEqualTo(1)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias")).isEqualTo(2)
        assertThat(contar(db, "SELECT COUNT(DISTINCT periodoAquisitivoId) FROM ausencias WHERE periodoAquisitivoId IS NOT NULL")).isEqualTo(1)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias WHERE periodoAquisitivoId IS NULL")).isEqualTo(0)
        db.query("SELECT dataFim, dataFimConcessivo FROM periodos_aquisitivos").use { c ->
            c.moveToFirst()
            assertThat(c.getString(0)).isEqualTo("2025-03-15")
            assertThat(c.getString(1)).isEqualTo("2026-03-15")
        }
    }

    @Test
    fun `datas de PA vazias nao abortam e ficam sem vinculo`() {
        helper.createDatabase(banco, 74).use { db ->
            inserirEmprego(db, 1)
            inserirFerias(db, 1, "2025-07-01", "2025-07-14", "", "")
            inserirFerias(db, 1, "2025-12-01", "2025-12-10", "", "2025-03-14")
        }
        val db = helper.runMigrationsAndValidate(banco, 75, true, MIGRATION_74_75)
        assertThat(contar(db, "SELECT COUNT(*) FROM periodos_aquisitivos")).isEqualTo(0)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias")).isEqualTo(2)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias WHERE periodoAquisitivoId IS NULL")).isEqualTo(2)
    }

    @Test
    fun `data de PA fora do ISO nao aborta e fica sem vinculo`() {
        helper.createDatabase(banco, 74).use { db ->
            inserirEmprego(db, 1)
            inserirFerias(db, 1, "2025-07-01", "2025-07-14", "2024-03-14", "15/03/2025")
            inserirFerias(db, 1, "2025-12-01", "2025-12-10", "14/03/2024", "2025-03-14")
        }
        val db = helper.runMigrationsAndValidate(banco, 75, true, MIGRATION_74_75)
        assertThat(contar(db, "SELECT COUNT(*) FROM periodos_aquisitivos")).isEqualTo(0)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias")).isEqualTo(2)
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias WHERE periodoAquisitivoId IS NULL")).isEqualTo(2)
    }

    @Test
    fun `fim de PA em 29 de fevereiro gera concessivo em 28 de fevereiro`() {
        helper.createDatabase(banco, 74).use { db ->
            inserirEmprego(db, 1)
            inserirFerias(db, 1, "2024-06-01", "2024-06-14", "2023-03-01", "2024-02-29")
        }
        val db = helper.runMigrationsAndValidate(banco, 75, true, MIGRATION_74_75)
        db.query("SELECT dataFimConcessivo FROM periodos_aquisitivos").use { c ->
            c.moveToFirst(); assertThat(c.getString(0)).isEqualTo("2025-02-28")
        }
        assertThat(contar(db, "SELECT COUNT(*) FROM ausencias")).isEqualTo(1)
    }
}
