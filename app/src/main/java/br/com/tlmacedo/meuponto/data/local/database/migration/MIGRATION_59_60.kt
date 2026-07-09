package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Sincronização online de chamados (Fase 7 do backend):
 * - Campos de vínculo remoto e estado de sync em `chamados`.
 * - Tabela `chamado_sync_outbox` para operações pendentes de envio.
 */
val MIGRATION_59_60 = object : Migration(59, 60) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `chamados` ADD COLUMN `remoteId` TEXT")
        db.execSQL("ALTER TABLE `chamados` ADD COLUMN `codigoPublico` TEXT")
        db.execSQL("ALTER TABLE `chamados` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
        db.execSQL("ALTER TABLE `chamados` ADD COLUMN `lastSyncedAt` TEXT")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `chamado_sync_outbox` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `entityType` TEXT NOT NULL,
                `chamadoLocalId` INTEGER NOT NULL,
                `operation` TEXT NOT NULL,
                `payload` TEXT,
                `idempotencyKey` TEXT NOT NULL,
                `tentativas` INTEGER NOT NULL,
                `ultimoErro` TEXT,
                `criadoEm` TEXT NOT NULL
            )
            """.trimIndent()
        )
    }
}
