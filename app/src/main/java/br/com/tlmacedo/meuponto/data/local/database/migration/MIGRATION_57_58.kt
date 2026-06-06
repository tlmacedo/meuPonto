package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_57_58 = object : Migration(57, 58) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS evento_banco_horas (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                empregoId INTEGER NOT NULL,
                dataHoraEvento TEXT NOT NULL,
                tipoEvento TEXT NOT NULL,
                saldoAnteriorMinutos INTEGER NOT NULL,
                saldoNovoMinutos INTEGER NOT NULL,
                motivo TEXT NOT NULL,
                observacao TEXT,
                referenciaCicloInicio TEXT,
                referenciaCicloFim TEXT,
                automatico INTEGER NOT NULL DEFAULT 0,
                criadoEm TEXT NOT NULL,
                atualizadoEm TEXT NOT NULL,
                FOREIGN KEY(empregoId) REFERENCES empregos(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        database.execSQL(
            "CREATE INDEX IF NOT EXISTS index_evento_banco_horas_empregoId ON evento_banco_horas(empregoId)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS index_evento_banco_horas_dataHoraEvento ON evento_banco_horas(dataHoraEvento)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS index_evento_banco_horas_empregoId_dataHoraEvento ON evento_banco_horas(empregoId, dataHoraEvento)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS index_evento_banco_horas_empregoId_tipoEvento ON evento_banco_horas(empregoId, tipoEvento)"
        )
    }
}
