package br.com.tlmacedo.meuponto.data.local.database.migration

import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/** Canoniza aliases históricos sem alterar qualquer outro dado do chamado. */
object ChamadoStatusLegacyNormalizer {

    fun normalize(database: SupportSQLiteDatabase) {
        STATEMENTS.forEach(database::execSQL)
    }

    /**
     * Usado no staging de backups, que também pode conter bancos anteriores à
     * criação do histórico. As tabelas são verificadas antes da atualização.
     */
    fun normalize(database: SQLiteDatabase) {
        database.beginTransaction()
        try {
            if (database.hasTable("chamados")) {
                database.execSQL(UPDATE_CHAMADOS)
            }
            if (database.hasTable("historico_chamados")) {
                database.execSQL(UPDATE_HISTORICO)
            }
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    private fun SQLiteDatabase.hasTable(name: String): Boolean = rawQuery(
        "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ? LIMIT 1",
        arrayOf(name),
    ).use { it.moveToFirst() }

    private const val STATUS_CASE = """
        CASE UPPER(TRIM(%s))
            WHEN 'FECHADO' THEN 'RESOLVIDO'
            WHEN 'SOLUCAO_INSTALADA_AGUARDANDO_TESTE' THEN 'AGUARDANDO_VALIDACAO_USUARIO'
            WHEN 'AGUARDANDO_VALIDACAO' THEN 'AGUARDANDO_VALIDACAO_USUARIO'
            WHEN 'CORRIGIDO_AGUARDANDO_RELEASE' THEN 'RESOLVIDO_AGUARDANDO_VERSAO'
            WHEN 'RESOLVIDO_AGUARDANDO_PUBLICACAO_VERSAO' THEN 'RESOLVIDO_AGUARDANDO_VERSAO'
            WHEN 'RETORNO_DISPONIVEL' THEN 'RESOLVIDO_AGUARDANDO_VERSAO'
            WHEN 'RECEBIDO' THEN 'ENVIADO_PARA_EQUIPE'
            WHEN 'EM_TRIAGEM' THEN 'ENVIADO_PARA_EQUIPE'
            ELSE %s
        END
    """

    private val UPDATE_CHAMADOS = """
        UPDATE chamados
        SET status = ${STATUS_CASE.format("status", "status")}
        WHERE UPPER(TRIM(status)) IN (
            'FECHADO',
            'SOLUCAO_INSTALADA_AGUARDANDO_TESTE',
            'AGUARDANDO_VALIDACAO',
            'CORRIGIDO_AGUARDANDO_RELEASE',
            'RESOLVIDO_AGUARDANDO_PUBLICACAO_VERSAO',
            'RETORNO_DISPONIVEL',
            'RECEBIDO',
            'EM_TRIAGEM'
        )
    """.trimIndent()

    private val UPDATE_HISTORICO = """
        UPDATE historico_chamados
        SET statusAnterior = ${STATUS_CASE.format("statusAnterior", "statusAnterior")},
            statusNovo = ${STATUS_CASE.format("statusNovo", "statusNovo")}
        WHERE UPPER(TRIM(COALESCE(statusAnterior, ''))) IN (
            'FECHADO',
            'SOLUCAO_INSTALADA_AGUARDANDO_TESTE',
            'AGUARDANDO_VALIDACAO',
            'CORRIGIDO_AGUARDANDO_RELEASE',
            'RESOLVIDO_AGUARDANDO_PUBLICACAO_VERSAO',
            'RETORNO_DISPONIVEL',
            'RECEBIDO',
            'EM_TRIAGEM'
        ) OR UPPER(TRIM(statusNovo)) IN (
            'FECHADO',
            'SOLUCAO_INSTALADA_AGUARDANDO_TESTE',
            'AGUARDANDO_VALIDACAO',
            'CORRIGIDO_AGUARDANDO_RELEASE',
            'RESOLVIDO_AGUARDANDO_PUBLICACAO_VERSAO',
            'RETORNO_DISPONIVEL',
            'RECEBIDO',
            'EM_TRIAGEM'
        )
    """.trimIndent()

    private val STATEMENTS = listOf(UPDATE_CHAMADOS, UPDATE_HISTORICO)
}
