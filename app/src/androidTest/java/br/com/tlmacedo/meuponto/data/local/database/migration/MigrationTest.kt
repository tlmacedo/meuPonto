package br.com.tlmacedo.meuponto.data.local.database.migration

import android.database.sqlite.SQLiteDatabase
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val TEST_DB = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MeuPontoDatabase::class.java.canonicalName,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    @Throws(IOException::class)
    fun migrate22To23() {
        var db = helper.createDatabase(TEST_DB, 22)
        db.close()

        // Executar migração
        db = helper.runMigrationsAndValidate(TEST_DB, 23, true, MIGRATION_22_23)

        // Verificar se as colunas foram adicionadas na tabela pontos
        val cursorPontos = db.query("PRAGMA table_info(pontos)")
        var foundIsDeleted = false
        var foundDeletedAt = false
        var foundUpdatedAt = false
        while (cursorPontos.moveToNext()) {
            val name = cursorPontos.getString(cursorPontos.getColumnIndexOrThrow("name"))
            if (name == "is_deleted") foundIsDeleted = true
            if (name == "deleted_at") foundDeletedAt = true
            if (name == "updated_at") foundUpdatedAt = true
        }
        cursorPontos.close()
        assert(foundIsDeleted) { "Coluna 'is_deleted' não encontrada em pontos após migração 22->23" }
        assert(foundDeletedAt) { "Coluna 'deleted_at' não encontrada em pontos após migração 22->23" }
        assert(foundUpdatedAt) { "Coluna 'updated_at' não encontrada em pontos após migração 22->23" }
        
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate23To24() {
        var db = helper.createDatabase(TEST_DB, 23)
        db.close()

        // Executar migração
        db = helper.runMigrationsAndValidate(TEST_DB, 24, true, MIGRATION_23_24)

        // Verificar se as colunas foram adicionadas na tabela ajustes_saldo
        val cursor = db.query("PRAGMA table_info(ajustes_saldo)")
        var foundTipo = false
        var foundAtualizadoEm = false
        while (cursor.moveToNext()) {
            val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
            if (name == "tipo") foundTipo = true
            if (name == "atualizadoEm") foundAtualizadoEm = true
        }
        cursor.close()
        assert(foundTipo) { "Coluna 'tipo' não encontrada em ajustes_saldo após migração 23->24" }
        assert(foundAtualizadoEm) { "Coluna 'atualizadoEm' não encontrada em ajustes_saldo após migração 23->24" }
        
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate24To25() {
        var db = helper.createDatabase(TEST_DB, 24)
        db.close()

        // Executar migração vazia
        db = helper.runMigrationsAndValidate(TEST_DB, 25, true, MIGRATION_24_25)
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate22To27() {
        // Teste de migração completa desde a 22
        helper.createDatabase(TEST_DB, 22).close()

        helper.runMigrationsAndValidate(
            TEST_DB,
            27,
            true,
            MIGRATION_22_23,
            MIGRATION_23_24,
            MIGRATION_24_25,
            MIGRATION_25_26,
            MIGRATION_26_27
        )
    }

    @Test
    @Throws(IOException::class)
    fun migrate26To27() {
        helper.createDatabase(TEST_DB, 26).close()

        // Executar migração e validar schema
        helper.runMigrationsAndValidate(TEST_DB, 27, true, MIGRATION_26_27)
    }

    @Test
    @Throws(IOException::class)
    fun migrate27To28() {
        helper.createDatabase(TEST_DB, 27).close()

        // Executar migração e validar schema
        helper.runMigrationsAndValidate(TEST_DB, 28, true, MIGRATION_27_28)
    }

    @Test
    @Throws(IOException::class)
    fun migrate28To29() {
        helper.createDatabase(TEST_DB, 28).close()

        // Executar migração e validar schema
        helper.runMigrationsAndValidate(TEST_DB, 29, true, MIGRATION_28_29)
    }

    @Test
    @Throws(IOException::class)
    fun migrate29To30() {
        helper.createDatabase(TEST_DB, 29).close()

        // Executar migração e validar schema
        helper.runMigrationsAndValidate(TEST_DB, 30, true, MIGRATION_29_30)
    }

    @Test
    @Throws(IOException::class)
    fun migrate22To30() {
        // Teste de migração completa desde a 22 até a 30
        helper.createDatabase(TEST_DB, 22).close()

        helper.runMigrationsAndValidate(
            TEST_DB,
            30,
            true,
            MIGRATION_22_23,
            MIGRATION_23_24,
            MIGRATION_24_25,
            MIGRATION_25_26,
            MIGRATION_26_27,
            MIGRATION_27_28,
            MIGRATION_28_29,
            MIGRATION_29_30
        )
    }

    @Test
    @Throws(IOException::class)
    fun migrate30To31() {
        helper.createDatabase(TEST_DB, 30).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 31, true, MIGRATION_30_31)
        val cols = db.tableColumns("versoes_jornada")
        assert("intervaloMinimoDescansoMinutos" in cols) { "intervaloMinimoDescansoMinutos ausente em versoes_jornada" }
        assert("toleranciaRetornoIntervaloMinutos" in cols) { "toleranciaRetornoIntervaloMinutos ausente em versoes_jornada" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate31To32() {
        helper.createDatabase(TEST_DB, 31).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 32, true, MIGRATION_31_32)
        assert("logo" in db.tableColumns("empregos")) { "coluna logo ausente em empregos" }
        assert("foto_origem" in db.tableColumns("pontos")) { "coluna foto_origem ausente em pontos" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate32To33() {
        helper.createDatabase(TEST_DB, 32).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 33, true, MIGRATION_32_33)
        val empregosCols = db.tableColumns("empregos")
        assert("razaoSocial" in empregosCols) { "coluna razaoSocial ausente em empregos" }
        assert("cnpj" in empregosCols) { "coluna cnpj ausente em empregos" }
        assert("foto_origem" in db.tableColumns("pontos")) { "coluna foto_origem ausente em pontos" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate33To34() {
        helper.createDatabase(TEST_DB, 33).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 34, true, MIGRATION_33_34)
        val cols = db.tableColumns("empregos")
        assert("razaoSocial" in cols) { "coluna razaoSocial ausente em empregos após 33->34" }
        assert("cnpj" in cols) { "coluna cnpj ausente em empregos após 33->34" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate34To35() {
        helper.createDatabase(TEST_DB, 34).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 35, true, MIGRATION_34_35)
        val empregCols = db.tableColumns("empregos")
        assert("apelido" in empregCols) { "coluna apelido ausente em empregos" }
        val configCols = db.tableColumns("configuracoes_emprego")
        assert("fotoLocalArmazenamento" in configCols) { "coluna fotoLocalArmazenamento ausente em configuracoes_emprego" }
        assert("fotoValidarComprovante" in configCols) { "coluna fotoValidarComprovante ausente em configuracoes_emprego" }
        assert("exibirDuracaoTurno" in configCols) { "coluna exibirDuracaoTurno ausente em configuracoes_emprego" }
        assert("exibirDuracaoIntervalo" in configCols) { "coluna exibirDuracaoIntervalo ausente em configuracoes_emprego" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate35To36() {
        helper.createDatabase(TEST_DB, 35).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 36, true, MIGRATION_35_36)
        val configCols = db.tableColumns("configuracoes_emprego")
        assert("fotoRegistrarPontoOcr" in configCols) { "coluna fotoRegistrarPontoOcr ausente" }
        assert("diaInicioFechamentoRH" in configCols) { "coluna diaInicioFechamentoRH ausente" }
        assert("bancoHorasHabilitado" in configCols) { "coluna bancoHorasHabilitado ausente" }
        assert("exigeJustificativaInconsistencia" in configCols) { "coluna exigeJustificativaInconsistencia ausente" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate36To37() {
        helper.createDatabase(TEST_DB, 36).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 37, true, MIGRATION_36_37)
        assert("limiteHoraExtraSemComentario" in db.tableColumns("configuracoes_emprego")) {
            "coluna limiteHoraExtraSemComentario ausente"
        }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate37To38() {
        helper.createDatabase(TEST_DB, 37).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 38, true, MIGRATION_37_38)
        val cols = db.tableColumns("ausencias")
        assert("tipo" in cols) { "coluna tipo ausente em ausencias" }
        assert("ativo" in cols) { "coluna ativo ausente em ausencias" }
        assert("empregoId" in cols) { "coluna empregoId ausente em ausencias" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate38To39() {
        helper.createDatabase(TEST_DB, 38).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 39, true, MIGRATION_38_39)
        val cols = db.tableColumns("geocodificacao_cache")
        assert("latitude" in cols) { "coluna latitude ausente em geocodificacao_cache" }
        assert("longitude" in cols) { "coluna longitude ausente em geocodificacao_cache" }
        assert("endereco" in cols) { "coluna endereco ausente em geocodificacao_cache" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate39To40() {
        helper.createDatabase(TEST_DB, 39).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 40, true, MIGRATION_39_40)
        val cols = db.tableColumns("configuracoes_emprego")
        assert("latitude" in cols) { "coluna latitude ausente em configuracoes_emprego" }
        assert("longitude" in cols) { "coluna longitude ausente em configuracoes_emprego" }
        assert("raioGeofencing" in cols) { "coluna raioGeofencing ausente em configuracoes_emprego" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate40To41() {
        helper.createDatabase(TEST_DB, 40).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 41, true, MIGRATION_40_41)
        assert("observacao" in db.tableColumns("fotos_comprovante")) {
            "coluna observacao ausente em fotos_comprovante"
        }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate41To42() {
        helper.createDatabase(TEST_DB, 41).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 42, true, MIGRATION_41_42)
        val cols = db.tableColumns("pontos")
        assert("nsr_auto_filled" in cols) { "coluna nsr_auto_filled ausente em pontos" }
        assert("hora_auto_filled" in cols) { "coluna hora_auto_filled ausente em pontos" }
        assert("data_auto_filled" in cols) { "coluna data_auto_filled ausente em pontos" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate42To43() {
        helper.createDatabase(TEST_DB, 42).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 43, true, MIGRATION_42_43)
        assert("id" in db.tableColumns("cloud_sync_queue")) { "tabela cloud_sync_queue não criada" }
        assert("id" in db.tableColumns("chamados")) { "tabela chamados não criada" }
        val histCols = db.tableColumns("historico_chamados")
        assert("chamadoId" in histCols) { "coluna chamadoId ausente em historico_chamados" }
        assert("statusNovo" in histCols) { "coluna statusNovo ausente em historico_chamados" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate43To44() {
        helper.createDatabase(TEST_DB, 43).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 44, true, MIGRATION_43_44)
        val chamadosCols = db.tableColumns("chamados")
        assert("passosParaReproduzir" in chamadosCols) { "coluna passosParaReproduzir ausente em chamados" }
        assert("deviceInfo" in chamadosCols) { "coluna deviceInfo ausente em chamados" }
        assert("usuarioId" in chamadosCols) { "coluna usuarioId ausente em chamados" }
        assert("chamadoIdentificador" in db.tableColumns("historico_chamados")) {
            "coluna chamadoIdentificador ausente em historico_chamados"
        }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate44To45() {
        helper.createDatabase(TEST_DB, 44).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 45, true, MIGRATION_44_45)
        val cols = db.tableColumns("ausencias")
        assert("subTipoFolga" !in cols) { "coluna subTipoFolga deveria ter sido removida em 44->45" }
        assert("tipo" in cols) { "coluna tipo ausente em ausencias após 44->45" }
        assert("ativo" in cols) { "coluna ativo ausente em ausencias após 44->45" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate45To46() {
        helper.createDatabase(TEST_DB, 45).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 46, true, MIGRATION_45_46)
        val cols = db.tableColumns("horarios_dia_semana")
        assert("intervaloMinimoMinutos" !in cols) { "coluna intervaloMinimoMinutos deveria ter sido removida em 45->46" }
        assert("toleranciaIntervaloMaisMinutos" !in cols) { "coluna toleranciaIntervaloMaisMinutos deveria ter sido removida em 45->46" }
        assert("cargaHorariaMinutos" in cols) { "coluna cargaHorariaMinutos ausente após 45->46" }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate49To52() {
        helper.createDatabase(TEST_DB, 49).close()
        val db = helper.runMigrationsAndValidate(
            TEST_DB, 52, true,
            MIGRATION_49_50, MIGRATION_50_51, MIGRATION_51_52
        )

        assert(db.tableColumnDefault("configuracoes_emprego", "localizacaoAutomatica") == "1") {
            "default de localizacaoAutomatica deveria ser 1 após migração 49->52"
        }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate51To52() {
        helper.createDatabase(TEST_DB, 51).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 52, true, MIGRATION_51_52)

        assert(db.tableColumnDefault("configuracoes_emprego", "localizacaoAutomatica") == "1") {
            "default de localizacaoAutomatica deveria ser 1 após migração 51->52"
        }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate52To53CorrigeDefaultLocalizacaoAutomaticaPreservandoDados() {
        var db = helper.createDatabase(TEST_DB, 52)
        db.execSQL(
            """
            INSERT INTO `empregos` (
                `id`, `nome`, `razaoSocial`, `cnpj`, `apelido`, `endereco`,
                `dataInicioTrabalho`, `dataTerminoTrabalho`, `descricao`,
                `ativo`, `arquivado`, `ordem`, `logo`, `criadoEm`, `atualizadoEm`
            ) VALUES (
                1, 'Empresa Teste', NULL, NULL, 'Teste', NULL,
                '2026-01-01', NULL, NULL,
                1, 0, 0, NULL, '2026-01-01T00:00', '2026-01-01T00:00'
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
            ) VALUES (
                1, 1,
                0, 'NUMERICO',
                1, 0, 1,
                -3.1, -60.0, 300,
                0, 0, 'JPEG', 85,
                1920, 1024, 1,
                0, 1,
                0, 1, NULL,
                0, 0,
                1, 1,
                1, 0, 0,
                '2026-01-01T00:00', '2026-01-01T00:00'
            )
            """.trimIndent()
        )
        db.close()

        db = helper.runMigrationsAndValidate(TEST_DB, 53, true, MIGRATION_52_53)

        assert(db.tableColumnDefault("configuracoes_emprego", "localizacaoAutomatica") == "1") {
            "default de localizacaoAutomatica deveria ser 1 após migração 52->53"
        }

        val cursor =
            db.query("SELECT localizacaoAutomatica, raioGeofencing FROM configuracoes_emprego WHERE id = 1")
        assert(cursor.moveToFirst()) { "configuração de emprego deveria ter sido preservada" }
        assert(cursor.getInt(0) == 0) { "valor existente de localizacaoAutomatica deveria ser preservado" }
        assert(cursor.getInt(1) == 300) { "demais dados da configuração deveriam ser preservados" }
        cursor.close()
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate30To46() {
        helper.createDatabase(TEST_DB, 30).close()
        helper.runMigrationsAndValidate(
            TEST_DB, 46, true,
            MIGRATION_30_31, MIGRATION_31_32, MIGRATION_32_33, MIGRATION_33_34,
            MIGRATION_34_35, MIGRATION_35_36, MIGRATION_36_37, MIGRATION_37_38,
            MIGRATION_38_39, MIGRATION_39_40, MIGRATION_40_41, MIGRATION_41_42,
            MIGRATION_42_43, MIGRATION_43_44, MIGRATION_44_45, MIGRATION_45_46
        )
    }

    @Test
    @Throws(IOException::class)
    fun migrate22To46() {
        helper.createDatabase(TEST_DB, 22).close()
        helper.runMigrationsAndValidate(
            TEST_DB, 46, true,
            MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26,
            MIGRATION_26_27, MIGRATION_27_28, MIGRATION_28_29, MIGRATION_29_30,
            MIGRATION_30_31, MIGRATION_31_32, MIGRATION_32_33, MIGRATION_33_34,
            MIGRATION_34_35, MIGRATION_35_36, MIGRATION_36_37, MIGRATION_37_38,
            MIGRATION_38_39, MIGRATION_39_40, MIGRATION_40_41, MIGRATION_41_42,
            MIGRATION_42_43, MIGRATION_43_44, MIGRATION_44_45, MIGRATION_45_46
        )
    }

    @Test
    @Throws(IOException::class)
    fun migrate65To66PreservaOutboxEAdicionaBloqueioSuporte() {
        var db = helper.createDatabase(TEST_DB, 65)
        db.execSQL(
            """INSERT INTO chamado_sync_outbox
                (id, entityType, chamadoLocalId, operation, payload, idempotencyKey, tentativas, ultimoErro, criadoEm)
                VALUES (1, 'CHAMADO', 99, 'CREATE', NULL, 'CREATE:preservada', 2, 'erro anterior', '2026-07-17T20:00:00')"""
        )
        db.close()

        db = helper.runMigrationsAndValidate(TEST_DB, 66, true, MIGRATION_65_66)
        val cursor =
            db.query("SELECT estado, conflitoRemotoId, bloqueioCodigo, idempotencyKey FROM chamado_sync_outbox WHERE id = 1")
        assert(cursor.moveToFirst())
        assert(cursor.getString(0) == "PENDING")
        assert(cursor.isNull(1))
        assert(cursor.isNull(2))
        assert(cursor.getString(3) == "CREATE:preservada")
        cursor.close()
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate66To67CanonizaStatusLegadosSemPerderHistorico() {
        var db = helper.createDatabase(TEST_DB, 66)
        db.execSQL(
            """INSERT INTO chamados
                (id, identificador, titulo, descricao, categoria, status, prioridade,
                 usuarioNome, usuarioEmail, criadoEm, atualizadoEm, tokenSync,
                 sequenciaSync, syncStatus, sequenciaRemota, estadoVerificacaoIntegridade)
                VALUES (1, 'CHM-LEGADO', 'Título preservado', 'Descrição preservada',
                 'SUPORTE', ' fechado ', 'MEDIA', 'Usuário', 'user@example.com',
                 '2026-05-20T10:00:00', '2026-05-25T14:35:47', 'token-preservado',
                 2, 'SYNCED', 7, 'VERIFICADO')"""
        )
        db.execSQL(
            """INSERT INTO historico_chamados
                (id, chamadoId, chamadoIdentificador, statusAnterior, statusNovo,
                 mensagem, autor, criadoEm)
                VALUES (10, 1, 'CHM-LEGADO', 'RESOLVIDO', 'FECHADO',
                 'Mensagem preservada', 'Sistema', '2026-05-25T14:35:47')"""
        )
        db.execSQL(
            """INSERT INTO historico_chamados
                (id, chamadoId, chamadoIdentificador, statusAnterior, statusNovo,
                 mensagem, autor, criadoEm)
                VALUES (11, 1, 'CHM-LEGADO', 'RECEBIDO', 'AGUARDANDO_VALIDACAO',
                 'Segunda mensagem', 'Suporte', '2026-05-24T11:00:00')"""
        )
        db.close()

        db = helper.runMigrationsAndValidate(TEST_DB, 67, true, MIGRATION_66_67)

        db.query(
            "SELECT status, titulo, descricao, tokenSync, sequenciaSync, sequenciaRemota FROM chamados WHERE id = 1"
        ).use { cursor ->
            assert(cursor.moveToFirst())
            assert(cursor.getString(0) == "RESOLVIDO")
            assert(cursor.getString(1) == "Título preservado")
            assert(cursor.getString(2) == "Descrição preservada")
            assert(cursor.getString(3) == "token-preservado")
            assert(cursor.getInt(4) == 2)
            assert(cursor.getLong(5) == 7L)
        }

        db.query(
            "SELECT id, statusAnterior, statusNovo, mensagem, autor, criadoEm FROM historico_chamados ORDER BY id"
        ).use { cursor ->
            assert(cursor.count == 2)
            assert(cursor.moveToFirst())
            assert(cursor.getLong(0) == 10L)
            assert(cursor.getString(1) == "RESOLVIDO")
            assert(cursor.getString(2) == "RESOLVIDO")
            assert(cursor.getString(3) == "Mensagem preservada")
            assert(cursor.getString(4) == "Sistema")
            assert(cursor.getString(5) == "2026-05-25T14:35:47")

            assert(cursor.moveToNext())
            assert(cursor.getLong(0) == 11L)
            assert(cursor.getString(1) == "ENVIADO_PARA_EQUIPE")
            assert(cursor.getString(2) == "AGUARDANDO_VALIDACAO_USUARIO")
            assert(cursor.getString(3) == "Segunda mensagem")
        }
        db.close()
    }

    @Test
    fun normalizadorDeStagingCorrigeBackupVersao66AntesDaInstalacao() {
        var db = helper.createDatabase(TEST_DB, 66)
        db.execSQL(
            """INSERT INTO chamados
                (id, identificador, titulo, descricao, categoria, status, prioridade,
                 usuarioNome, usuarioEmail, criadoEm, atualizadoEm, tokenSync,
                 sequenciaSync, syncStatus, sequenciaRemota, estadoVerificacaoIntegridade)
                VALUES (2, 'CHM-BACKUP', 'Backup legado', 'Preservar', 'SUPORTE',
                 'FECHADO', 'MEDIA', 'Usuário', 'user@example.com',
                 '2026-05-20T10:00:00', '2026-05-25T14:35:47', '', 0,
                 'SYNCED', 0, 'PENDENTE')"""
        )
        db.execSQL(
            """INSERT INTO historico_chamados
                (id, chamadoId, chamadoIdentificador, statusAnterior, statusNovo,
                 mensagem, autor, criadoEm)
                VALUES (20, 2, 'CHM-BACKUP', 'RESOLVIDO', 'FECHADO',
                 'Fechado no backup', 'Sistema', '2026-05-25T14:35:47')"""
        )
        db.close()

        val databaseFile = InstrumentationRegistry.getInstrumentation()
            .targetContext.getDatabasePath(TEST_DB)
        val sqliteDatabase = SQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE,
        )
        try {
            ChamadoStatusLegacyNormalizer.normalize(sqliteDatabase)
            sqliteDatabase.rawQuery(
                "SELECT c.status, h.statusAnterior, h.statusNovo, h.mensagem " +
                        "FROM chamados c JOIN historico_chamados h ON h.chamadoId = c.id " +
                        "WHERE c.id = 2",
                null,
            ).use { cursor ->
                assert(cursor.moveToFirst())
                assert(cursor.getString(0) == "RESOLVIDO")
                assert(cursor.getString(1) == "RESOLVIDO")
                assert(cursor.getString(2) == "RESOLVIDO")
                assert(cursor.getString(3) == "Fechado no backup")
            }
        } finally {
            sqliteDatabase.close()
        }
    }

    @Test
    @Throws(IOException::class)
    fun migrate69To70AdicionaTogglesDeJornadaComDefaultsCorretos() {
        helper.createDatabase(TEST_DB, 69).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 70, true, MIGRATION_69_70)

        val cols = db.tableColumns("versoes_jornada")
        assert("excedenteJornadaNaoContabilizaBanco" in cols) {
            "excedenteJornadaNaoContabilizaBanco ausente em versoes_jornada"
        }
        assert("toleranciaAplicadaPrimeiroIntervalo" in cols) {
            "toleranciaAplicadaPrimeiroIntervalo ausente em versoes_jornada"
        }

        assert(
            db.tableColumnDefault(
                "versoes_jornada",
                "excedenteJornadaNaoContabilizaBanco"
            ) == "0"
        ) {
            "excedenteJornadaNaoContabilizaBanco deve ter default 0 (OFF), preservando o comportamento histórico"
        }
        assert(
            db.tableColumnDefault(
                "versoes_jornada",
                "toleranciaAplicadaPrimeiroIntervalo"
            ) == "1"
        ) {
            "toleranciaAplicadaPrimeiroIntervalo deve ter default 1 (ON)"
        }

        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate71To72AdicionaReconhecidoPeloUsuarioEMarcaFechamentosManuais() {
        var db = helper.createDatabase(TEST_DB, 71)
        db.execSQL(
            """INSERT INTO fechamentos_periodo
                (id, emprego_id, data_fechamento, data_inicio_periodo, data_fim_periodo,
                 saldo_anterior_minutos, tipo, observacao, criado_em)
                VALUES (1, 1, '2026-08-11', '2026-02-11', '2026-08-10',
                 3, 'BANCO_HORAS', 'Fechamento manual', '2026-08-11T08:00:00')"""
        )
        db.execSQL(
            """INSERT INTO fechamentos_periodo
                (id, emprego_id, data_fechamento, data_inicio_periodo, data_fim_periodo,
                 saldo_anterior_minutos, tipo, observacao, criado_em)
                VALUES (2, 1, '2026-08-11', '2026-02-11', '2026-08-10',
                 -268, 'CICLO_BANCO_AUTOMATICO', 'Fechamento automático', '2026-08-11T08:00:00')"""
        )
        db.close()

        db = helper.runMigrationsAndValidate(TEST_DB, 72, true, MIGRATION_71_72)

        val cols = db.tableColumns("fechamentos_periodo")
        assert("reconhecido_pelo_usuario" in cols) {
            "coluna reconhecido_pelo_usuario ausente em fechamentos_periodo após 71->72"
        }

        db.query("SELECT reconhecido_pelo_usuario FROM fechamentos_periodo WHERE id = 1")
            .use { cursor ->
                assert(cursor.moveToFirst())
                assert(cursor.getInt(0) == 1) { "fechamento manual deveria nascer reconhecido" }
            }
        db.query("SELECT reconhecido_pelo_usuario FROM fechamentos_periodo WHERE id = 2")
            .use { cursor ->
                assert(cursor.moveToFirst())
                assert(cursor.getInt(0) == 0) { "fechamento automático deveria permanecer não reconhecido" }
            }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate73To74AdicionaTipoEPercentualAosAjustesSalariais() {
        var db = helper.createDatabase(TEST_DB, 73)
        db.execSQL(
            """INSERT INTO empregos
                (id, nome, ativo, arquivado, ordem, criadoEm, atualizadoEm)
                VALUES (1, 'Empresa', 1, 0, 0, '2026-01-01T08:00:00', '2026-01-01T08:00:00')"""
        )
        db.execSQL(
            """INSERT INTO historico_cargos
                (id, empregoId, funcao, salarioInicial, dataInicio, criadoEm, atualizadoEm)
                VALUES (1, 1, 'Analista', 5000.0, '2026-01-01', '2026-01-01T08:00:00', '2026-01-01T08:00:00')"""
        )
        db.execSQL(
            """INSERT INTO ajustes_salariais
                (id, historicoCargoId, dataAjuste, novoSalario, observacao, criadoEm)
                VALUES (1, 1, '2026-07-01', 5500.0, 'Antigo', '2026-07-01T08:00:00')"""
        )
        db.close()

        db = helper.runMigrationsAndValidate(TEST_DB, 74, true, MIGRATION_73_74)

        val cols = db.tableColumns("ajustes_salariais")
        assert("tipo" in cols) { "tipo ausente em ajustes_salariais" }
        assert("percentual" in cols) { "percentual ausente em ajustes_salariais" }
        assert(
            db.tableColumnDefault("ajustes_salariais", "tipo")?.trim('\'') == "AJUSTE"
        ) { "tipo deve ter default 'AJUSTE', convertendo os ajustes existentes" }

        val cursor = db.query("SELECT tipo, percentual, novoSalario FROM ajustes_salariais WHERE id = 1")
        assert(cursor.moveToFirst()) { "ajuste existente sumiu na migração 73->74" }
        assert(cursor.getString(0) == "AJUSTE") { "ajuste antigo deve virar tipo AJUSTE" }
        assert(cursor.isNull(1)) { "percentual do ajuste antigo deve ficar nulo" }
        assert(cursor.getDouble(2) == 5500.0) { "novoSalario deve ser preservado" }
        cursor.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate74To75() {
        helper.createDatabase(TEST_DB, 74).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 75, true, MIGRATION_74_75)
        val c = db.query("SELECT COUNT(*) FROM periodos_aquisitivos")
        c.moveToFirst()
        assert(c.getInt(0) == 0) { "periodos_aquisitivos deveria começar vazia" }
        c.close()
        db.close()
    }

    @Test
    fun migrate75To76() {
        helper.createDatabase(TEST_DB, 75).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 76, true, MIGRATION_75_76)
        val c = db.query("SELECT COUNT(*) FROM documentos_ferias")
        c.moveToFirst()
        assert(c.getInt(0) == 0) { "documentos_ferias deveria começar vazia" }
        c.close()
        db.close()
    }

    private fun androidx.sqlite.db.SupportSQLiteDatabase.tableColumns(table: String): Set<String> {
        val cursor = query("PRAGMA table_info(`$table`)")
        val cols = mutableSetOf<String>()
        val nameIndex = cursor.getColumnIndexOrThrow("name")
        while (cursor.moveToNext()) cols.add(cursor.getString(nameIndex))
        cursor.close()
        return cols
    }

    private fun androidx.sqlite.db.SupportSQLiteDatabase.tableColumnDefault(
        table: String,
        column: String
    ): String? {
        val cursor = query("PRAGMA table_info(`$table`)")
        val nameIndex = cursor.getColumnIndexOrThrow("name")
        val defaultIndex = cursor.getColumnIndexOrThrow("dflt_value")
        while (cursor.moveToNext()) {
            if (cursor.getString(nameIndex) == column) {
                val defaultValue = cursor.getString(defaultIndex)
                cursor.close()
                return defaultValue
            }
        }
        cursor.close()
        return null
    }
}
