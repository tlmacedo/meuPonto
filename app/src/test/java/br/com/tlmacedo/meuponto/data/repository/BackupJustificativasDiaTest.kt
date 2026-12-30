package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.JustificativaDiaEntity
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_76_77
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_77_78
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_78_79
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Prova a restauração de um backup completo feito na versão 76 do banco (sem a tabela
 * `justificativas_dia`) em um app na versão 77: o `.db` v76 é zipado no formato do backup,
 * importado por [BackupRepositoryImpl.importarBanco] e aberto pelo Room com a migração 76→77.
 */
@RunWith(RobolectricTestRunner::class)
// Application vazia: a MeuPontoApplication real abre o Room do app no mesmo meuponto.db em segundo plano
// e, com a máquina carregada, cria ou altera o arquivo no meio do teste (C-116).
@Config(sdk = [35], application = android.app.Application::class)
class BackupJustificativasDiaTest {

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
        context.deleteDatabase("backup-v76-origem")
    }

    /** Cria um banco real na versão 76, com dados antigos, e devolve os bytes do arquivo `.db`. */
    private fun bytesDeBancoV76(): ByteArray {
        helper.createDatabase("backup-v76-origem", 76).use { db ->
            db.execSQL(
                "INSERT INTO empregos (id, nome, ativo, arquivado, ordem, criadoEm, atualizadoEm) " +
                    "VALUES (1, 'Empresa antiga', 1, 0, 0, '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
            )
            db.execSQL(
                "INSERT INTO pontos (id, empregoId, dataHora, data, hora, horaConsiderada, isEditadoManualmente, " +
                    "foto_origem, nsr_auto_filled, hora_auto_filled, data_auto_filled, origem_registro, criadoEm, atualizadoEm, " +
                    "is_deleted, updated_at) VALUES (1, 1, '2026-10-01T08:00:00', '2026-10-01', '08:00:00', '08:00:00', 0, " +
                    "0, 0, 0, 0, 'MANUAL', '2026-10-01T08:00:00', '2026-10-01T08:00:00', 0, 0)"
            )
        }
        return context.getDatabasePath("backup-v76-origem").readBytes()
    }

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
    fun `backup v76 restaurado abre em 80 com justificativas_dia vazia e dados antigos intactos`() = runTest {
        val zip = zipDeBackup(bytesDeBancoV76())
        // Aparelho com banco atual (v80) qualquer, que o backup vai substituir
        File(context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME).path).apply { parentFile?.mkdirs() }

        repo().importarBanco(ByteArrayInputStream(zip)).getOrThrow()

        val room = Room.databaseBuilder(context, MeuPontoDatabase::class.java, MeuPontoDatabase.DATABASE_NAME)
            .addMigrations(MIGRATION_76_77, MIGRATION_77_78, MIGRATION_78_79, MIGRATION_79_80)
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = room.openHelper.writableDatabase
            assertThat(sqlite.version).isEqualTo(80)
            sqlite.query("SELECT COUNT(*) FROM justificativas_dia").use {
                it.moveToFirst(); assertThat(it.getInt(0)).isEqualTo(0)
            }
            sqlite.query("SELECT nome FROM empregos WHERE id = 1").use {
                assertThat(it.moveToFirst()).isTrue(); assertThat(it.getString(0)).isEqualTo("Empresa antiga")
            }
            sqlite.query("SELECT COUNT(*) FROM pontos").use {
                it.moveToFirst(); assertThat(it.getInt(0)).isEqualTo(1)
            }
        } finally {
            room.close()
        }
    }

    @Test
    fun `linha de justificativas_dia sobrevive a gerar o backup completo e restaurar`() = runTest {
        // O backup completo é cópia do arquivo do banco: a tabela só sobrevive se estiver no .db copiado.
        val dia = LocalDate.of(2026, 10, 5)
        val criadoEm = LocalDateTime.of(2026, 10, 18, 9, 0)
        val origem = Room.databaseBuilder(context, MeuPontoDatabase::class.java, MeuPontoDatabase.DATABASE_NAME)
            .allowMainThreadQueries().build()
        try {
            val empregoId = origem.empregoDao().inserir(EmpregoEntity(nome = "Empresa"))
            origem.justificativaDiaDao().salvar(
                JustificativaDiaEntity(empregoId = empregoId, data = dia, motivo = "Consulta médica", criadoEm = criadoEm)
            )
            // O CheckpointManager do app (aqui mockado) faz isso em prepareForBackup: leva o WAL para o .db.
            origem.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        } finally {
            origem.close()
        }

        val zip = ByteArrayOutputStream()
        repo().exportarBanco(zip).getOrThrow()

        // Aparelho "novo": o banco local some antes da restauração
        context.deleteDatabase(MeuPontoDatabase.DATABASE_NAME)
        assertThat(context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME).exists()).isFalse()

        repo().importarBanco(ByteArrayInputStream(zip.toByteArray())).getOrThrow()

        val restaurado = Room.databaseBuilder(context, MeuPontoDatabase::class.java, MeuPontoDatabase.DATABASE_NAME)
            .allowMainThreadQueries().build()
        try {
            val todas = restaurado.justificativaDiaDao().listarTodas()
            assertThat(todas).hasSize(1)
            assertThat(todas.single().data).isEqualTo(dia)
            assertThat(todas.single().motivo).isEqualTo("Consulta médica")
            assertThat(todas.single().criadoEm).isEqualTo(criadoEm)
        } finally {
            restaurado.close()
        }
    }
}
