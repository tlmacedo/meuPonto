package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_58_59 = object : Migration(58, 59) {
    override fun migrate(database: SupportSQLiteDatabase) {
        /*
         * Separa "habilitar recurso" de "exigir recurso no registro".
         *
         * Compatibilidade:
         * - Antes desta versão, NSR habilitado sempre era obrigatório.
         * - Antes desta versão, localização habilitada sempre era obrigatória.
         *
         * Por isso, para configurações já existentes, preservamos o comportamento
         * antigo copiando o valor de habilitação para o novo campo obrigatório.
         */
        database.execSQL(
            "ALTER TABLE configuracoes_emprego ADD COLUMN nsrObrigatorio INTEGER NOT NULL DEFAULT 0"
        )
        database.execSQL(
            "UPDATE configuracoes_emprego SET nsrObrigatorio = CASE WHEN habilitarNsr = 1 THEN 1 ELSE 0 END"
        )

        database.execSQL(
            "ALTER TABLE configuracoes_emprego ADD COLUMN localizacaoObrigatoria INTEGER NOT NULL DEFAULT 0"
        )
        database.execSQL(
            "UPDATE configuracoes_emprego SET localizacaoObrigatoria = CASE WHEN habilitarLocalizacao = 1 THEN 1 ELSE 0 END"
        )
    }
}
