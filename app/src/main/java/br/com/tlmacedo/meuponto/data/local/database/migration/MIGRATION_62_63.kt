package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_62_63 = object : Migration(62, 63) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """
            UPDATE chamados
            SET status = 'AGUARDANDO_VALIDACAO_USUARIO'
            WHERE status IN (
                'SOLUCAO_INSTALADA_AGUARDANDO_TESTE',
                'AGUARDANDO_VALIDACAO'
            )
            """.trimIndent()
        )

        database.execSQL(
            """
            UPDATE chamados
            SET status = 'RESOLVIDO'
            WHERE status = 'FECHADO'
            """.trimIndent()
        )
    }
}
