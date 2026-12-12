package br.com.tlmacedo.meuponto.domain.usecase.backup

import android.content.Context
import android.database.Cursor
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.Preferences
import dagger.hilt.android.qualifiers.ApplicationContext
import okio.buffer
import okio.sink
import okio.source
import java.io.File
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
    private val tabelas: List<String>,
    private val diretorioDataStore: () -> File?
) {

    @Inject
    constructor(database: MeuPontoDatabase, @ApplicationContext context: Context) : this(
        abrirBanco = { database.openHelper.readableDatabase },
        colunasIgnoradas = COLUNAS_IGNORADAS,
        tabelas = TABELAS_INCLUIDAS,
        diretorioDataStore = { File(context.filesDir, "datastore") }
    )

    /**
     * Hash hexadecimal do conteúdo atual das tabelas relevantes.
     *
     * @param incluirDataStores inclui as preferências (arquivos de `filesDir/datastore`), que só o
     * backup LOCAL guarda; a nuvem leva apenas o `.db`. Veja [DATASTORES_INCLUIDOS].
     */
    suspend fun calcular(incluirDataStores: Boolean = false): String = withContext(Dispatchers.IO) {
        val banco = abrirBanco()
        val digest = MessageDigest.getInstance("SHA-256")
        // Leitura consistente das tabelas numa transação somente leitura (DEFERRED): não pega o
        // lock de escrita, ao contrário de beginTransactionNonExclusive (BEGIN IMMEDIATE).
        banco.beginTransactionReadOnly()
        try {
            tabelas.forEach { tabela -> incluirTabela(banco, digest, tabela) }
        } finally {
            banco.endTransaction()
        }
        if (incluirDataStores) incluirDataStores(digest)
        digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun incluirDataStores(digest: MessageDigest) {
        val dir = diretorioDataStore() ?: return
        val arquivos = dir.listFiles { f -> f.isFile && f.name.endsWith(EXTENSAO_DATASTORE) }
            ?.sortedBy { it.name }
            .orEmpty()
        arquivos.forEach { arquivo ->
            val nome = arquivo.name.removeSuffix(EXTENSAO_DATASTORE)
            // Lista branca: o que não está classificado como incluído (ex.: arquivos do Glance) fica de fora.
            if (nome !in DATASTORES_INCLUIDOS) return@forEach
            val prefs = lerPreferencias(arquivo) ?: return@forEach
            val entradas = prefs.asMap().entries
                .filterNot { chaveDeControle(it.key.name) }
                .sortedBy { it.key.name }
            if (entradas.isEmpty()) return@forEach
            digest.atualizar("#D:$nome")
            entradas.forEach { (chave, valor) ->
                val texto = if (valor is Set<*>) valor.map { it.toString() }.sorted().toString() else valor.toString()
                digest.atualizar("${chave.name}=${valor.javaClass.simpleName}:${texto.length}:$texto")
            }
        }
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
        private const val EXTENSAO_DATASTORE = ".preferences_pb"

        /**
         * Arquivos de `filesDir/datastore` (sem extensão) cujo conteúdo é configuração do usuário
         * e vai no backup LOCAL: preferências globais, preferências do app (tema, emprego ativo,
         * notificações, biometria...), preferências antigas e padrão de widget. Chaves de controle
         * do próprio backup saem por [chaveDeControle].
         */
        val DATASTORES_INCLUIDOS: Set<String> = setOf(
            "meuponto_preferencias_globais",
            "meu_ponto_preferences",
            "meuponto_preferences",
            "widget_config_padrao"
        )

        /**
         * DataStores que mudam sozinhos em segundo plano ou são só controle: agenda diária de
         * notificações (escrita pelos workers de lembrete), checagem de atualização do app,
         * flags de migração e estado de assinatura (sincronizado com a loja).
         */
        val DATASTORES_EXCLUIDOS: Set<String> = setOf(
            "notificacoes_dia_preferences",
            "meuponto_app_update",
            "migracoes",
            "assinatura_prefs",
            "assinatura_test_override_prefs"
        )

        /** Estado de cada instância de widget (Glance), reescrito pelo WidgetUpdateWorker. */
        val PREFIXOS_DATASTORES_EXCLUIDOS: List<String> = listOf("appWidget-")

        /** Chaves de preferências escritas pelo próprio backup/workers (denylist exata). */
        val CHAVES_CONTROLE_EXATAS: Set<String> = setOf(
            "google_drive_hash_folder_id",   // gravada durante o upload para o Drive
            "pending_import_result"          // resultado transitório de importação
        )

        /**
         * Prefixos de chaves de controle: último backup por destino, impressão digital, "em dia"
         * e as marcas diárias de alerta (`data_alerta_*`, escritas pelos workers de alerta).
         */
        val PREFIXOS_CHAVES_CONTROLE: List<String> = listOf(
            "ultimo_backup",
            "backup_impressao_digital_",
            "backup_local_em_dia_em",
            "backup_nuvem_em_dia_em",
            "data_alerta_"
        )

        /** Se a chave é de controle (fora da impressão do DataStore). */
        fun chaveDeControle(nome: String): Boolean =
            nome in CHAVES_CONTROLE_EXATAS || PREFIXOS_CHAVES_CONTROLE.any { nome.startsWith(it) }

        /** Chaves que guardam referências de backup e são descartadas ao restaurar um arquivo de DataStore. */
        private fun chaveDeReferencia(nome: String): Boolean =
            nome.startsWith("backup_impressao_digital_") || nome == "backup_local_em_dia_em" || nome == "backup_nuvem_em_dia_em"

        /** Lê um arquivo `.preferences_pb`; null se ilegível (usado no cálculo do hash). */
        private fun lerPreferencias(arquivo: File): Preferences? = try {
            lerPreferenciasOuFalhar(arquivo)
        } catch (e: Exception) {
            null
        }

        private fun lerPreferenciasOuFalhar(arquivo: File): Preferences =
            arquivo.source().buffer().use { kotlinx.coroutines.runBlocking { PreferencesSerializer.readFrom(it) } }

        /**
         * Remove, de um arquivo de preferências globais restaurado (ainda em área temporária),
         * as impressões digitais e confirmações "em dia" vindas do backup. Sem efeito se ilegível.
         */
        fun removerReferenciasDeBackupDoArquivo(arquivo: File) {
            if (!arquivo.exists()) return
            // Arquivo ilegível lança: quem chama decide; nada é gravado nesse caso.
            val prefs = lerPreferenciasOuFalhar(arquivo)
            val alvo = prefs.asMap().keys.filter { chaveDeReferencia(it.name) }
            if (alvo.isEmpty()) return
            val mutavel = prefs.toMutablePreferences()
            alvo.forEach { mutavel.remove(it) }
            // Gravação atômica: .tmp no mesmo diretório e renomeia por cima, nunca deixa arquivo truncado.
            val temporario = File(arquivo.parentFile, arquivo.name + ".tmp")
            try {
                temporario.sink().buffer().use { kotlinx.coroutines.runBlocking { PreferencesSerializer.writeTo(mutavel, it) } }
                java.nio.file.Files.move(
                    temporario.toPath(), arquivo.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE
                )
            } finally {
                temporario.delete()
            }
        }

        /**
         * Tabelas cujo conteúdo é dado do usuário e vai no backup: pontos, ausências,
         * ajustes de saldo, fechamentos, eventos de banco de horas, férias (configuração
         * e períodos aquisitivos, além dos documentos de férias), justificativas de dia sem ponto, cargos e ajustes salariais, jornada/horários,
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
            "documentos_ferias",
            "conciliacao_movimento",
            "empregos",
            "evento_banco_horas",
            "fechamentos_periodo",
            "extrato_oficial_evento",
            "feriados",
            "fotos_comprovante",
            "historico_cargos",
            "horarios_dia_semana",
            "justificativas_dia",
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
            // atualizadoEm também: marcarComoSincronizado o reescreve durante o próprio backup.
            "fotos_comprovante" to setOf("sincronizadoNuvem", "sincronizadoEm", "cloudFileId", "atualizadoEm")
        )
    }
}
