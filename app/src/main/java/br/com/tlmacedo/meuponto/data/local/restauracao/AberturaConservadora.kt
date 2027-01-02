package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico

/** A versão do banco deste app, igual na lista do pacote, na conferência e na partida. */
internal val VERSAO_DO_BANCO: Int = MeuPontoDatabase.MIGRATIONS.maxOf { it.endVersion }

/**
 * A montagem comum do banco do app: a mesma classe e as mesmas migrações em `DatabaseModule` e na restauração, para o
 * banco aprovado aqui ser aceito lá. [nome] pode ser um caminho absoluto.
 */
internal fun construtorDoBanco(
    context: Context,
    nome: String,
    migracoes: Array<Migration> = MeuPontoDatabase.MIGRATIONS
): RoomDatabase.Builder<MeuPontoDatabase> =
    Room.databaseBuilder(context, MeuPontoDatabase::class.java, nome).addMigrations(*migracoes)

/**
 * Abertura conservadora (spec §7.4): o mesmo banco do app, sem nenhum dos caminhos em que a biblioteca apaga ou cria
 * arquivo. Não tem `fallbackToDestructiveMigrationOnDowngrade`: versão maior vira erro, e não tabelas apagadas. As
 * outras três diferenças estão na [FabricaConservadora].
 *
 * O arquivo só é aberto no primeiro uso do `openHelper`. Quem chama fecha.
 */
internal fun abrirBancoConservador(
    context: Context,
    nome: String,
    migracoes: Array<Migration> = MeuPontoDatabase.MIGRATIONS
): MeuPontoDatabase = construtorDoBanco(context, nome, migracoes).openHelperFactory(FabricaConservadora).build()

/**
 * Única barreira contra o banco esvaziado: sem ela, um banco danificado é apagado e recriado vazio **na mesma abertura**
 * e passa em toda a conferência (S15). Vale desde a primeira abertura, no preparo e na conferência.
 */
internal object FabricaConservadora : SupportSQLiteOpenHelper.Factory {

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
        val original = configuration.callback
        val callback = object : SupportSQLiteOpenHelper.Callback(original.version) {
            override fun onConfigure(db: SupportSQLiteDatabase) = original.onConfigure(db)

            // Só é chamado para banco sem versão, e aqui isso nunca é legítimo.
            override fun onCreate(db: SupportSQLiteDatabase): Unit = error(textoTecnico("banco sem versão na restauração"))

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                original.onUpgrade(db, oldVersion, newVersion)

            override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                original.onDowngrade(db, oldVersion, newVersion)

            override fun onOpen(db: SupportSQLiteDatabase) = original.onOpen(db)

            // O padrão apaga o arquivo. Sem fazer nada aqui, quem usava o banco recebe o erro do SQLite.
            override fun onCorruption(db: SupportSQLiteDatabase) = Unit
        }
        return FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(configuration.context)
                .name(configuration.name)
                .callback(callback)
                .noBackupDirectory(configuration.useNoBackupDirectory)
                // O segundo lugar em que a biblioteca apaga o banco, quando a abertura falha.
                .allowDataLossOnRecovery(false)
                .build()
        )
    }
}
