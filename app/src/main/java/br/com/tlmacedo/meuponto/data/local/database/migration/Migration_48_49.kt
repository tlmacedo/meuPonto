package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_48_49 = object : Migration(48, 49) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `log_importacoes` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `empregoId` INTEGER NOT NULL,
                `dataHora` TEXT NOT NULL,
                `periodoInicio` TEXT,
                `periodoFim` TEXT,
                `appOrigem` TEXT NOT NULL,
                `estrategia` TEXT NOT NULL,
                `diasProcessados` INTEGER NOT NULL DEFAULT 0,
                `pontosImportados` INTEGER NOT NULL DEFAULT 0,
                `pontosIgnorados` INTEGER NOT NULL DEFAULT 0,
                `pontosSubstituidos` INTEGER NOT NULL DEFAULT 0,
                `ausenciasImportadas` INTEGER NOT NULL DEFAULT 0,
                `ausenciasIgnoradas` INTEGER NOT NULL DEFAULT 0,
                `totalPendencias` INTEGER NOT NULL DEFAULT 0,
                `totalErros` INTEGER NOT NULL DEFAULT 0,
                `status` TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_log_importacoes_empregoId` ON `log_importacoes` (`empregoId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_log_importacoes_dataHora` ON `log_importacoes` (`dataHora`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `itens_log_importacao` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `logImportacaoId` INTEGER NOT NULL,
                `data` TEXT,
                `descricao` TEXT NOT NULL,
                `tipo` TEXT NOT NULL,
                `subtipo` TEXT,
                FOREIGN KEY(`logImportacaoId`) REFERENCES `log_importacoes`(`id`) ON DELETE CASCADE ON UPDATE NO ACTION
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_itens_log_importacao_logImportacaoId` ON `itens_log_importacao` (`logImportacaoId`)")
    }
}
