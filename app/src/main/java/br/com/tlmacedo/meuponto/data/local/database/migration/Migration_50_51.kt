package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_50_51 = Migration(50, 51) { db ->
    db.execSQL("ALTER TABLE horarios_dia_semana ADD COLUMN pontosHorariosJson TEXT")
}
