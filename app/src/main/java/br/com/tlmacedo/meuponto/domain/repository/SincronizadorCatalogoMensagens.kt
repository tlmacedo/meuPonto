// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/SincronizadorCatalogoMensagens.kt
package br.com.tlmacedo.meuponto.domain.repository

enum class ResultadoSincronizacao { DESATIVADO, FRESCO, ATUALIZADO, NAO_MODIFICADO, FALHA }

interface SincronizadorCatalogoMensagens {
    /**
     * Atualiza o cache do catálogo remoto. Nunca lança: falhas viram [ResultadoSincronizacao.FALHA]
     * e só vão para o log. Sem [forcar], respeita o cache com menos de 6 horas.
     */
    suspend fun sincronizar(forcar: Boolean = false): ResultadoSincronizacao
}
