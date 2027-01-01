package br.com.tlmacedo.medicaoc122

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import java.io.File
import java.io.RandomAccessFile
import java.util.Random

@Entity(tableName = "registros", indices = [Index("dia")])
data class RegistroV1(@PrimaryKey val id: Long, val dia: String, val texto: String)

@Entity(tableName = "registros", indices = [Index("dia")])
data class RegistroV2(@PrimaryKey val id: Long, val dia: String, val texto: String, val extra: String?)

@Dao
interface RegistroDao {
    @Query("SELECT COUNT(*) FROM registros")
    fun contar(): Long
}

@Database(entities = [RegistroV1::class], version = 1, exportSchema = false)
abstract class BancoV1 : RoomDatabase()

@Database(entities = [RegistroV2::class], version = 2, exportSchema = false)
abstract class BancoV2 : RoomDatabase() {
    abstract fun dao(): RegistroDao
}

object Bancos {

    /** Recria a tabela inteira: é a migração mais cara que o Room costuma pedir. */
    val MIGRACAO_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE nova (id INTEGER NOT NULL, dia TEXT NOT NULL, texto TEXT NOT NULL, extra TEXT, PRIMARY KEY(id))")
            db.execSQL("INSERT INTO nova (id, dia, texto) SELECT id, dia, texto FROM registros")
            db.execSQL("DROP TABLE registros")
            db.execSQL("ALTER TABLE nova RENAME TO registros")
            db.execSQL("CREATE INDEX index_registros_dia ON registros (dia)")
        }
    }

    val MIGRACAO_QUE_FALHA = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DELETE FROM registros")
            error("falha proposital na migração")
        }
    }

    /** `nome` pode ser só o nome ou um caminho absoluto. */
    fun abrirV2(
        context: Context,
        nome: String,
        migracao: Migration = MIGRACAO_1_2,
        fabrica: SupportSQLiteOpenHelper.Factory? = null,
    ): BancoV2 = Room.databaseBuilder(context, BancoV2::class.java, nome)
        .addMigrations(migracao)
        .allowMainThreadQueries()
        .apply { if (fabrica != null) openHelperFactory(fabrica) }
        .build()

    /** Cria um banco de teste com `linhas` de ~450 bytes e o deixa num arquivo só. */
    fun criar(context: Context, arquivo: File, versao: Int, linhas: Int) {
        apagar(arquivo)
        arquivo.parentFile!!.mkdirs()
        val banco = if (versao == 1) {
            Room.databaseBuilder(context, BancoV1::class.java, arquivo.path).build()
        } else {
            abrirV2(context, arquivo.path)
        }
        val db = banco.openHelper.writableDatabase
        val sorteio = Random(versao.toLong())
        val letras = CharArray(420)
        db.beginTransaction()
        repeat(linhas) { i ->
            for (c in letras.indices) letras[c] = 'a' + sorteio.nextInt(26)
            db.execSQL(
                "INSERT INTO registros (id, dia, texto) VALUES (?, ?, ?)",
                arrayOf<Any>(i.toLong(), "2026-%02d-%02d".format(1 + i % 12, 1 + i % 28), String(letras)),
            )
        }
        db.setTransactionSuccessful()
        db.endTransaction()
        fecharNumArquivoSo(banco)
    }

    fun fecharNumArquivoSo(banco: RoomDatabase): String {
        val resposta = consultar(banco.openHelper.writableDatabase, "PRAGMA wal_checkpoint(TRUNCATE)")
        banco.close()
        return resposta
    }

    fun consultar(db: SupportSQLiteDatabase, sql: String): String = db.query(sql).use { c ->
        if (!c.moveToFirst()) "(vazio)" else (0 until c.columnCount).joinToString("|") { c.getString(it) ?: "null" }
    }

    fun auxiliares(arquivo: File) = listOf("-wal", "-shm", "-journal").map { File(arquivo.path + it) }

    fun apagar(arquivo: File) {
        arquivo.delete()
        auxiliares(arquivo).forEach { it.delete() }
    }

    /** `user_version` lida direto do cabeçalho, sem abrir o SQLite. */
    fun versaoNoCabecalho(arquivo: File): Int = RandomAccessFile(arquivo, "r").use { it.seek(60); it.readInt() }
}

/** Embrulho da spec (7.4): o `onCorruption` padrão apaga o arquivo; este só avisa. */
class FabricaQueNaoApaga(private val aoCorromper: () -> Unit) : SupportSQLiteOpenHelper.Factory {

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
        val original = configuration.callback
        val embrulho = object : SupportSQLiteOpenHelper.Callback(original.version) {
            override fun onConfigure(db: SupportSQLiteDatabase) = original.onConfigure(db)
            override fun onCreate(db: SupportSQLiteDatabase) = original.onCreate(db)
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                original.onUpgrade(db, oldVersion, newVersion)
            override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                original.onDowngrade(db, oldVersion, newVersion)
            override fun onOpen(db: SupportSQLiteDatabase) = original.onOpen(db)
            override fun onCorruption(db: SupportSQLiteDatabase) = aoCorromper()
        }
        return FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(configuration.context)
                .name(configuration.name)
                .callback(embrulho)
                .noBackupDirectory(configuration.useNoBackupDirectory)
                .allowDataLossOnRecovery(configuration.allowDataLossOnRecovery)
                .build(),
        )
    }
}
