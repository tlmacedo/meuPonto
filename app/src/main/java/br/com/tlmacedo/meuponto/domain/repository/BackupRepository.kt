package br.com.tlmacedo.meuponto.domain.repository

import java.io.InputStream
import java.io.OutputStream

/**
 * Interface para operações de backup e restauração.
 *
 * Observação:
 * - exportarBanco/importarBanco mantêm o nome por compatibilidade com o restante do app,
 *   mas agora representam o backup completo do aplicativo em ZIP.
 * - o ZIP completo inclui banco, imagens/logos e DataStores restauráveis.
 */
interface BackupRepository {
    /**
     * Exporta o backup completo atual para o stream fornecido.
     * @param outputStream Stream de destino (ex: SAF)
     */
    suspend fun exportarBanco(outputStream: OutputStream): Result<Unit>

    /**
     * Exporta apenas as imagens/logos como ZIP para o stream fornecido.
     * Mantido por compatibilidade com fluxos legados.
     */
    suspend fun exportarImagens(outputStream: OutputStream): Result<Int>

    /**
     * Importa o backup completo a partir do stream fornecido.
     * Também aceita, por compatibilidade, um backup antigo em .db puro.
     */
    suspend fun importarBanco(inputStream: InputStream): Result<Unit>

    /**
     * Importa apenas imagens/logos a partir de um ZIP.
     * Mantido por compatibilidade com fluxos legados.
     */
    suspend fun importarImagens(inputStream: InputStream): Result<Int>

    /**
     * Realiza backup local completo em pasta padronizada.
     */
    suspend fun realizarBackupLocal(): Result<Unit>

    /**
     * Retorna o timestamp do último backup local encontrado.
     */
    suspend fun obterDataUltimoBackupLocal(): Long?

    /**
     * Retorna a lista de backups locais disponíveis.
     */
    suspend fun obterBackupsLocais(): List<LocalBackupFile>

    /**
     * Exclui um arquivo de backup local específico.
     */
    suspend fun excluirBackupLocal(nomeArquivo: String): Result<Unit>

    /**
     * Exclui todos os arquivos de backup local da pasta do emprego ativo.
     */
    suspend fun excluirTodosBackupsLocais(): Result<Unit>

    /**
     * Restaura o app a partir de um backup local específico.
     */
    suspend fun restaurarBackupLocal(nomeArquivo: String): Result<Unit>
}

data class LocalBackupFile(
    val nome: String,
    val caminho: String,
    val tamanho: Long,
    val dataCriacao: Long
)
