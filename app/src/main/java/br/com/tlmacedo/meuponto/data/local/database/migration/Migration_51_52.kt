package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_51_52 = Migration(51, 52) { db ->
    db.recriarConfiguracoesEmpregoComLocalizacaoAutomaticaDefault()

    db.execSQL("ALTER TABLE versoes_jornada RENAME TO versoes_jornada_old")
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `versoes_jornada` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `empregoId` INTEGER NOT NULL,
            `dataInicio` TEXT NOT NULL,
            `dataFim` TEXT,
            `descricao` TEXT,
            `numeroVersao` INTEGER NOT NULL DEFAULT 1,
            `vigente` INTEGER NOT NULL DEFAULT 1,
            `jornadaMaximaDiariaMinutos` INTEGER NOT NULL DEFAULT 600,
            `intervaloMinimoInterjornadaMinutos` INTEGER NOT NULL DEFAULT 660,
            `turnoMaximoMinutos` INTEGER NOT NULL DEFAULT 360,
            `intervaloMinimoAlmocoMinutos` INTEGER NOT NULL DEFAULT 60,
            `intervaloMinimoDescansoMinutos` INTEGER NOT NULL DEFAULT 15,
            `toleranciaRetornoIntervaloMinutos` INTEGER NOT NULL DEFAULT 5,
            `cargaHorariaDiariaMinutos` INTEGER NOT NULL DEFAULT 480,
            `acrescimoMinutosDiasPontes` INTEGER NOT NULL DEFAULT 12,
            `cargaHorariaSemanalMinutos` INTEGER NOT NULL DEFAULT 2460,
            `primeiroDiaSemana` TEXT NOT NULL DEFAULT 'SEGUNDA',
            `diaInicioFechamentoRH` INTEGER NOT NULL DEFAULT 1,
            `zerarSaldoSemanal` INTEGER NOT NULL DEFAULT 0,
            `zerarSaldoPeriodoRH` INTEGER NOT NULL DEFAULT 0,
            `ocultarSaldoTotal` INTEGER NOT NULL DEFAULT 0,
            `bancoHorasHabilitado` INTEGER NOT NULL DEFAULT 0,
            `periodoBancoDias` INTEGER NOT NULL DEFAULT 0,
            `periodoBancoSemanas` INTEGER NOT NULL DEFAULT 0,
            `periodoBancoMeses` INTEGER NOT NULL DEFAULT 0,
            `periodoBancoAnos` INTEGER NOT NULL DEFAULT 0,
            `dataInicioCicloBancoAtual` TEXT,
            `diasUteisLembreteFechamento` INTEGER NOT NULL DEFAULT 3,
            `habilitarSugestaoAjuste` INTEGER NOT NULL DEFAULT 0,
            `zerarBancoAntesPeriodo` INTEGER NOT NULL DEFAULT 0,
            `exigeJustificativaInconsistencia` INTEGER NOT NULL DEFAULT 0,
            `criadoEm` TEXT NOT NULL,
            `atualizadoEm` TEXT NOT NULL,
            FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent()
    )
    db.execSQL(
        """
        INSERT INTO versoes_jornada SELECT
            id, empregoId, dataInicio, dataFim, descricao, numeroVersao, vigente,
            jornadaMaximaDiariaMinutos, intervaloMinimoInterjornadaMinutos, turnoMaximoMinutos,
            intervaloMinimoAlmocoMinutos, intervaloMinimoDescansoMinutos,
            toleranciaRetornoIntervaloMinutos,
            cargaHorariaDiariaMinutos, acrescimoMinutosDiasPontes, cargaHorariaSemanalMinutos,
            primeiroDiaSemana, diaInicioFechamentoRH, zerarSaldoSemanal, zerarSaldoPeriodoRH,
            ocultarSaldoTotal, bancoHorasHabilitado, periodoBancoDias, periodoBancoSemanas,
            periodoBancoMeses, periodoBancoAnos, dataInicioCicloBancoAtual,
            diasUteisLembreteFechamento, habilitarSugestaoAjuste, zerarBancoAntesPeriodo,
            exigeJustificativaInconsistencia, criadoEm, atualizadoEm
        FROM versoes_jornada_old
        """.trimIndent()
    )
    db.execSQL("DROP TABLE versoes_jornada_old")
    db.execSQL("CREATE INDEX IF NOT EXISTS `index_versoes_jornada_empregoId` ON `versoes_jornada` (`empregoId`)")
    db.execSQL("CREATE INDEX IF NOT EXISTS `index_versoes_jornada_empregoId_dataInicio` ON `versoes_jornada` (`empregoId`, `dataInicio`)")
    db.execSQL("CREATE INDEX IF NOT EXISTS `index_versoes_jornada_empregoId_dataFim` ON `versoes_jornada` (`empregoId`, `dataFim`)")
}

private fun SupportSQLiteDatabase.recriarConfiguracoesEmpregoComLocalizacaoAutomaticaDefault() {
    execSQL("ALTER TABLE configuracoes_emprego RENAME TO configuracoes_emprego_old")
    execSQL(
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
    execSQL(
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
    execSQL("DROP TABLE configuracoes_emprego_old")
    execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_configuracoes_emprego_empregoId` ON `configuracoes_emprego` (`empregoId`)")
}
