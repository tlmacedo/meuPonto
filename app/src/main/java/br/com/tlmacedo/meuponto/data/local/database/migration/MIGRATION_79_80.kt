package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Chamado CHM-20261130-3F748AF8: a versão da jornada ganha o divisor da hora mensal (200) e os
 * adicionais de hora extra (50 %) e noturno (20 %), usados apenas na simulação de pagamento
 * (estimativa). Nenhum cálculo de saldo muda e nenhum dado existente é apagado ou reescrito.
 */
val MIGRATION_79_80 = object : Migration(79, 80) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE versoes_jornada ADD COLUMN divisorHoraMensal INTEGER NOT NULL DEFAULT 200")
        database.execSQL("ALTER TABLE versoes_jornada ADD COLUMN adicionalHoraExtraPercentual INTEGER NOT NULL DEFAULT 50")
        database.execSQL("ALTER TABLE versoes_jornada ADD COLUMN adicionalNoturnoPercentual INTEGER NOT NULL DEFAULT 20")
    }
}
