package br.com.tlmacedo.meuponto.domain.usecase.backup

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import javax.inject.Inject

/**
 * Calcula uma "impressão digital" (SHA-256) do conteúdo que o backup guarda.
 *
 * O backup exporta o arquivo do banco inteiro, mas nem tudo nele é dado do
 * usuário: chamados baixados, logs de auditoria, caches e filas de sincronização
 * mudam sozinhos em segundo plano e não justificam um novo backup. Por isso o
 * hash cobre só as tabelas de [TABELAS_INCLUIDAS] (ignorando as colunas de
 * [COLUNAS_IGNORADAS]). Como lê o conteúdo das linhas, detecta inclusão, edição
 * e exclusão sem depender de colunas de data de atualização.
 *
 * Toda tabela do Room precisa estar em exatamente uma das duas listas; um teste
 * falha quando surge tabela nova sem classificação.
 */
class ImpressaoDigitalDadosBackup internal constructor(
    private val abrirBanco: () -> SupportSQLiteDatabase,
    private val colunasIgnoradas: Map<String, Set<String>>,
    private val tabelas: List<String>
) {

    @Inject
    constructor(database: MeuPontoDatabase) : this(
        abrirBanco = { database.openHelper.readableDatabase },
        colunasIgnoradas = COLUNAS_IGNORADAS,
        tabelas = TABELAS_INCLUIDAS
    )

    /** Hash hexadecimal do conteúdo atual das tabelas relevantes. */
    suspend fun calcular(): String = withContext(Dispatchers.IO) {
        val banco = abrirBanco()
        val digest = MessageDigest.getInstance("SHA-256")
        // Uma leitura consistente: as tabelas são lidas dentro de uma só transação de leitura.
        banco.beginTransactionNonExclusive()
        try {
            tabelas.forEach { tabela -> incluirTabela(banco, digest, tabela) }
        } finally {
            banco.endTransaction()
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun incluirTabela(banco: SupportSQLiteDatabase, digest: MessageDigest, tabela: String) {
        digest.atualizar("#T:$tabela")
        banco.query("SELECT * FROM `$tabela` ORDER BY rowid").use { cursor ->
            val ignoradas = colunasIgnoradas[tabela].orEmpty()
            val colunas = (0 until cursor.columnCount).filter { cursor.getColumnName(it) !in ignoradas }
            digest.atualizar("#C:" + colunas.joinToString(",") { cursor.getColumnName(it) })
            while (cursor.moveToNext()) {
                digest.atualizar("#R")
                colunas.forEach { digest.atualizarCampo(cursor, it) }
            }
        }
    }

    /** Cada campo leva o tipo e o tamanho, para que a fronteira entre campos não gere colisões. */
    private fun MessageDigest.atualizarCampo(cursor: Cursor, indice: Int) {
        when (cursor.getType(indice)) {
            Cursor.FIELD_TYPE_NULL -> atualizar("N")
            Cursor.FIELD_TYPE_INTEGER -> atualizar("I${cursor.getLong(indice)}")
            Cursor.FIELD_TYPE_FLOAT -> atualizar("F${cursor.getDouble(indice)}")
            Cursor.FIELD_TYPE_STRING -> cursor.getString(indice).let { atualizar("S${it.length}:$it") }
            Cursor.FIELD_TYPE_BLOB -> cursor.getBlob(indice).let {
                atualizar("B${it.size}:")
                update(it)
            }
        }
    }

    private fun MessageDigest.atualizar(texto: String) {
        update(texto.toByteArray(Charsets.UTF_8))
        update(0)
    }

    companion object {
        /**
         * Tabelas cujo conteúdo é dado do usuário e vai no backup: pontos, ausências,
         * ajustes de saldo, fechamentos, eventos de banco de horas, férias (configuração
         * e períodos aquisitivos), cargos e ajustes salariais, jornada/horários,
         * empregos, configurações (emprego, notificações, pontes), feriados, marcadores,
         * fotos de comprovante e usuário.
         */
        val TABELAS_INCLUIDAS: List<String> = listOf(
            "ajustes_salariais",
            "ajustes_saldo",
            "ausencias",
            "configuracao_ferias",
            "configuracao_pontes_ano",
            "configuracoes_emprego",
            "configuracoes_notificacao_emprego",
            "empregos",
            "evento_banco_horas",
            "fechamentos_periodo",
            "feriados",
            "fotos_comprovante",
            "historico_cargos",
            "horarios_dia_semana",
            "marcadores",
            "periodos_aquisitivos",
            "pontos",
            "usuarios",
            "versoes_jornada"
        )

        /**
         * Tabelas que mudam sozinhas em segundo plano ou são só registro/cache:
         * não contam como "alteração" para o backup automático.
         */
        val TABELAS_EXCLUIDAS: List<String> = listOf(
            "audit_logs",
            "chamado_sync_outbox",
            "chamados",
            "cloud_sync_queue",
            "foto_cloud_sync",
            "geocodificacao_cache",
            "historico_chamados",
            "itens_log_importacao",
            "log_importacoes"
        )

        /**
         * Colunas de tabelas relevantes que só guardam estado de sincronização com a
         * nuvem (mudam durante o próprio backup, não são dado do usuário).
         */
        val COLUNAS_IGNORADAS: Map<String, Set<String>> = mapOf(
            "fotos_comprovante" to setOf("sincronizadoNuvem", "sincronizadoEm", "cloudFileId")
        )
    }
}
