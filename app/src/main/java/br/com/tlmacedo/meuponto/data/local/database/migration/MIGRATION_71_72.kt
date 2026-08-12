package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adiciona `reconhecido_pelo_usuario` a `fechamentos_periodo`.
 *
 * CHM-20260811-FC61133A: o card "Ciclo do Banco Encerrado" da Home deve permanecer
 * visível até o usuário confirmar clicando em "Fechar Ciclo", mesmo que o fechamento
 * automático em segundo plano já tenha rodado e avançado o ciclo. Fechamentos manuais
 * (tipo BANCO_HORAS) resultam de uma ação explícita do usuário e por isso já nascem
 * reconhecidos.
 */
val MIGRATION_71_72 = object : Migration(71, 72) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE fechamentos_periodo ADD COLUMN reconhecido_pelo_usuario INTEGER NOT NULL DEFAULT 0"
        )
        database.execSQL(
            "UPDATE fechamentos_periodo SET reconhecido_pelo_usuario = 1 WHERE tipo = 'BANCO_HORAS'"
        )
    }
}
