package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Chamado CHM-20261130-3F748AF8: a versão da jornada ganha o modo do limite de excedente
 * (a regra "por categoria" é HIPÓTESE NÃO CONFIRMADA; padrão GLOBAL) e a janela/hora noturna
 * (22:00 a 05:00, hora de 52min30s = 3150s). Os padrões reproduzem o comportamento anterior;
 * nenhum dado existente é apagado ou reescrito.
 */
val MIGRATION_77_78 = object : Migration(77, 78) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE versoes_jornada ADD COLUMN modoLimiteExcedente TEXT NOT NULL DEFAULT 'GLOBAL'")
        database.execSQL("ALTER TABLE versoes_jornada ADD COLUMN noturnoInicioMin INTEGER NOT NULL DEFAULT 1320")
        database.execSQL("ALTER TABLE versoes_jornada ADD COLUMN noturnoFimMin INTEGER NOT NULL DEFAULT 300")
        database.execSQL("ALTER TABLE versoes_jornada ADD COLUMN horaNoturnaSegundos INTEGER NOT NULL DEFAULT 3150")
    }
}
