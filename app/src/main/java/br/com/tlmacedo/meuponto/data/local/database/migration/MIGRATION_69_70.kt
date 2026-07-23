package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adiciona os toggles de configuração do excedente de jornada no banco de
 * horas e do algoritmo de seleção da tolerância de retorno de intervalo,
 * tornando configuráveis dois comportamentos que antes eram fixos em código.
 *
 * excedenteJornadaNaoContabilizaBanco default 0 (OFF) preserva o
 * comportamento histórico de produção (excedente sempre soma ao banco).
 *
 * toleranciaAplicadaPrimeiroIntervalo default 1 (ON) preserva o
 * comportamento desejado (abono migra para a pausa elegível mais próxima do
 * horário de almoço em qualquer horário do dia).
 */
val MIGRATION_69_70 = object : Migration(69, 70) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE versoes_jornada ADD COLUMN excedenteJornadaNaoContabilizaBanco INTEGER NOT NULL DEFAULT 0"
        )
        database.execSQL(
            "ALTER TABLE versoes_jornada ADD COLUMN toleranciaAplicadaPrimeiroIntervalo INTEGER NOT NULL DEFAULT 1"
        )
    }
}
