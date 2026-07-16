package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_61_62 = object : Migration(61, 62) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE chamados ADD COLUMN payloadCriacaoSyncJson TEXT")
        database.execSQL("ALTER TABLE chamados ADD COLUMN versaoIntegridade INTEGER")
        database.execSQL("ALTER TABLE chamados ADD COLUMN estadoIntegridade TEXT")
        database.execSQL("ALTER TABLE chamados ADD COLUMN hashPacoteMobile TEXT")
        database.execSQL("ALTER TABLE chamados ADD COLUMN hashDiagnostico TEXT")
        database.execSQL("ALTER TABLE chamados ADD COLUMN hashEstadoRemoto TEXT")
        database.execSQL("ALTER TABLE chamados ADD COLUMN sequenciaRemota INTEGER NOT NULL DEFAULT 0")
        database.execSQL("ALTER TABLE chamados ADD COLUMN estadoVerificacaoIntegridade TEXT NOT NULL DEFAULT 'PENDENTE'")
        database.execSQL("ALTER TABLE chamados ADD COLUMN detalheVerificacaoIntegridade TEXT")
    }
}
