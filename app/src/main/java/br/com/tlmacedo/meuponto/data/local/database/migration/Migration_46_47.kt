package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migração da versão 46 para 47:
 * - Renomeia a coluna `fotoHashMd5` para `fotoHashSha256` na tabela `fotos_comprovante`.
 * - Usa recriação de tabela para compatibilidade com SQLite < 3.25 (API < 30).
 */
val MIGRATION_46_47 = object : Migration(46, 47) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `fotos_comprovante_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `pontoId` INTEGER NOT NULL,
                `empregoId` INTEGER NOT NULL,
                `data` TEXT NOT NULL,
                `diaSemana` TEXT NOT NULL,
                `hora` TEXT NOT NULL,
                `indicePontoDia` INTEGER NOT NULL,
                `nsr` TEXT,
                `latitude` REAL,
                `longitude` REAL,
                `altitude` REAL,
                `precisaoMetros` REAL,
                `enderecoFormatado` TEXT,
                `versaoJornada` INTEGER NOT NULL,
                `tipoJornadaDia` TEXT NOT NULL,
                `horasTrabalhadasDiaMinutos` INTEGER NOT NULL,
                `saldoDiaMinutos` INTEGER NOT NULL,
                `saldoBancoHorasMinutos` INTEGER NOT NULL,
                `fotoPath` TEXT NOT NULL,
                `fotoTimestamp` TEXT NOT NULL,
                `fotoOrigem` TEXT NOT NULL,
                `fotoTamanhoBytes` INTEGER NOT NULL,
                `fotoHashSha256` TEXT NOT NULL,
                `observacao` TEXT,
                `sincronizadoNuvem` INTEGER NOT NULL,
                `sincronizadoEm` TEXT,
                `cloudFileId` TEXT,
                `criadoEm` TEXT NOT NULL,
                `atualizadoEm` TEXT NOT NULL,
                FOREIGN KEY(`pontoId`) REFERENCES `pontos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )"""
        )
        db.execSQL(
            """INSERT INTO `fotos_comprovante_new`
                SELECT id, pontoId, empregoId, data, diaSemana, hora, indicePontoDia, nsr,
                       latitude, longitude, altitude, precisaoMetros, enderecoFormatado,
                       versaoJornada, tipoJornadaDia, horasTrabalhadasDiaMinutos, saldoDiaMinutos,
                       saldoBancoHorasMinutos, fotoPath, fotoTimestamp, fotoOrigem, fotoTamanhoBytes,
                       fotoHashMd5, observacao, sincronizadoNuvem, sincronizadoEm, cloudFileId,
                       criadoEm, atualizadoEm
                FROM `fotos_comprovante`"""
        )
        db.execSQL("DROP TABLE `fotos_comprovante`")
        db.execSQL("ALTER TABLE `fotos_comprovante_new` RENAME TO `fotos_comprovante`")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_fotos_comprovante_pontoId` ON `fotos_comprovante` (`pontoId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fotos_comprovante_empregoId` ON `fotos_comprovante` (`empregoId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fotos_comprovante_data` ON `fotos_comprovante` (`data`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fotos_comprovante_sincronizadoNuvem` ON `fotos_comprovante` (`sincronizadoNuvem`)")
    }
}
