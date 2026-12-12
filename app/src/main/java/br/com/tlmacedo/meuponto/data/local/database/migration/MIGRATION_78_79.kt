package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Conciliação de excedentes (CHM-20261130-3F748AF8, fatia 4): cria `extrato_oficial_evento`
 * (eventos do extrato da empresa) e `conciliacao_movimento` (movimentos com chave de idempotência
 * única), ambas com exclusão em cascata ao apagar o emprego. Não altera nenhum dado existente.
 */
val MIGRATION_78_79 = object : Migration(78, 79) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `extrato_oficial_evento` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`empregoId` INTEGER NOT NULL, " +
                "`data` TEXT NOT NULL, " +
                "`codigoEvento` TEXT NOT NULL, " +
                "`descricao` TEXT NOT NULL, " +
                "`minutosCredito` INTEGER NOT NULL, " +
                "`minutosDebito` INTEGER NOT NULL, " +
                "`saldoOficialMin` INTEGER, " +
                "`statusOficial` TEXT NOT NULL, " +
                "`criadoEm` TEXT NOT NULL, " +
                "FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_extrato_oficial_evento_empregoId_data` " +
                "ON `extrato_oficial_evento` (`empregoId`, `data`)"
        )
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `conciliacao_movimento` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`empregoId` INTEGER NOT NULL, " +
                "`dataReferencia` TEXT NOT NULL, " +
                "`categoria` TEXT NOT NULL, " +
                "`tipo` TEXT NOT NULL, " +
                "`minutos` INTEGER NOT NULL, " +
                "`chaveIdempotencia` TEXT NOT NULL, " +
                "`extratoEventoId` INTEGER, " +
                "`competencia` TEXT, " +
                "`justificativa` TEXT NOT NULL, " +
                "`ajusteSaldoId` INTEGER, " +
                "`criadoEm` TEXT NOT NULL, " +
                "`revertidoEm` TEXT, " +
                "FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_conciliacao_movimento_chaveIdempotencia` " +
                "ON `conciliacao_movimento` (`chaveIdempotencia`)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_conciliacao_movimento_empregoId_dataReferencia` " +
                "ON `conciliacao_movimento` (`empregoId`, `dataReferencia`)"
        )
    }
}
