package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_79_80
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Divisor da hora mensal e adicionais da simulação (v80) no backup: um backup feito na v79 (sem as colunas)
 * restaura com os padrões 200/50/20, e valores personalizados (220/60/25) sobrevivem a exportar e restaurar.
 */
@RunWith(RobolectricTestRunner::class)
// Application vazia: a MeuPontoApplication real abre o Room do app no mesmo meuponto.db em segundo plano
// e, com a máquina carregada, cria ou altera o arquivo no meio do teste (C-116).
@Config(sdk = [35], application = android.app.Application::class)
class BackupSimulacaoVersaoTest {

    private lateinit var context: Context

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MeuPontoDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    private fun repo() = BackupRepositoryImpl(
        context = context,
        database = mockk(relaxed = true),
        checkpointManager = mockk(relaxed = true),
        preferencesDataStore = mockk(relaxed = true),
        preferencesRepository = mockk(relaxed = true)
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun limpar() {
        context.deleteDatabase(MeuPontoDatabase.DATABASE_NAME)
        context.deleteDatabase("backup-v79-origem")
    }

    /** Cria um banco real na versão 79, com uma versão de jornada antiga (sem as colunas de simulação), e devolve o `.db`. */
    private fun bytesDeBancoV79(): ByteArray {
        helper.createDatabase("backup-v79-origem", 79).use { db ->
            db.execSQL(
                "INSERT INTO empregos (id, nome, ativo, arquivado, ordem, criadoEm, atualizadoEm) " +
                    "VALUES (1, 'Empresa antiga', 1, 0, 0, '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
            )
            db.execSQL(
                "INSERT INTO versoes_jornada (id, empregoId, dataInicio, numeroVersao, vigente, " +
                    "jornadaMaximaDiariaMinutos, excedenteJornadaNaoContabilizaBanco, criadoEm, atualizadoEm) " +
                    "VALUES (1, 1, '2026-01-01', 1, 1, 540, 1, '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
            )
        }
        return context.getDatabasePath("backup-v79-origem").readBytes()
    }

    private fun lerSimulacao(room: MeuPontoDatabase): List<List<Int>> =
        room.openHelper.writableDatabase.query(
            "SELECT divisorHoraMensal, adicionalHoraExtraPercentual, adicionalNoturnoPercentual FROM versoes_jornada ORDER BY id"
        ).use { c -> buildList { while (c.moveToNext()) add(listOf(c.getInt(0), c.getInt(1), c.getInt(2))) } }

    private fun zipDeBackup(banco: ByteArray): ByteArray {
        val manifesto = "backup_type=meuponto_full_zip\nversion=1\n" +
            "database=${MeuPontoDatabase.DATABASE_NAME}\n"
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use {
            it.putNextEntry(ZipEntry("manifest/backup_manifest.txt")); it.write(manifesto.toByteArray()); it.closeEntry()
            it.putNextEntry(ZipEntry("database/${MeuPontoDatabase.DATABASE_NAME}")); it.write(banco); it.closeEntry()
        }
        return out.toByteArray()
    }

    @Test
    fun `backup v79 restaurado abre em 80 com divisor 200 e adicionais 50 e 20`() = runTest {
        val zip = zipDeBackup(bytesDeBancoV79())
        File(context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME).path).apply { parentFile?.mkdirs() }

        repo().importarBanco(ByteArrayInputStream(zip)).getOrThrow()

        val room = Room.databaseBuilder(context, MeuPontoDatabase::class.java, MeuPontoDatabase.DATABASE_NAME)
            .addMigrations(MIGRATION_79_80)
            .allowMainThreadQueries()
            .build()
        try {
            assertThat(room.openHelper.writableDatabase.version).isEqualTo(80)
            assertThat(lerSimulacao(room)).containsExactly(listOf(200, 50, 20))
        } finally {
            room.close()
        }
    }

    @Test
    fun `valores personalizados 220 60 e 25 sobrevivem a exportar e restaurar`() = runTest {
        val origem = Room.databaseBuilder(context, MeuPontoDatabase::class.java, MeuPontoDatabase.DATABASE_NAME)
            .allowMainThreadQueries().build()
        try {
            val db = origem.openHelper.writableDatabase
            db.execSQL(
                "INSERT INTO empregos (id, nome, ativo, arquivado, ordem, criadoEm, atualizadoEm) " +
                    "VALUES (1, 'Empresa', 1, 0, 0, '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
            )
            db.execSQL(
                "INSERT INTO versoes_jornada (id, empregoId, dataInicio, numeroVersao, vigente, " +
                    "jornadaMaximaDiariaMinutos, excedenteJornadaNaoContabilizaBanco, divisorHoraMensal, " +
                    "adicionalHoraExtraPercentual, adicionalNoturnoPercentual, criadoEm, atualizadoEm) " +
                    "VALUES (1, 1, '2026-01-01', 1, 1, 540, 1, 220, 60, 25, '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
            )
            db.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        } finally {
            origem.close()
        }

        val zip = ByteArrayOutputStream()
        repo().exportarBanco(zip).getOrThrow()
        context.deleteDatabase(MeuPontoDatabase.DATABASE_NAME)
        repo().importarBanco(ByteArrayInputStream(zip.toByteArray())).getOrThrow()

        val restaurado = Room.databaseBuilder(context, MeuPontoDatabase::class.java, MeuPontoDatabase.DATABASE_NAME)
            .allowMainThreadQueries().build()
        try {
            assertThat(lerSimulacao(restaurado)).containsExactly(listOf(220, 60, 25))
        } finally {
            restaurado.close()
        }
    }
}
