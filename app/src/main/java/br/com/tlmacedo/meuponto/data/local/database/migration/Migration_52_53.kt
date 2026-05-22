package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration

val MIGRATION_52_53 = Migration(52, 53) { db ->
    db.execSQL("ALTER TABLE `configuracoes_emprego` RENAME TO `configuracoes_emprego_old`")
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `configuracoes_emprego` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `empregoId` INTEGER NOT NULL,
            `habilitarNsr` INTEGER NOT NULL DEFAULT 0,
            `tipoNsr` TEXT NOT NULL DEFAULT 'NUMERICO',
            `habilitarLocalizacao` INTEGER NOT NULL DEFAULT 0,
            `localizacaoAutomatica` INTEGER NOT NULL DEFAULT 1,
            `exibirLocalizacaoDetalhes` INTEGER NOT NULL DEFAULT 1,
            `latitude` REAL,
            `longitude` REAL,
            `raioGeofencing` INTEGER NOT NULL DEFAULT 200,
            `fotoHabilitada` INTEGER NOT NULL DEFAULT 0,
            `fotoObrigatoria` INTEGER NOT NULL DEFAULT 0,
            `fotoFormato` TEXT NOT NULL DEFAULT 'JPEG',
            `fotoQualidade` INTEGER NOT NULL DEFAULT 85,
            `fotoResolucaoMaxima` INTEGER NOT NULL DEFAULT 1920,
            `fotoTamanhoMaximoKb` INTEGER NOT NULL DEFAULT 1024,
            `fotoCorrecaoOrientacao` INTEGER NOT NULL DEFAULT 1,
            `fotoApenasCamera` INTEGER NOT NULL DEFAULT 0,
            `fotoIncluirLocalizacaoExif` INTEGER NOT NULL DEFAULT 1,
            `fotoBackupNuvemHabilitado` INTEGER NOT NULL DEFAULT 0,
            `fotoBackupApenasWifi` INTEGER NOT NULL DEFAULT 1,
            `fotoLocalArmazenamento` TEXT,
            `fotoRegistrarPontoOcr` INTEGER NOT NULL DEFAULT 0,
            `fotoValidarComprovante` INTEGER NOT NULL DEFAULT 0,
            `exibirDuracaoTurno` INTEGER NOT NULL DEFAULT 1,
            `exibirDuracaoIntervalo` INTEGER NOT NULL DEFAULT 1,
            `comentarioHabilitado` INTEGER NOT NULL DEFAULT 1,
            `comentarioObrigatorioHoraExtra` INTEGER NOT NULL DEFAULT 0,
            `limiteHoraExtraSemComentario` INTEGER NOT NULL DEFAULT 0,
            `criadoEm` TEXT NOT NULL,
            `atualizadoEm` TEXT NOT NULL,
            FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent()
    )
    db.execSQL(
        """
        INSERT INTO `configuracoes_emprego` (
            `id`, `empregoId`,
            `habilitarNsr`, `tipoNsr`,
            `habilitarLocalizacao`, `localizacaoAutomatica`, `exibirLocalizacaoDetalhes`,
            `latitude`, `longitude`, `raioGeofencing`,
            `fotoHabilitada`, `fotoObrigatoria`, `fotoFormato`, `fotoQualidade`,
            `fotoResolucaoMaxima`, `fotoTamanhoMaximoKb`, `fotoCorrecaoOrientacao`,
            `fotoApenasCamera`, `fotoIncluirLocalizacaoExif`,
            `fotoBackupNuvemHabilitado`, `fotoBackupApenasWifi`, `fotoLocalArmazenamento`,
            `fotoRegistrarPontoOcr`, `fotoValidarComprovante`,
            `exibirDuracaoTurno`, `exibirDuracaoIntervalo`,
            `comentarioHabilitado`, `comentarioObrigatorioHoraExtra`, `limiteHoraExtraSemComentario`,
            `criadoEm`, `atualizadoEm`
        )
        SELECT
            `id`, `empregoId`,
            `habilitarNsr`, `tipoNsr`,
            `habilitarLocalizacao`, `localizacaoAutomatica`, `exibirLocalizacaoDetalhes`,
            `latitude`, `longitude`, `raioGeofencing`,
            `fotoHabilitada`, `fotoObrigatoria`, `fotoFormato`, `fotoQualidade`,
            `fotoResolucaoMaxima`, `fotoTamanhoMaximoKb`, `fotoCorrecaoOrientacao`,
            `fotoApenasCamera`, `fotoIncluirLocalizacaoExif`,
            `fotoBackupNuvemHabilitado`, `fotoBackupApenasWifi`, `fotoLocalArmazenamento`,
            `fotoRegistrarPontoOcr`, `fotoValidarComprovante`,
            `exibirDuracaoTurno`, `exibirDuracaoIntervalo`,
            `comentarioHabilitado`, `comentarioObrigatorioHoraExtra`, `limiteHoraExtraSemComentario`,
            `criadoEm`, `atualizadoEm`
        FROM `configuracoes_emprego_old`
        """.trimIndent()
    )
    db.execSQL("DROP TABLE `configuracoes_emprego_old`")
    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_configuracoes_emprego_empregoId` ON `configuracoes_emprego` (`empregoId`)")
}
