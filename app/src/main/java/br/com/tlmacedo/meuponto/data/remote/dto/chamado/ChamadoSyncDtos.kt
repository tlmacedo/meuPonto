// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/remote/dto/chamado/ChamadoSyncDtos.kt
package br.com.tlmacedo.meuponto.data.remote.dto.chamado

import com.google.gson.JsonObject

// DTOs do protocolo de sincronização com o MeuPontoChamados-Backend
// (contratos da Fase 7: JWT de device + sync incremental + bootstrap).

data class RegistrarDispositivoSyncRequest(
    val codigoDispositivo: String,
    val apelido: String? = null,
    val modelo: String? = null,
    val androidVersao: String? = null,
    val appVersao: String? = null,
    val appBuild: Int? = null,
)

data class DispositivoTokensDto(
    val accessToken: String,
    val accessTokenExpiraEm: String?,
    val refreshToken: String,
    val refreshTokenExpiraEm: String?,
)

data class RegistrarDispositivoSyncResponse(
    val id: String,
    val codigoDispositivo: String,
    val mensagem: String?,
    val tokens: DispositivoTokensDto?,
)

data class RefreshTokenSyncRequest(
    val dispositivoId: String,
    val refreshToken: String,
)

data class AppInfoSyncDto(
    val versao: String? = null,
    val build: Int? = null,
)

data class DispositivoInfoSyncDto(
    val idLocal: String,
    val modelo: String? = null,
    val android: String? = null,
)

data class CriarChamadoSyncRequest(
    val codigoLocal: String,
    val protocoloVersao: Int = 3,
    val titulo: String,
    val descricao: String,
    val categoria: String,
    val prioridade: String,
    val app: AppInfoSyncDto? = null,
    val dispositivo: DispositivoInfoSyncDto,
    val diagnostico: JsonObject? = null,
    /** Status atual no aparelho — o backend usa na criação e promove no reenvio idempotente. */
    val statusLocal: String? = null,
    /** Criação real no aparelho (ISO instant) — vira o criado_em oficial no backend. */
    val criadoEmLocal: String? = null,
)

data class CriarChamadoSyncResponse(
    val id: String,
    val codigoPublico: String,
    val status: String,
    val mensagem: String?,
    val jaExistia: Boolean = false,
)

data class SyncEventoDto(
    val id: Long,
    val chamadoId: String,
    val codigoPublico: String,
    val codigoLocal: String? = null,
    val tipo: String,
    val payload: JsonObject?,
    val criadoEm: String,
) {
    companion object {
        const val TIPO_STATUS_ALTERADO = "STATUS_ALTERADO"
        const val TIPO_RESPOSTA_CRIADA = "RESPOSTA_CRIADA"
        const val TIPO_ANALISE_ATUALIZADA = "ANALISE_ATUALIZADA"
    }
}

data class SyncResponseDto(
    val eventos: List<SyncEventoDto>,
    val proximoCursor: Long,
    val temMais: Boolean,
    val serverTime: String?,
    val resyncNecessario: Boolean = false,
)

data class BootstrapItemDto(
    val codigoLocal: String,
    val titulo: String,
    val descricao: String,
    val categoria: String,
    val prioridade: String,
    val protocoloVersao: Int = 3,
    val statusLocal: String? = null,
    val criadoEmLocal: String? = null,
    val app: AppInfoSyncDto? = null,
    val diagnostico: JsonObject? = null,
)

data class BootstrapSyncRequest(
    val itens: List<BootstrapItemDto>,
)

data class BootstrapResultadoDto(
    val codigoLocal: String,
    val acao: String,
    val id: String?,
    val codigoPublico: String?,
    val status: String?,
    val mensagem: String?,
) {
    companion object {
        const val ACAO_CRIADO = "CRIADO"
        const val ACAO_VINCULADO = "VINCULADO"
        const val ACAO_ERRO = "ERRO"
    }
}

data class BootstrapSyncResponse(
    val resultados: List<BootstrapResultadoDto>,
    val cursorAtual: Long,
)

data class ReabrirChamadoSyncRequest(
    val motivo: String? = null,
)

data class VersaoInstaladaChamadoRequest(
    val appVersionName: String,
    val appBuild: Int,
)

data class VersaoInstaladaChamadoResponse(
    val id: String,
    val codigoPublico: String,
    val status: String,
    val appBuild: Int,
    val fixedInVersionCode: Int,
    val transicaoRealizada: Boolean,
    val mensagem: String,
)

data class CancelarChamadoRequest(
    val motivo: String? = null,
)

data class CancelarChamadoResponse(
    val id: String,
    val codigoPublico: String,
    val status: String,
    val mensagem: String,
)

data class MensagemUsuarioSyncRequest(
    val texto: String,
)

data class MensagemUsuarioSyncResponse(
    val id: String,
    val chamadoId: String,
    val codigoPublico: String,
    val status: String,
    val mensagem: String?,
)

data class ReabrirChamadoSyncResponse(
    val id: String,
    val codigoPublico: String,
    val status: String,
    val mensagem: String?,
)

data class ChamadoManifestoAnexoRemotoDto(
    val id: String? = null,
    val nomeNormalizado: String,
    val mimeTypeNormalizado: String,
    val tamanhoBytes: Long,
    val checksumSha256: String,
    val origem: String? = null,
)

data class ChamadoEventoRemotoDto(
    val id: String,
    val tipo: String,
    val atorTipo: String,
    val descricao: String,
    val criadoEm: String,
)

data class ChamadoAnexoRemotoDto(
    val id: String,
    val chamadoId: String,
    val nomeOriginal: String,
    val contentType: String,
    val tamanhoBytes: Long,
    val checksumSha256: String? = null,
    val origem: String,
    val criadoPorTipo: String,
    val criadoEm: String,
)

/**
 * Métricas de andamento do ponto de vista do usuário (CHM-20260721-15B78882).
 * Campos além de `tempoAbertoSegundos` são nulos quando o marco
 * correspondente ainda não ocorreu.
 */
data class ChamadoMetricasRemotoDto(
    val tempoAbertoSegundos: Long = 0,
    val tempoPrimeiraRespostaSegundos: Long? = null,
    val tempoResolucaoSegundos: Long? = null,
    val tempoParaVersaoSegundos: Long? = null,
    val tempoParaFecharSegundos: Long? = null,
)

data class ChamadoRemotoDetalheDto(
    val id: String,
    val codigoPublico: String,
    val codigoLocal: String?,
    val titulo: String?,
    val status: String,
    val criadoEm: String?,
    val recebidoEm: String? = null,
    val atualizadoEm: String?,
    val diagnostico: JsonObject? = null,
    /** Análise técnica completa da equipe (JSON opaco; armazenar sem exibir). */
    val analiseTecnica: JsonObject? = null,
    val analiseAtualizadaEm: String? = null,
    val totalAnexos: Int = 0,
    val hashConteudo: String? = null,
    val versaoIntegridade: Int? = null,
    val estadoIntegridade: String? = null,
    val hashPacoteMobile: String? = null,
    val hashDiagnostico: String? = null,
    val hashEstadoRemoto: String? = null,
    val sequenciaRemota: Long? = null,
    val totalAnexosUsuario: Int? = null,
    val manifestoAnexosUsuario: List<ChamadoManifestoAnexoRemotoDto> = emptyList(),
    val metricas: ChamadoMetricasRemotoDto? = null,
    val eventos: List<ChamadoEventoRemotoDto> = emptyList(),
    val respostas: List<ChamadoRespostaRemotaDto> = emptyList(),
    val anexos: List<ChamadoAnexoRemotoDto> = emptyList(),
)

data class ChamadoRespostaRemotaDto(
    val id: String,
    val chamadoId: String,
    val titulo: String?,
    val mensagem: String,
    val statusResultante: String?,
    val visivelMobile: Boolean,
    val criadoPorTipo: String?,
    val criadoEm: String?,
    val fixedInVersionName: String? = null,
    val fixedInVersionCode: Int? = null,
)

data class ItensEnvelopeDto<T>(
    val itens: List<T>,
)

data class CriarValidacaoSyncRequest(
    val resolvido: Boolean,
    val comentario: String? = null,
)

data class CriarValidacaoSyncResponse(
    val id: String,
    val chamadoId: String,
    val codigoPublico: String,
    val resolvido: Boolean,
    val statusChamado: String,
    val mensagem: String?,
)
