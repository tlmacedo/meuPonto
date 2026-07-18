package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_66_67 = object : Migration(66, 67) {
    override fun migrate(database: SupportSQLiteDatabase) {
        ChamadoStatusLegacyNormalizer.normalize(database)
    }
}
