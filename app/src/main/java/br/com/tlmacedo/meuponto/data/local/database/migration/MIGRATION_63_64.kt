package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_63_64 = object : Migration(63, 64) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE chamados ADD COLUMN recebidoEmRemoto TEXT"
        )

        database.execSQL(
            "ALTER TABLE chamados ADD COLUMN atualizadoEmRemoto TEXT"
        )
    }
}
