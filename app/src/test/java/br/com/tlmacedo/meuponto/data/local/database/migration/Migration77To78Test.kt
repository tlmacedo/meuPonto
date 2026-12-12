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
 * Chamado CHM-20261130-3F748AF8: a versão da jornada ganha modo do limite de excedente e a
 * janela/hora noturna. Os padrões reproduzem o comportamento anterior (nada muda no cálculo).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class Migration77To78Test {
    private val banco = "migracao-excedente-noturno-test"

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
    fun `versao antiga mantem os valores e ganha os padroes do excedente e da hora noturna`() {
        var antes: List<List<String?>> = emptyList()
        val preservadas = "id, empregoId, dataInicio, numeroVersao, vigente, jornadaMaximaDiariaMinutos, " +
            "excedenteJornadaNaoContabilizaBanco, toleranciaAplicadaPrimeiroIntervalo, criadoEm, atualizadoEm"
        helper.createDatabase(banco, 77).use { db ->
            inserirEmprego(db, 1)
            inserirVersao(db, 1, 1)
            inserirVersao(db, 2, 1)
            antes = linhas(db, preservadas)
        }

        val db = helper.runMigrationsAndValidate(banco, 78, true, MIGRATION_77_78)

        assertThat(antes).hasSize(2)
        assertThat(linhas(db, preservadas)).isEqualTo(antes)
        assertThat(linhas(db, "modoLimiteExcedente, noturnoInicioMin, noturnoFimMin, horaNoturnaSegundos"))
            .containsExactly(
                listOf("GLOBAL", "1320", "300", "3150"),
                listOf("GLOBAL", "1320", "300", "3150")
            )
    }
}
