package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_65_66 = object : Migration(65, 66) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE chamado_sync_outbox ADD COLUMN estado TEXT NOT NULL DEFAULT 'PENDING'")
        database.execSQL("ALTER TABLE chamado_sync_outbox ADD COLUMN conflitoRemotoId TEXT")
        database.execSQL("ALTER TABLE chamado_sync_outbox ADD COLUMN bloqueioCodigo TEXT")
        database.execSQL("CREATE INDEX IF NOT EXISTS index_chamado_sync_outbox_estado ON chamado_sync_outbox(estado)")
    }
}
