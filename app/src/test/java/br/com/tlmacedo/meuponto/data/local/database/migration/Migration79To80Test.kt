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

/**
 * Chamado CHM-20261130-3F748AF8: a versão da jornada ganha o divisor da hora mensal e os
 * adicionais de hora extra e noturno (usados só na simulação de pagamento). Os padrões
 * (200, 50 %, 20 %) não alteram nenhum cálculo existente.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class Migration79To80Test {
    private val banco = "migracao-divisor-adicionais-test"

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

    private fun inserirVersao(db: SupportSQLiteDatabase, id: Long, empregoId: Long) {
        db.execSQL(
            "INSERT INTO versoes_jornada (id, empregoId, dataInicio, numeroVersao, vigente, " +
                "jornadaMaximaDiariaMinutos, excedenteJornadaNaoContabilizaBanco, criadoEm, atualizadoEm) " +
                "VALUES ($id, $empregoId, '2026-01-01', 1, 1, 540, 1, " +
                "'2026-01-01T00:00:00', '2026-01-01T00:00:00')"
        )
    }

    private fun linhas(db: SupportSQLiteDatabase, colunas: String): List<List<String?>> =
        db.query("SELECT $colunas FROM versoes_jornada ORDER BY id").use { c ->
            buildList {
                while (c.moveToNext()) add((0 until c.columnCount).map { i -> if (c.isNull(i)) null else c.getString(i) })
            }
        }

    @Test
    fun `versao antiga mantem os valores e ganha divisor 200 e adicionais 50 e 20`() {
        var antes: List<List<String?>> = emptyList()
        val preservadas = "id, empregoId, dataInicio, numeroVersao, vigente, jornadaMaximaDiariaMinutos, " +
            "excedenteJornadaNaoContabilizaBanco, modoLimiteExcedente, noturnoInicioMin, noturnoFimMin, " +
            "horaNoturnaSegundos, criadoEm, atualizadoEm"
        helper.createDatabase(banco, 79).use { db ->
            inserirEmprego(db, 1)
            inserirVersao(db, 1, 1)
            inserirVersao(db, 2, 1)
            antes = linhas(db, preservadas)
        }

        val db = helper.runMigrationsAndValidate(banco, 80, true, MIGRATION_79_80)

        assertThat(antes).hasSize(2)
        assertThat(linhas(db, preservadas)).isEqualTo(antes)
        assertThat(linhas(db, "divisorHoraMensal, adicionalHoraExtraPercentual, adicionalNoturnoPercentual"))
            .containsExactly(listOf("200", "50", "20"), listOf("200", "50", "20"))
    }

    @Test
    fun `as tres colunas novas sao NOT NULL com default`() {
        helper.createDatabase(banco, 79).close()
        val db = helper.runMigrationsAndValidate(banco, 80, true, MIGRATION_79_80)

        val colunas = db.query("PRAGMA table_info(versoes_jornada)").use { c ->
            buildMap {
                while (c.moveToNext()) {
                    put(c.getString(c.getColumnIndexOrThrow("name")), Pair(c.getInt(c.getColumnIndexOrThrow("notnull")), c.getString(c.getColumnIndexOrThrow("dflt_value"))))
                }
            }
        }
        assertThat(colunas["divisorHoraMensal"]).isEqualTo(Pair(1, "200"))
        assertThat(colunas["adicionalHoraExtraPercentual"]).isEqualTo(Pair(1, "50"))
        assertThat(colunas["adicionalNoturnoPercentual"]).isEqualTo(Pair(1, "20"))
    }
}
