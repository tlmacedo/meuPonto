package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migração da versão 44 para 45:
 * - Remove a coluna `subTipoFolga` deprecated da tabela `ausencias`.
 * - A coluna existia desde a v13 (Migration_13_14) mas nunca mais foi escrita após v5.5.0.
 * - SQLite não suporta DROP COLUMN diretamente, então usa a estratégia recreate-copy-drop.
 */
val MIGRATION_44_45 = object : Migration(44, 45) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `ausencias_new`")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ausencias_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `empregoId` INTEGER NOT NULL,
                `tipo` TEXT NOT NULL,
                `tipoFolga` TEXT,
                `dataInicio` TEXT NOT NULL,
                `dataFim` TEXT NOT NULL,
                `descricao` TEXT,
                `observacao` TEXT,
                `horaInicio` TEXT,
                `duracaoDeclaracaoMinutos` INTEGER,
                `duracaoAbonoMinutos` INTEGER,
                `dataInicioPeriodoAquisitivo` TEXT,
                `dataFimPeriodoAquisitivo` TEXT,
                `periodoAquisitivo` TEXT,
                `imagemUri` TEXT,
                `ativo` INTEGER NOT NULL,
                `criadoEm` TEXT NOT NULL,
                `atualizadoEm` TEXT NOT NULL,
                FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO `ausencias_new` (
                id, empregoId, tipo, tipoFolga, dataInicio, dataFim,
                descricao, observacao, horaInicio, duracaoDeclaracaoMinutos,
                duracaoAbonoMinutos, dataInicioPeriodoAquisitivo,
                dataFimPeriodoAquisitivo, periodoAquisitivo, imagemUri,
                ativo, criadoEm, atualizadoEm
            )
            SELECT
                id, empregoId, tipo, tipoFolga, dataInicio, dataFim,
                descricao, observacao, horaInicio, duracaoDeclaracaoMinutos,
                duracaoAbonoMinutos, dataInicioPeriodoAquisitivo,
                dataFimPeriodoAquisitivo, periodoAquisitivo, imagemUri,
                ativo, criadoEm, atualizadoEm
            FROM `ausencias`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `ausencias`")
        db.execSQL("ALTER TABLE `ausencias_new` RENAME TO `ausencias`")

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ausencias_empregoId` ON `ausencias` (`empregoId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ausencias_tipo` ON `ausencias` (`tipo`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ausencias_dataInicio` ON `ausencias` (`dataInicio`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ausencias_dataFim` ON `ausencias` (`dataFim`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ausencias_ativo` ON `ausencias` (`ativo`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ausencias_empregoId_dataInicio_dataFim` ON `ausencias` (`empregoId`, `dataInicio`, `dataFim`)")
    }
}
