package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adiciona o controle opt-in do contador de férias.
 *
 * DEFAULT 0 mantém todos os registros existentes desabilitados, evitando
 * exibir cards/widgets inesperados após a migração.
 */
val MIGRATION_67_68 = object : Migration(67, 68) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE ausencias ADD COLUMN exibirContadorFerias INTEGER NOT NULL DEFAULT 0"
        )
    }
}
