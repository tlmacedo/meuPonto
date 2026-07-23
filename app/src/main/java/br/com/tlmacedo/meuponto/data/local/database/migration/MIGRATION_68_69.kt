package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adiciona a coluna de métricas de andamento do chamado
 * (CHM-20260721-15B78882), guardadas como JSON opaco vindo do backend —
 * mesmo padrão de `analiseTecnicaJson`. Nula para chamados que ainda não
 * passaram por uma reconciliação após essa versão.
 */
val MIGRATION_68_69 = object : Migration(68, 69) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE chamados ADD COLUMN metricasJson TEXT"
        )
    }
}
