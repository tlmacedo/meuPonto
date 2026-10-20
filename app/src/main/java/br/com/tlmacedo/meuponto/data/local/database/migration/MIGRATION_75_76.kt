package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Documentos das férias: cria `documentos_ferias` (aviso, recibo e outros anexos de uma ausência),
 * com exclusão em cascata ao apagar a ausência. Não apaga nem reescreve nenhum dado existente.
 */
val MIGRATION_75_76 = object : Migration(75, 76) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `documentos_ferias` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`ausenciaId` INTEGER NOT NULL, " +
                "`tipo` TEXT NOT NULL, " +
                "`nome` TEXT, " +
                "`arquivoPath` TEXT NOT NULL, " +
                "`mimeType` TEXT NOT NULL, " +
                "`tamanhoBytes` INTEGER NOT NULL, " +
                "`hash` TEXT, " +
                "`criadoEm` TEXT NOT NULL, " +
                "FOREIGN KEY(`ausenciaId`) REFERENCES `ausencias`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_documentos_ferias_ausenciaId` ON `documentos_ferias` (`ausenciaId`)"
        )
    }
}
