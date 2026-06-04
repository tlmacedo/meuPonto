// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/chamado/ChamadoSyncManifest.kt
package br.com.tlmacedo.meuponto.domain.model.chamado

/**
 * Representa o conteúdo do arquivo manifest.json embutido nos ZIPs de saída
 * (usuário → equipe de suporte).
 */
data class ManifestSaida(
    val versao: Int = VERSAO_PROTOCOLO,
    val tipo: String = TIPO_CHAMADO_USUARIO,
    val identificador: String,
    val sequencia: Int,
    val tokenSync: String,
    val usuarioEmailHash: String,
    val criadoEm: String,
    val appVersion: String,
    val appVersionCode: Int
)

/**
 * Representa o conteúdo do arquivo manifest.json nos ZIPs de entrada
 * (equipe de suporte → usuário). Todos os campos são nullable para tolerância
 * a versões futuras do protocolo.
 */
data class ManifestEntrada(
    val versao: Int? = null,
    val tipo: String? = null,
    val identificador: String? = null,
    val sequencia: Int? = null,
    val tokenSync: String? = null,
    val novoStatus: String? = null,
    val mensagem: String? = null,
    val comentarios: List<String>? = null,
    val solicitacoes: List<String>? = null,
    val respondidoPor: String? = null,
    val processadoEm: String? = null,
    val solucaoDisponivelVersionName: String? = null,
    val solucaoDisponivelVersionCode: Int? = null,
    /** Nome do usuário que abriu o chamado, incluído pelo suporte para validação. */
    val usuarioNome: String? = null
)

const val VERSAO_PROTOCOLO = 2
const val VERSAO_MAX_SUPORTADA = 2

const val TIPO_CHAMADO_USUARIO = "CHAMADO_USUARIO"
const val TIPO_CHAMADO_RESPOSTA_USUARIO = "CHAMADO_RESPOSTA_USUARIO"
const val TIPO_RESPOSTA_SUPORTE = "RESPOSTA_SUPORTE"
