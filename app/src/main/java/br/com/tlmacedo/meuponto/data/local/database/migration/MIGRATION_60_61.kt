package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Marca de verificação real de completude no backend, distinta de `lastSyncedAt`
 * (que só significa "a última chamada teve sucesso"). Só é gravada quando a
 * reconciliação confirma, via round-trip, que diagnóstico e anexos estão completos.
 */
val MIGRATION_60_61 = object : Migration(60, 61) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `chamados` ADD COLUMN `verificadoCompletoEm` TEXT")
    }
}
