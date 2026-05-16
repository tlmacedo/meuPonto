package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migração da versão 47 para 48:
 * - Adiciona coluna `senhaSalt` na tabela `usuarios` para suporte a hash de senha com PBKDF2.
 * - Usuários existentes recebem salt vazio e precisam redefinir a senha no próximo login.
 */
val MIGRATION_47_48 = object : Migration(47, 48) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `usuarios` ADD COLUMN `senhaSalt` TEXT NOT NULL DEFAULT ''")
    }
}
