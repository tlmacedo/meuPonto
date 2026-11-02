package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Justificativa de dia sem registro: cria `justificativas_dia` (um motivo por emprego e dia),
 * com exclusão em cascata ao apagar o emprego. Não apaga nem reescreve nenhum dado existente.
 */
val MIGRATION_76_77 = object : Migration(76, 77) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `justificativas_dia` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`empregoId` INTEGER NOT NULL, " +
                "`data` TEXT NOT NULL, " +
                "`motivo` TEXT NOT NULL, " +
                "`criadoEm` TEXT NOT NULL, " +
                "FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_justificativas_dia_empregoId_data` " +
                "ON `justificativas_dia` (`empregoId`, `data`)"
        )
    }
}
