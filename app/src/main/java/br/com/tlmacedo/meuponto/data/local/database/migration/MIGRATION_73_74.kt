package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Cargos e salários: cada ajuste passa a ter tipo (aumento, ajuste, premiação,
 * dissídio) e percentual opcional.
 *
 * tipo default 'AJUSTE' converte os ajustes que já existem sem alterar valores;
 * percentual fica nulo nos ajustes antigos (sem alerta de cascata para eles).
 */
val MIGRATION_73_74 = object : Migration(73, 74) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE ajustes_salariais ADD COLUMN tipo TEXT NOT NULL DEFAULT 'AJUSTE'"
        )
        database.execSQL(
            "ALTER TABLE ajustes_salariais ADD COLUMN percentual REAL"
        )
    }
}
