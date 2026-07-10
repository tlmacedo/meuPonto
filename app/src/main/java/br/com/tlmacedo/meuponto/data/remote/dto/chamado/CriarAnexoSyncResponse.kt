package br.com.tlmacedo.meuponto.data.remote.dto.chamado

data class CriarAnexoSyncResponse(
    val id: String,
    val chamadoId: String,
    val codigoPublico: String,
    val nomeOriginal: String,
    val contentType: String,
    val tamanhoBytes: Long,
    val mensagem: String,
)
