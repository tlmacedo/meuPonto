package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_64_65 = object : Migration(64, 65) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE chamados ADD COLUMN analiseTecnicaJson TEXT"
        )

        database.execSQL(
            "ALTER TABLE chamados ADD COLUMN analiseAtualizadaEmRemoto TEXT"
        )
    }
}
