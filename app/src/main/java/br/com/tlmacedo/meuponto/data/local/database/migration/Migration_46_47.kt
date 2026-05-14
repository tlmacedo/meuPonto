package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migração da versão 46 para 47:
 * - Renomeia a coluna `fotoHashMd5` para `fotoHashSha256` na tabela `fotos_comprovante`.
 * - Parte da migração de MD5 → SHA-256 para auditoria antifraude (Fase 3.2.1).
 * - SQLite 3.25+ (API 30+, minSdk=35) suporta RENAME COLUMN nativamente.
 */
val MIGRATION_46_47 = object : Migration(46, 47) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `fotos_comprovante` RENAME COLUMN `fotoHashMd5` TO `fotoHashSha256`")
    }
}
