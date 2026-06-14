// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/chamado/RespostaChamado.kt
package br.com.tlmacedo.meuponto.domain.model.chamado

import java.time.LocalDateTime

/**
 * Representa uma resposta validada e parseada recebida da equipe de suporte via ZIP.
 * É o resultado intermediário entre o parsing do arquivo e a aplicação no banco de dados —
 * exibido ao usuário para confirmação antes de ser aplicado.
 */
data class RespostaChamado(
    val identificador: String,
    val sequencia: Int,
    val supportRevision: Int? = null,

    /**
     * Indica que a resposta veio do envelope V2.
     *
     * No protocolo V2 o aplicativo desktop pode não devolver o tokenSync.
     * Nesse caso, a autenticidade é validada pelo envelope, hashes,
     * identificador do chamado e revisão anti-replay.
     */
    val protocoloV2: Boolean = false,
    val tokenSync: String,
    val novoStatus: StatusChamado,
    val supportStatus: String, // Status original vindo do suporte
    val mensagem: String,
    val tituloMensagemUsuario: String? = null,
    val proximaAcao: String? = null,
    val resumoAnalise: String? = null,
    val causaRaiz: String? = null,
    val comentarios: List<String>,
    val solicitacoes: List<String>,
    val respondidoPor: String,
    val processadoEm: LocalDateTime,
    val solucaoDisponivelVersionName: String? = null,
    val solucaoDisponivelVersionCode: Int? = null,
    val documentoHumano: String? = null,
    /**
     * Nome do usuário extraído do manifest de retorno, usado para verificar
     * se o arquivo pertence ao usuário correto neste dispositivo.
     * Pode ser null se o manifesto antigo não incluía esse campo.
     */
    val usuarioNomeManifest: String? = null
)
