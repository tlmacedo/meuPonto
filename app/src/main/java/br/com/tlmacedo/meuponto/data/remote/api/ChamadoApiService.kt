// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/remote/api/ChamadoApiService.kt
package br.com.tlmacedo.meuponto.data.remote.api

import br.com.tlmacedo.meuponto.data.remote.dto.chamado.BootstrapSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.BootstrapSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CancelarChamadoRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CancelarChamadoResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoRemotoDetalheDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoRespostaRemotaDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarAnexoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarChamadoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarChamadoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarValidacaoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarValidacaoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.DispositivoTokensDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ItensEnvelopeDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ReabrirChamadoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ReabrirChamadoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.RefreshTokenSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.RegistrarDispositivoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.RegistrarDispositivoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.SyncResponseDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.VersaoInstaladaChamadoRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.VersaoInstaladaChamadoResponse
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contrato REST do MeuPontoChamados-Backend (rotas /api/v1/mobile).
 * Autenticação: JWT de device injetado pelo interceptor do NetworkModule;
 * registrar/refresh são as únicas rotas públicas.
 */
interface ChamadoApiService {

    @POST("api/v1/mobile/dispositivos/registrar")
    suspend fun registrarDispositivo(
        @Body request: RegistrarDispositivoSyncRequest
    ): Response<RegistrarDispositivoSyncResponse>

    @POST("api/v1/mobile/auth/refresh")
    suspend fun refreshToken(
        @Body request: RefreshTokenSyncRequest
    ): Response<DispositivoTokensDto>

    // Sem Idempotency-Key: a idempotência da criação é o codigoLocal — o
    // backend deduplica pelo índice único e devolve o registro existente.
    @POST("api/v1/mobile/chamados")
    suspend fun criarChamado(
        @Body request: CriarChamadoSyncRequest
    ): Response<CriarChamadoSyncResponse>

    @GET("api/v1/mobile/chamados/{id}")
    suspend fun buscarChamado(
        @Path("id") remoteId: String
    ): Response<ChamadoRemotoDetalheDto>

    @POST("api/v1/mobile/chamados/{id}/sincronizar")
    suspend fun sincronizarChamado(
        @Path("id") remoteId: String,
    ): Response<ChamadoRemotoDetalheDto>

    @GET("api/v1/mobile/chamados/{id}/respostas")
    suspend fun listarRespostas(
        @Path("id") remoteId: String
    ): Response<ItensEnvelopeDto<ChamadoRespostaRemotaDto>>

    @GET("api/v1/mobile/chamados/{id}/anexos/{anexoId}")
    suspend fun baixarAnexo(
        @Path("id") remoteId: String,
        @Path("anexoId") anexoId: String,
    ): Response<ResponseBody>

    @POST("api/v1/mobile/chamados/{id}/validacao")
    suspend fun criarValidacao(
        @Path("id") remoteId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CriarValidacaoSyncRequest
    ): Response<CriarValidacaoSyncResponse>

    @POST("api/v1/mobile/chamados/{id}/mensagens")
    suspend fun enviarMensagem(
        @Path("id") remoteId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: br.com.tlmacedo.meuponto.data.remote.dto.chamado.MensagemUsuarioSyncRequest
    ): Response<br.com.tlmacedo.meuponto.data.remote.dto.chamado.MensagemUsuarioSyncResponse>

    @POST("api/v1/mobile/chamados/{id}/reabrir")
    suspend fun reabrirChamado(
        @Path("id") remoteId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: ReabrirChamadoSyncRequest
    ): Response<ReabrirChamadoSyncResponse>

    @POST("api/v1/mobile/chamados/{id}/versao-instalada")
    suspend fun informarVersaoInstalada(
        @Path("id") remoteId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: VersaoInstaladaChamadoRequest,
    ): Response<VersaoInstaladaChamadoResponse>

    @POST("api/v1/mobile/chamados/{id}/cancelar")
    suspend fun cancelarChamado(
        @Path("id") remoteId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CancelarChamadoRequest,
    ): Response<CancelarChamadoResponse>

    @Multipart
    @POST("api/v1/mobile/chamados/{id}/anexos/multipart")
    suspend fun enviarAnexoMultipart(
        @Path("id") remoteId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Part arquivo: MultipartBody.Part
    ): Response<CriarAnexoSyncResponse>

    @GET("api/v1/mobile/sync")
    suspend fun sync(
        @Query("cursor") cursor: Long,
        @Query("limit") limit: Int = 50
    ): Response<SyncResponseDto>

    @POST("api/v1/mobile/chamados/bootstrap")
    suspend fun bootstrap(
        @Body request: BootstrapSyncRequest
    ): Response<BootstrapSyncResponse>
}
