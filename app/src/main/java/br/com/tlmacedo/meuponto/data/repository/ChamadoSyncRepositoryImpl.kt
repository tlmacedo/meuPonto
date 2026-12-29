// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/ChamadoSyncRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import android.os.Build
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoSyncOutboxDao
import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoSyncOutboxEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoApiService
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.AppInfoSyncDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.BootstrapItemDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.BootstrapResultadoDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.BootstrapSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CancelarChamadoRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoAnexoOutboxPayload
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoDiagnosticoSegurancaDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoDiagnosticoUsuarioDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoRemotoDetalheDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarChamadoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarValidacaoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarValidacaoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.DispositivoInfoSyncDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.MensagemUsuarioSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ReabrirChamadoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.RegistrarDispositivoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.SyncEventoDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.VersaoInstaladaChamadoRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.construirDiagnosticoChamado
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.toJsonObject
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoDeviceInfoCollector
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoIntegridadeV2
import br.com.tlmacedo.meuponto.data.service.chamado.EstadoIntegridadeLocal
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncEventoAplicado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.util.ChamadoStatusParser
import br.com.tlmacedo.meuponto.util.ChamadoStatusSyncMapper
import br.com.tlmacedo.meuponto.util.logging.AppLogCollector
import br.com.tlmacedo.meuponto.util.security.ChamadoSyncHasher
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Response
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChamadoSyncRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val chamadoDao: ChamadoDao,
    private val outboxDao: ChamadoSyncOutboxDao,
    private val apiService: ChamadoApiService,
    private val syncPreferences: ChamadoSyncPreferences,
    private val gson: Gson,
    private val deviceInfoCollector: ChamadoDeviceInfoCollector,
    private val chamadoIntegridadeV2: ChamadoIntegridadeV2,
    private val appLogCollector: AppLogCollector,
    private val syncHasher: ChamadoSyncHasher,
) : ChamadoSyncRepository {

    companion object {
        private const val SYNC_STATUS_PENDING = "PENDING"
        private const val SYNC_STATUS_SYNCED = "SYNCED"
        private const val SYNC_STATUS_ERROR = "ERROR"
        private const val SYNC_STATUS_CONFLICT = "CONFLICT"
        private const val TAMANHO_LOTE_BOOTSTRAP = 50
        private const val MAX_PAGINAS_POR_CICLO = 20

        /**
         * Mensagem gravada por versões anteriores da reconferência, que
         * sobrescreviam o progresso local com o status atrasado do backend —
         * usada para detectar e reparar esses regressos. Não usar em novas entradas.
         */
        private const val MSG_RECONCILIACAO_LEGADA =
            "Status reconciliado com o backend durante a reconferência automática."
    }

    override val habilitado: Boolean
        get() = BuildConfig.CHAMADO_API_BASE_URL.isNotBlank() || syncPreferences.possuiTokens

    override fun observarDiagnostico() = syncPreferences.diagnostico

    override suspend fun garantirDispositivoRegistrado(): Result<Unit> {
        if (!habilitado) return Result.failure(IllegalStateException(textoTecnico("Sync de chamados desabilitado.")))
        if (syncPreferences.possuiTokens) return Result.success(Unit)

        return try {
            val response = apiService.registrarDispositivo(
                RegistrarDispositivoSyncRequest(
                    codigoDispositivo = syncPreferences.installationId,
                    modelo = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                    androidVersao = Build.VERSION.RELEASE,
                    appVersao = BuildConfig.VERSION_NAME,
                    appBuild = BuildConfig.VERSION_CODE,
                )
            )

            val body = response.body()
            val tokens = body?.tokens

            if (!response.isSuccessful || body == null || tokens == null) {
                return Result.failure(IOException(textoTecnico("Registro do dispositivo falhou: HTTP ${response.code()}")))
            }

            syncPreferences.dispositivoId = body.id
            syncPreferences.accessToken = tokens.accessToken
            syncPreferences.refreshToken = tokens.refreshToken
            Timber.i("Dispositivo de chamados registrado no backend (id=%s)", body.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.w(e, "Erro ao registrar dispositivo de chamados")
            Result.failure(e)
        }
    }

    override suspend fun processarOutbox(): Result<Int> {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=processarOutbox")
        val registro = garantirDispositivoRegistrado()
        if (registro.isFailure) return Result.failure(registro.exceptionOrNull()!!)

        var confirmadas = 0

        for (item in outboxDao.listarPendentes()) {
            if (outboxDao.buscarPorId(item.id) == null) continue

            val chamado = chamadoDao.buscarPorId(item.chamadoLocalId)

            if (chamado == null) {
                // Chamado apagado localmente: descarta a operação órfã.
                outboxDao.excluir(item)
                continue
            }

            try {
                val sucesso = when (item.operation) {
                    ChamadoSyncOutboxEntity.OP_CREATE -> enviarCriacao(item, chamado)
                    ChamadoSyncOutboxEntity.OP_ANEXO -> enviarAnexo(item, chamado)
                    ChamadoSyncOutboxEntity.OP_REABRIR -> enviarReabertura(item, chamado)
                    ChamadoSyncOutboxEntity.OP_CANCELAR -> enviarCancelamento(item, chamado)
                    ChamadoSyncOutboxEntity.OP_VALIDACAO -> enviarValidacao(item, chamado)
                    ChamadoSyncOutboxEntity.OP_MENSAGEM -> enviarMensagem(item, chamado)
                    ChamadoSyncOutboxEntity.OP_VERSAO -> enviarVersaoInstalada(item, chamado)
                    else -> {
                        Timber.w("Operação de outbox desconhecida: %s", item.operation)
                        outboxDao.excluir(item)
                        false
                    }
                }

                if (sucesso) confirmadas++
            } catch (e: IOException) {
                // Sem rede ou servidor fora: para o ciclo e deixa o WorkManager reagendar.
                outboxDao.atualizar(
                    item.copy(
                        tentativas = item.tentativas + 1,
                        ultimoErro = e.message
                    )
                )
                return if (confirmadas > 0) Result.success(confirmadas) else Result.failure(e)
            }
        }

        return Result.success(confirmadas)
    }

    private suspend fun enviarCriacao(
        item: ChamadoSyncOutboxEntity,
        chamado: ChamadoEntity
    ): Boolean {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=enviarCriacao")
        val requestBase = obterOuCriarPayloadCriacao(chamado)

        // Status e criação reais do aparelho vão sempre frescos. Para chamado
        // existente o Backend ignora status de CREATE e mantém sua autoridade.
        val request = requestBase.copy(
            statusLocal = chamado.status,
            criadoEmLocal = paraInstantIso(chamado.criadoEm),
        )

        val response = apiService.criarChamado(request)

        val body = response.body()

        if (!response.isSuccessful || body == null) {
            return tratarFalhaHttp(item, chamado, response)
        }

        vincularChamadoRemoto(chamado, body.id, body.codigoPublico, body.status)
        outboxDao.excluir(item)
        outboxDao.desbloquearPorChamado(chamado.id)
        if (outboxDao.listarPorChamado(chamado.id).isNotEmpty()) {
            chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_PENDING)
        }
        Timber.i(
            "evento=chamado_enviado_backend acao=criacao chamado=%s remoteId=%s codigoPublico=%s",
            chamado.identificador, body.id, body.codigoPublico
        )
        return true
    }

    /** Payload imutável compartilhado por bootstrap e outbox. */
    private suspend fun obterOuCriarPayloadCriacao(chamado: ChamadoEntity): CriarChamadoSyncRequest =
        chamado.payloadCriacaoSyncJson
            ?.let { runCatching { gson.fromJson(it, CriarChamadoSyncRequest::class.java) }.getOrNull() }
            ?: CriarChamadoSyncRequest(
                codigoLocal = chamado.identificador,
                titulo = chamado.titulo,
                descricao = chamado.descricao,
                categoria = chamado.categoria,
                prioridade = chamado.prioridade,
                app = AppInfoSyncDto(
                    versao = BuildConfig.VERSION_NAME,
                    build = BuildConfig.VERSION_CODE
                ),
                dispositivo = DispositivoInfoSyncDto(
                    idLocal = syncPreferences.installationId,
                    modelo = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                    android = Build.VERSION.RELEASE,
                ),
                diagnostico = montarDiagnostico(chamado),
            ).also { criado ->
                chamadoDao.atualizar(
                    chamado.copy(payloadCriacaoSyncJson = gson.toJson(criado))
                )
            }

    private suspend fun enviarAnexo(
        item: ChamadoSyncOutboxEntity,
        chamado: ChamadoEntity,
    ): Boolean {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=enviarAnexo")
        val remoteId = chamado.remoteId ?: return false.also {
            garantirCriacaoAntesDasDemaisOperacoes(chamado)
        }
        val payload = item.payload
            ?.let {
                runCatching {
                    gson.fromJson(
                        it,
                        ChamadoAnexoOutboxPayload::class.java
                    )
                }.getOrNull()
            }
            ?: return false.also { outboxDao.excluir(item) }

        val arquivo = File(payload.caminhoLocal)
        if (!arquivo.isFile) {
            outboxDao.excluir(item)
            return false
        }

        val mimeType = payload.mimeType.ifBlank { "application/octet-stream" }
        val body = arquivo.asRequestBody(mimeType.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("arquivo", payload.nomeArquivo, body)

        val response = apiService.enviarAnexoMultipart(remoteId, item.idempotencyKey, part)
        val bodyResponse = response.body()

        if (!response.isSuccessful || bodyResponse == null) {
            return tratarFalhaHttp(item, chamado, response)
        }

        chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_SYNCED)
        outboxDao.excluir(item)
        Timber.i(
            "evento=chamado_enviado_backend acao=anexo chamado=%s remoteId=%s arquivo=%s",
            chamado.identificador, remoteId, payload.nomeArquivo
        )
        return true
    }

    private suspend fun enviarReabertura(
        item: ChamadoSyncOutboxEntity,
        chamado: ChamadoEntity
    ): Boolean {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=enviarReabertura")
        val remoteId = chamado.remoteId
            ?: return false.also {
                garantirCriacaoAntesDasDemaisOperacoes(chamado)
            }

        val motivo = item.payload
            ?.let {
                runCatching {
                    gson.fromJson(
                        it,
                        ReabrirChamadoSyncRequest::class.java
                    )
                }.getOrNull()
            }
            ?.motivo

        val response = apiService.reabrirChamado(
            remoteId,
            item.idempotencyKey,
            ReabrirChamadoSyncRequest(motivo)
        )

        if (!response.isSuccessful) {
            return tratarFalhaHttp(item, chamado, response)
        }

        // Auditoria local: a reabertura registra histórico com autor e motivo,
        // no mesmo padrão do cancelamento.
        val agora = LocalDateTime.now().toString()
        val statusLocal = ChamadoStatusSyncMapper.remotoParaLocal(
            response.body()?.status.orEmpty()
        ) ?: StatusChamado.REABERTO

        if (chamado.status != statusLocal.name) {
            chamadoDao.atualizarStatus(chamado.id, statusLocal.name, agora)
            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    id = 0,
                    chamadoId = chamado.id,
                    chamadoIdentificador = chamado.identificador,
                    statusAnterior = chamado.status,
                    statusNovo = statusLocal.name,
                    mensagem = motivo
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?.let { "REABERTURA_USUARIO: $it" }
                        ?: "REABERTURA_USUARIO",
                    autor = "Usuário",
                    criadoEm = agora,
                )
            )
        }

        chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_SYNCED)
        outboxDao.excluir(item)
        Timber.i(
            "evento=chamado_enviado_backend acao=reabertura chamado=%s remoteId=%s",
            chamado.identificador, remoteId
        )
        return true
    }

    private suspend fun enviarCancelamento(
        item: ChamadoSyncOutboxEntity,
        chamado: ChamadoEntity,
    ): Boolean {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=enviarCancelamento")
        val remoteId = chamado.remoteId
            ?: return false.also {
                garantirCriacaoAntesDasDemaisOperacoes(chamado)
            }

        val request = item.payload
            ?.let { payload ->
                runCatching {
                    gson.fromJson(
                        payload,
                        CancelarChamadoRequest::class.java,
                    )
                }.getOrNull()
            }
            ?: CancelarChamadoRequest()

        val response = apiService.cancelarChamado(
            remoteId = remoteId,
            idempotencyKey = item.idempotencyKey,
            request = request,
        )

        val body = response.body()

        if (!response.isSuccessful || body == null) {
            return tratarFalhaHttp(
                item,
                chamado,
                response,
            )
        }

        val statusLocal =
            ChamadoStatusSyncMapper.remotoParaLocal(
                body.status
            ) ?: StatusChamado.CANCELADO

        val agora = LocalDateTime.now().toString()

        if (chamado.status != statusLocal.name) {
            chamadoDao.atualizarStatus(
                chamado.id,
                statusLocal.name,
                agora,
            )

            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    id = 0,
                    chamadoId = chamado.id,
                    chamadoIdentificador =
                        chamado.identificador,
                    statusAnterior = chamado.status,
                    statusNovo = statusLocal.name,
                    mensagem = request.motivo
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?.let { motivo ->
                            "CANCELAMENTO_USUARIO: $motivo"
                        }
                        ?: "CANCELAMENTO_USUARIO",
                    autor = "Usuário",
                    criadoEm = agora,
                )
            )
        }

        chamadoDao.atualizarSyncStatus(
            chamado.id,
            SYNC_STATUS_SYNCED,
        )

        outboxDao.excluir(item)

        return true
    }

    private suspend fun enviarMensagem(
        item: ChamadoSyncOutboxEntity,
        chamado: ChamadoEntity
    ): Boolean {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=enviarMensagem")
        // CREATE ainda pendente: mantém na fila até o vínculo remoto existir.
        val remoteId = chamado.remoteId ?: return false.also {
            garantirCriacaoAntesDasDemaisOperacoes(chamado)
        }

        val request = item.payload
            ?.let {
                runCatching {
                    gson.fromJson(
                        it,
                        MensagemUsuarioSyncRequest::class.java
                    )
                }.getOrNull()
            }
            ?: return false.also { outboxDao.excluir(item) }

        val response = apiService.enviarMensagem(remoteId, item.idempotencyKey, request)
        val body = response.body()

        if (!response.isSuccessful || body == null) {
            return tratarFalhaHttp(item, chamado, response)
        }

        val agora = LocalDateTime.now().toString()
        val statusNovo = ChamadoStatusSyncMapper.remotoParaLocal(body.status)

        if (statusNovo != null && statusNovo.name != chamado.status) {
            chamadoDao.atualizarStatus(chamado.id, statusNovo.name, agora)
        }

        chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_SYNCED)
        outboxDao.excluir(item)
        Timber.i(
            "evento=chamado_enviado_backend acao=mensagem chamado=%s remoteId=%s",
            chamado.identificador, remoteId
        )
        return true
    }

    private suspend fun enviarValidacao(
        item: ChamadoSyncOutboxEntity,
        chamado: ChamadoEntity
    ): Boolean {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=enviarValidacao")
        val remoteId = chamado.remoteId ?: return false.also {
            garantirCriacaoAntesDasDemaisOperacoes(chamado)
        }

        val request = item.payload
            ?.let {
                runCatching {
                    gson.fromJson(
                        it,
                        CriarValidacaoSyncRequest::class.java
                    )
                }.getOrNull()
            }
            ?: return false.also { outboxDao.excluir(item) }

        val response = apiService.criarValidacao(remoteId, item.idempotencyKey, request)
        val body = response.body()

        if (!response.isSuccessful || body == null) {
            return tratarFalhaHttp(item, chamado, response)
        }

        aplicarValidacaoConfirmada(chamado, body)
        outboxDao.excluir(item)
        Timber.i(
            "evento=chamado_enviado_backend acao=validacao chamado=%s remoteId=%s",
            chamado.identificador, remoteId
        )
        return true
    }

    /**
     * 4xx é erro definitivo (payload inválido, chamado inexistente): remove da fila
     * e marca o chamado como ERROR para exibição na UI. 5xx é transitório: mantém
     * na fila e interrompe o ciclo via IOException para o backoff do WorkManager.
     */
    private suspend fun tratarFalhaHttp(
        item: ChamadoSyncOutboxEntity,
        chamado: ChamadoEntity,
        response: Response<*>,
    ): Boolean {
        val erroCorpo = response.errorBody()?.string().orEmpty()
        val erro = "HTTP ${response.code()}: ${erroCorpo.take(300)}"

        if (response.code() in 500..599) {
            throw IOException(erro)
        }

        if (response.code() == 404 && item.operation != ChamadoSyncOutboxEntity.OP_CREATE) {
            Timber.w(
                "Operação %s do chamado %s recebeu 404; bloqueando ações para reconciliação segura do grant",
                item.operation,
                chamado.identificador,
            )
            outboxDao.bloquearPorChamado(
                chamadoLocalId = chamado.id,
                conflitoId = null,
                codigo = "VINCULO_REMOTO_NAO_ENCONTRADO",
                erro = erro,
            )
            chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_CONFLICT)
            return false
        }

        if (response.code() == 409) {
            // Limite de chamados aguardando validação: erro de negócio com
            // mensagem própria — registra no histórico para a UI exibir.
            if (erro.contains("LIMITE_CHAMADOS_PENDENTES")) {
                val mensagemBackend = runCatching {
                    gson.fromJson(
                        erro.substringAfter(": "),
                        com.google.gson.JsonObject::class.java
                    )?.get("mensagem")?.asString
                }.getOrNull()
                    ?: "Limite de chamados aguardando validação atingido. Teste e feche os chamados pendentes antes de abrir um novo."

                Timber.w(
                    "Criação do chamado %s bloqueada pelo limite de pendentes",
                    chamado.identificador,
                )
                chamadoDao.inserirHistorico(
                    HistoricoChamadoEntity(
                        id = 0,
                        chamadoId = chamado.id,
                        chamadoIdentificador = chamado.identificador,
                        statusAnterior = chamado.status,
                        statusNovo = chamado.status,
                        mensagem = "ENVIO_BLOQUEADO: $mensagemBackend",
                        autor = "Sistema",
                        criadoEm = LocalDateTime.now().toString(),
                    )
                )
                chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_ERROR)
                outboxDao.excluir(item)
                return false
            }

            if (erroCorpo.contains("CHAMADO_OWNERSHIP_CONFLITO")) {
                val conflitoId = runCatching {
                    gson.fromJson(erroCorpo, com.google.gson.JsonObject::class.java)
                        ?.get("conflitoId")?.asString
                }.getOrNull()
                Timber.w(
                    "Operação %s do chamado %s bloqueada para correção pelo suporte (conflito=%s)",
                    item.operation,
                    chamado.identificador,
                    conflitoId,
                )
                outboxDao.bloquearPorChamado(
                    chamadoLocalId = chamado.id,
                    conflitoId = conflitoId,
                    codigo = "CHAMADO_OWNERSHIP_CONFLITO",
                    erro = erro,
                )
                chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_CONFLICT)
                return false
            }

            Timber.w(
                "Operação %s do chamado %s entrou em conflito de sincronização: %s",
                item.operation,
                chamado.identificador,
                erro,
            )
            chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_CONFLICT)
            outboxDao.excluir(item)
            return false
        }

        Timber.w(
            "Operação %s do chamado %s rejeitada: %s",
            item.operation,
            chamado.identificador,
            erro
        )
        chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_ERROR)
        outboxDao.excluir(item)
        return false
    }

    override suspend fun sincronizarEventos(): Result<List<ChamadoSyncEventoAplicado>> {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=sincronizarEventos")
        val registro = garantirDispositivoRegistrado()
        if (registro.isFailure) return Result.failure(registro.exceptionOrNull()!!)

        val aplicados = mutableListOf<ChamadoSyncEventoAplicado>()

        return try {
            var paginas = 0

            while (paginas < MAX_PAGINAS_POR_CICLO) {
                val response = apiService.sync(cursor = syncPreferences.syncCursor)
                val body = response.body()

                if (!response.isSuccessful || body == null) {
                    return Result.failure(IOException(textoTecnico("Sync falhou: HTTP ${response.code()}")))
                }

                body.eventos.forEach { evento ->
                    aplicarEvento(evento)?.let { aplicados.add(it) }
                }

                // Não persiste o cursor recuperado antes de confirmar o snapshot.
                // Se a rede falhar durante a reconciliação, a próxima execução
                // repetirá a recuperação em vez de aceitar um estado parcial.
                if (body.resyncNecessario) {
                    executarResyncCompletoSeNecessario().getOrElse { erro ->
                        return Result.failure(
                            IOException(textoTecnico("Reconciliação após reinício do cursor falhou"), erro)
                        )
                    }
                }

                // Só avança o cursor depois de persistir os eventos da página.
                syncPreferences.syncCursor = body.proximoCursor

                if (!body.temMais) break
                paginas++
            }

            Result.success(aplicados)
        } catch (e: Exception) {
            Timber.w(
                e,
                "evento=chamado_sync_repo_sync_incremental_falha motivo=%s",
                e.message
            )
            Result.failure(e)
        }
    }

    private suspend fun aplicarEvento(evento: SyncEventoDto): ChamadoSyncEventoAplicado? {
        val chamado = chamadoDao.buscarPorRemoteId(evento.chamadoId)
            ?: revincularPeloEvento(evento)
            ?: return null.also {
                Timber.d(
                    "Evento %d ignorado: chamado remoto %s sem correspondente local",
                    evento.id,
                    evento.chamadoId,
                )
            }

        val agora = LocalDateTime.now().toString()

        return when (evento.tipo) {
            SyncEventoDto.TIPO_STATUS_ALTERADO -> {
                val statusRemoto = evento.payload?.get("status")?.asString ?: return null
                val statusLocal =
                    ChamadoStatusSyncMapper.remotoParaLocal(statusRemoto) ?: return null
                val statusAtual = ChamadoStatusParser.parse(chamado.status)

                if (statusLocal.name == chamado.status) return null

                // O Backend já valida a matriz e audita transições forçadas;
                // eventos remotos são autoritativos para o Mobile.
                val podeAplicar = statusAtual != null

                if (podeAplicar) {
                    chamadoDao.atualizarStatus(chamado.id, statusLocal.name, agora)
                    chamadoDao.inserirHistorico(
                        HistoricoChamadoEntity(
                            id = 0,
                            chamadoId = chamado.id,
                            chamadoIdentificador = chamado.identificador,
                            statusAnterior = chamado.status,
                            statusNovo = statusLocal.name,
                            mensagem = mensagemHistoricoStatusRemoto(statusLocal),
                            autor = "Sistema",
                            criadoEm = agora,
                        )
                    )

                    ChamadoSyncEventoAplicado(
                        chamadoLocalId = chamado.id,
                        identificador = chamado.identificador,
                        tipo = evento.tipo,
                        statusAnterior = statusAtual,
                        statusNovo = statusLocal,
                    )
                } else {
                    Timber.i(
                        "evento=chamado_status_remoto_ignorado chamado=%s local=%s remoto=%s",
                        chamado.identificador,
                        chamado.status,
                        statusLocal.name,
                    )
                    null
                }
            }

            SyncEventoDto.TIPO_RESPOSTA_CRIADA -> {
                val respostaId = evento.payload?.get("respostaId")?.asString
                val resposta = buscarRespostaRemota(chamado, respostaId) ?: return null

                val statusAtual = ChamadoStatusParser.parse(chamado.status)
                val statusResposta = resposta.statusResultante
                    ?.let(ChamadoStatusSyncMapper::remotoParaLocal)
                val statusNovo = statusResposta ?: statusAtual

                chamadoDao.inserirHistorico(
                    HistoricoChamadoEntity(
                        id = 0,
                        chamadoId = chamado.id,
                        chamadoIdentificador = chamado.identificador,
                        statusAnterior = statusAtual?.name,
                        statusNovo = statusNovo?.name ?: chamado.status,
                        mensagem = "RESPOSTA_SUPORTE: ${
                            resposta.titulo.orEmpty().ifBlank { "Resposta técnica" }
                        }\n${resposta.mensagem}",
                        autor = "Equipe de suporte",
                        criadoEm = agora,
                    )
                )

                chamadoDao.atualizar(
                    chamado.copy(
                        status = statusNovo?.name ?: chamado.status,
                        resposta = resposta.mensagem,
                        solucaoDisponivelVersionName =
                            resposta.fixedInVersionName ?: chamado.solucaoDisponivelVersionName,
                        solucaoDisponivelVersionCode =
                            resposta.fixedInVersionCode ?: chamado.solucaoDisponivelVersionCode,
                        syncStatus = SYNC_STATUS_SYNCED,
                        lastSyncedAt = agora,
                        atualizadoEm = agora,
                    )
                )

                ChamadoSyncEventoAplicado(
                    chamadoLocalId = chamado.id,
                    identificador = chamado.identificador,
                    tipo = evento.tipo,
                    statusAnterior = statusAtual,
                    statusNovo = statusNovo,
                )
            }

            SyncEventoDto.TIPO_ANALISE_ATUALIZADA -> {
                // Análise técnica completa da equipe: busca o detalhe e armazena
                // o JSON opaco (sem exibir na UI e sem logar o conteúdo).
                val detalhe = chamado.remoteId?.let { remoteId ->
                    runCatching { apiService.buscarChamado(remoteId).body() }.getOrNull()
                }
                val analise = detalhe?.analiseTecnica?.toString() ?: return null

                // A análise pode carregar a versão de correção (fluxo do ZIP da
                // IA não cria resposta técnica) — alimenta o ciclo de versão.
                val (versaoNome, versaoCodigo) = extrairVersaoCorrecao(analise)

                chamadoDao.atualizar(
                    chamado.copy(
                        analiseTecnicaJson = analise,
                        analiseAtualizadaEmRemoto = detalhe.analiseAtualizadaEm,
                        solucaoDisponivelVersionName =
                            versaoNome ?: chamado.solucaoDisponivelVersionName,
                        solucaoDisponivelVersionCode =
                            versaoCodigo ?: chamado.solucaoDisponivelVersionCode,
                        lastSyncedAt = agora,
                    )
                )
                Timber.i(
                    "evento=chamado_analise_sincronizada chamado=%s",
                    chamado.identificador,
                )

                ChamadoSyncEventoAplicado(
                    chamadoLocalId = chamado.id,
                    identificador = chamado.identificador,
                    tipo = evento.tipo,
                )
            }

            else -> {
                // Evento desconhecido: o backend pode evoluir antes do app. Ignorar com log.
                Timber.i("Evento de sync desconhecido ignorado: %s", evento.tipo)
                null
            }
        }
    }

    /**
     * O evento traz o codigoLocal do chamado — se ele existe no aparelho, o
     * aparelho é o autor e o vínculo segue o código, não o UUID de um backend
     * específico (ex.: troca entre backend local e produção). Atualiza o
     * remoteId/codigoPublico para os do backend atual e aplica o evento.
     */
    private suspend fun revincularPeloEvento(evento: SyncEventoDto): ChamadoEntity? {
        val codigoLocal = evento.codigoLocal?.takeIf { it.isNotBlank() } ?: return null
        val chamado = chamadoDao.buscarPorIdentificador(codigoLocal) ?: return null

        val agora = LocalDateTime.now().toString()
        chamadoDao.atualizarVinculoRemoto(
            id = chamado.id,
            remoteId = evento.chamadoId,
            codigoPublico = evento.codigoPublico,
            syncStatus = SYNC_STATUS_SYNCED,
            lastSyncedAt = agora,
        )
        Timber.i(
            "evento=chamado_revinculado_por_evento chamado=%s remoteIdAntigo=%s remoteIdNovo=%s",
            chamado.identificador,
            chamado.remoteId,
            evento.chamadoId,
        )

        return chamado.copy(
            remoteId = evento.chamadoId,
            codigoPublico = evento.codigoPublico,
        )
    }

    private suspend fun buscarRespostaRemota(chamado: ChamadoEntity, respostaId: String?) =
        chamado.remoteId?.let { remoteId ->
            runCatching {
                val itens = apiService.listarRespostas(remoteId).body()?.itens.orEmpty()
                itens.firstOrNull { it.id == respostaId } ?: itens.lastOrNull()
            }.getOrNull()
        }

    override suspend fun executarBootstrapSeNecessario(): Result<Int> {
        if (syncPreferences.bootstrapConcluido) return Result.success(0)

        val registro = garantirDispositivoRegistrado()
        if (registro.isFailure) return Result.failure(registro.exceptionOrNull()!!)

        return try {
            val pendentes = chamadoDao.listarSemVinculoRemoto()
                // Chamados com CREATE na outbox sobem pelo fluxo normal.
                .filter {
                    outboxDao.listarPorChamado(it.id)
                        .none { op -> op.operation == ChamadoSyncOutboxEntity.OP_CREATE }
                }

            var vinculados = 0

            pendentes.chunked(TAMANHO_LOTE_BOOTSTRAP).forEach { lote ->
                val response = apiService.bootstrap(
                    BootstrapSyncRequest(
                        itens = lote.map { chamado ->
                            val payload = obterOuCriarPayloadCriacao(chamado)
                            BootstrapItemDto(
                                codigoLocal = chamado.identificador,
                                titulo = chamado.titulo,
                                descricao = chamado.descricao,
                                categoria = chamado.categoria,
                                prioridade = chamado.prioridade,
                                statusLocal = chamado.status,
                                // Mesmo formato do OP_CREATE (Instant ISO com fuso):
                                // bootstrap e outbox enviam contrato idêntico.
                                criadoEmLocal = paraInstantIso(chamado.criadoEm),
                                app = payload.app,
                                diagnostico = payload.diagnostico,
                            )
                        }
                    )
                )

                val body = response.body()
                    ?: throw IOException(textoTecnico("Bootstrap falhou: HTTP ${response.code()}"))

                body.resultados.forEach { resultado ->
                    if (resultado.acao == BootstrapResultadoDto.ACAO_ERRO || resultado.id == null) {
                        Timber.w(
                            "Bootstrap rejeitou %s: %s",
                            resultado.codigoLocal,
                            resultado.mensagem
                        )
                        return@forEach
                    }

                    lote.firstOrNull { it.identificador == resultado.codigoLocal }?.let { chamado ->
                        vincularChamadoRemoto(
                            chamado,
                            resultado.id,
                            resultado.codigoPublico,
                            resultado.status
                        )
                        vinculados++
                    }
                }

                // Primeiro bootstrap: o estado atual dos chamados já veio na resposta,
                // então eventos anteriores ao cursorAtual são redundantes.
                if (syncPreferences.syncCursor == 0L) {
                    syncPreferences.syncCursor = body.cursorAtual
                }
            }

            syncPreferences.bootstrapConcluido = true
            Timber.i("Bootstrap de chamados concluído: %d vinculados", vinculados)
            Result.success(vinculados)
        } catch (e: Exception) {
            Timber.w(e, "Erro no bootstrap de chamados legados")
            Result.failure(e)
        }
    }

    override suspend fun executarResyncCompletoSeNecessario(): Result<Int> {
        return try {
            var ajustes = 0

            // Um chamado que falhar fica para a próxima rodada; a varredura
            // nunca interrompe os chamados seguintes da lista.
            chamadoDao.listarComVinculoRemoto().forEach { chamado ->
                val remoteId = chamado.remoteId ?: return@forEach
                runCatching {
                    val response = apiService.sincronizarChamado(remoteId)
                    ajustes += reconferirChamadoRemoto(chamado, remoteId, response)
                }.getOrElse { erro ->
                    if (erro is kotlinx.coroutines.CancellationException) throw erro
                    Timber.w(
                        erro,
                        "Falha ao reconferir chamado remoto %s; seguindo para o próximo",
                        chamado.identificador,
                    )
                }
            }

            chamadoDao.listarSemVinculoRemoto().forEach { chamado ->
                val pendentes = outboxDao.listarPorChamado(chamado.id)
                val possuiCreate =
                    pendentes.any { it.operation == ChamadoSyncOutboxEntity.OP_CREATE }
                if (!possuiCreate) {
                    garantirCriacaoAntesDasDemaisOperacoes(chamado, pendentes)
                    ajustes++
                }
            }

            // Backfill único de métricas para chamados já fechados que a
            // varredura acima nunca reconfere (exclui status finais).
            chamadoDao.listarSemMetricas().forEach { chamado ->
                val remoteId = chamado.remoteId ?: return@forEach
                runCatching {
                    val response = apiService.sincronizarChamado(remoteId)
                    ajustes += reconferirChamadoRemoto(chamado, remoteId, response)
                }.getOrElse { erro ->
                    if (erro is kotlinx.coroutines.CancellationException) throw erro
                    Timber.w(
                        erro,
                        "Falha ao fazer backfill de métricas do chamado %s; seguindo para o próximo",
                        chamado.identificador,
                    )
                }
            }

            Result.success(ajustes)
        } catch (e: Exception) {
            Timber.w(e, "Erro ao executar reconferência recorrente dos chamados")
            Result.failure(e)
        }
    }

    override suspend fun sincronizarMetricasAgora(chamadoLocalId: Long): Result<Unit> {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=sincronizarMetricasAgora")
        return try {
            val chamado = chamadoDao.buscarPorId(chamadoLocalId)
                ?: return Result.success(Unit)
            val remoteId = chamado.remoteId ?: return Result.success(Unit)

            val response = apiService.sincronizarChamado(remoteId)
            reconferirChamadoRemoto(chamado, remoteId, response)
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Timber.w(e, "Falha ao sincronizar métricas do chamado local %d", chamadoLocalId)
            Result.failure(e)
        }
    }

    /** Trata a resposta da reconferência de um chamado. Retorna 1 quando houve ajuste. */
    private suspend fun reconferirChamadoRemoto(
        chamado: ChamadoEntity,
        remoteId: String,
        response: Response<ChamadoRemotoDetalheDto>,
    ): Int = when {
        response.code() == 404 -> {
            // O vínculo verdadeiro é o código do chamado, não o UUID de um
            // backend específico: revincula pelo codigoLocal no backend atual.
            val revinculado = runCatching { revincularPorCodigoLocal(chamado) }
                .getOrElse { erro ->
                    if (erro is kotlinx.coroutines.CancellationException) throw erro
                    Timber.w(
                        erro,
                        "Falha ao revincular chamado %s pelo codigoLocal",
                        chamado.identificador,
                    )
                    false
                }

            if (revinculado) {
                outboxDao.desbloquearPorChamado(chamado.id)
                Timber.i(
                    "evento=chamado_revinculado chamado=%s remoteIdAntigo=%s",
                    chamado.identificador,
                    remoteId,
                )
            } else {
                chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_ERROR)
                outboxDao.bloquearPorChamado(
                    chamado.id,
                    remoteId,
                    "CHAMADO_REMOTO_NAO_LOCALIZADO",
                    "O chamado não foi localizado no backend configurado.",
                )
            }
            1
        }

        !response.isSuccessful -> {
            Timber.w(
                "Reconferência ignorada para %s: HTTP %d",
                chamado.identificador,
                response.code(),
            )
            0
        }

        response.body() == null -> {
            Timber.w("Reconferência sem corpo para %s", chamado.identificador)
            0
        }

        else -> {
            outboxDao.excluirOperacao(chamado.id, ChamadoSyncOutboxEntity.OP_CREATE)
            outboxDao.desbloquearPorChamado(chamado.id)
            reconciliarChamadoComRemoto(chamado, response.body()!!)
            1
        }
    }

    /**
     * Revincula um chamado ao backend atual usando o codigoLocal como chave —
     * possuir o chamado no aparelho é o que dá direito de acesso, nunca o UUID
     * de um backend específico. O bootstrap é idempotente: vincula quando o
     * código já existe e cria quando não existe.
     */
    private suspend fun revincularPorCodigoLocal(chamado: ChamadoEntity): Boolean {
        val payload = obterOuCriarPayloadCriacao(chamado)
        val response = apiService.bootstrap(
            BootstrapSyncRequest(
                itens = listOf(
                    BootstrapItemDto(
                        codigoLocal = chamado.identificador,
                        titulo = chamado.titulo,
                        descricao = chamado.descricao,
                        categoria = chamado.categoria,
                        prioridade = chamado.prioridade,
                        statusLocal = chamado.status,
                        criadoEmLocal = paraInstantIso(chamado.criadoEm),
                        app = payload.app,
                        diagnostico = payload.diagnostico,
                    )
                )
            )
        )

        val resultado = response.body()?.resultados?.firstOrNull()
            ?.takeIf { it.acao != BootstrapResultadoDto.ACAO_ERRO && it.id != null }
            ?: return false

        vincularChamadoRemoto(
            chamado,
            resultado.id!!,
            resultado.codigoPublico,
            resultado.status,
        )
        return true
    }

    private suspend fun vincularChamadoRemoto(
        chamado: ChamadoEntity,
        remoteId: String,
        codigoPublico: String?,
        statusRemoto: String?,
    ) {
        val agora = LocalDateTime.now().toString()

        chamadoDao.atualizarVinculoRemoto(
            id = chamado.id,
            remoteId = remoteId,
            codigoPublico = codigoPublico,
            syncStatus = SYNC_STATUS_SYNCED,
            lastSyncedAt = agora,
        )

        // Chamado aceito pelo backend: estados puramente locais avançam para
        // o status mapeado do remoto (ex.: ABERTO -> ENVIADO_PARA_EQUIPE).
        val statusLocal = statusRemoto?.let { ChamadoStatusSyncMapper.remotoParaLocal(it) }
        val statusAtual = ChamadoStatusParser.parse(chamado.status)

        if (statusLocal != null && statusAtual != null &&
            statusAtual == StatusChamado.ABERTO && statusLocal != statusAtual
        ) {
            chamadoDao.atualizarStatus(chamado.id, statusLocal.name, agora)
            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    id = 0,
                    chamadoId = chamado.id,
                    chamadoIdentificador = chamado.identificador,
                    statusAnterior = chamado.status,
                    statusNovo = statusLocal.name,
                    mensagem = mensagemHistoricoStatusRemoto(statusLocal),
                    autor = "Sistema",
                    criadoEm = agora,
                )
            )
        }
    }

    private suspend fun aplicarValidacaoConfirmada(
        chamado: ChamadoEntity,
        response: CriarValidacaoSyncResponse,
    ) {
        val agora = LocalDateTime.now().toString()
        val statusAnterior = ChamadoStatusParser.parse(chamado.status)
        val statusNovo = ChamadoStatusSyncMapper.remotoParaLocal(response.statusChamado)

        chamadoDao.atualizar(
            chamado.copy(
                status = statusNovo?.name ?: chamado.status,
                codigoPublico = response.codigoPublico,
                syncStatus = SYNC_STATUS_SYNCED,
                lastSyncedAt = agora,
                atualizadoEm = agora,
                resolvidoEm = if (response.resolvido) agora else chamado.resolvidoEm,
            )
        )

        if (statusNovo != null && statusAnterior != statusNovo) {
            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    chamadoId = chamado.id,
                    chamadoIdentificador = chamado.identificador,
                    statusAnterior = statusAnterior?.name,
                    statusNovo = statusNovo.name,
                    mensagem = response.mensagem ?: "Validação enviada ao suporte.",
                    autor = "Você",
                    criadoEm = agora,
                )
            )
        }
    }

    override suspend fun enfileirarCriacao(chamadoLocalId: Long) {
        val chamado = chamadoDao.buscarPorId(chamadoLocalId) ?: return
        if (chamado.remoteId != null) {
            chamadoDao.atualizarSyncStatus(chamadoLocalId, SYNC_STATUS_CONFLICT)
            return
        }
        chamadoDao.atualizarSyncStatus(chamadoLocalId, SYNC_STATUS_PENDING)
        enfileirarCriacaoSeAusente(chamadoLocalId)
    }

    override suspend fun enfileirarAnexo(chamadoLocalId: Long, caminhoLocal: String) {
        chamadoDao.atualizarSyncStatus(chamadoLocalId, SYNC_STATUS_PENDING)
        enfileirarAnexoSeAusente(chamadoLocalId, caminhoLocal)
    }

    private suspend fun enfileirarCriacaoSeAusente(chamadoLocalId: Long) {
        val possuiCreate = outboxDao.listarPorChamado(chamadoLocalId)
            .any { it.operation == ChamadoSyncOutboxEntity.OP_CREATE }
        if (possuiCreate) return

        outboxDao.inserir(
            ChamadoSyncOutboxEntity(
                chamadoLocalId = chamadoLocalId,
                operation = ChamadoSyncOutboxEntity.OP_CREATE,
                idempotencyKey = novaIdempotencyKey(ChamadoSyncOutboxEntity.OP_CREATE),
            )
        )
    }

    private suspend fun garantirCriacaoAntesDasDemaisOperacoes(
        chamado: ChamadoEntity,
    ) {
        garantirCriacaoAntesDasDemaisOperacoes(
            chamado = chamado,
            pendentesExistentes = outboxDao.listarPorChamado(chamado.id),
        )
    }

    private suspend fun garantirCriacaoAntesDasDemaisOperacoes(
        chamado: ChamadoEntity,
        pendentesExistentes: List<ChamadoSyncOutboxEntity>,
    ) {
        val possuiCreate =
            pendentesExistentes.any { it.operation == ChamadoSyncOutboxEntity.OP_CREATE }
        val possuiOperacaoQueDependeDeVinculo = pendentesExistentes.any {
            it.operation != ChamadoSyncOutboxEntity.OP_CREATE
        }

        if (possuiCreate && !possuiOperacaoQueDependeDeVinculo) return
        if (possuiCreate && pendentesExistentes.firstOrNull()?.operation == ChamadoSyncOutboxEntity.OP_CREATE) {
            return
        }

        reconstruirFilaParaRecriacao(
            chamado = chamado,
            resetarVinculo = false,
            pendentesExistentes = pendentesExistentes,
        )
    }

    private suspend fun reconstruirFilaParaRecriacao(
        chamado: ChamadoEntity,
        resetarVinculo: Boolean = true,
    ) {
        reconstruirFilaParaRecriacao(
            chamado = chamado,
            resetarVinculo = resetarVinculo,
            pendentesExistentes = outboxDao.listarPorChamado(chamado.id),
        )
    }

    private suspend fun reconstruirFilaParaRecriacao(
        chamado: ChamadoEntity,
        resetarVinculo: Boolean,
        pendentesExistentes: List<ChamadoSyncOutboxEntity>,
    ) {
        if (chamado.remoteId != null) {
            chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_CONFLICT)
            outboxDao.bloquearPorChamado(
                chamado.id,
                chamado.remoteId,
                "CHAMADO_GRANT_AUSENTE",
                "Chamado remoto requer vínculo seguro; recriação recusada.",
            )
            return
        }
        if (resetarVinculo) {
            chamadoDao.resetarVinculoRemoto(chamado.id, SYNC_STATUS_PENDING)
        } else {
            chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_PENDING)
        }

        pendentesExistentes.forEach { outboxDao.excluir(it) }
        enfileirarCriacaoSeAusente(chamado.id)

        chamado.anexosLocais().forEach { caminho ->
            enfileirarAnexoSeAusente(chamado.id, caminho)
        }

        pendentesExistentes
            .asSequence()
            .filter { it.operation == ChamadoSyncOutboxEntity.OP_ANEXO }
            .sortedBy { it.id }
            .forEach { reinserirAnexoNaCaudaSeAusente(it) }

        pendentesExistentes
            .asSequence()
            .filter { it.operation != ChamadoSyncOutboxEntity.OP_CREATE }
            .filter { it.operation != ChamadoSyncOutboxEntity.OP_ANEXO }
            .sortedBy { it.id }
            .forEach { reinserirOperacaoNaCauda(it) }
    }

    private suspend fun reinserirOperacaoNaCauda(item: ChamadoSyncOutboxEntity) {
        outboxDao.inserir(
            ChamadoSyncOutboxEntity(
                chamadoLocalId = item.chamadoLocalId,
                operation = item.operation,
                payload = item.payload,
                idempotencyKey = novaIdempotencyKey(item.operation),
            )
        )
    }

    private suspend fun reinserirAnexoNaCaudaSeAusente(item: ChamadoSyncOutboxEntity) {
        val payload = item.payload ?: return
        val jaExiste = outboxDao.listarPorChamado(item.chamadoLocalId).any {
            it.operation == ChamadoSyncOutboxEntity.OP_ANEXO && it.payload == payload
        }
        if (jaExiste) return

        outboxDao.inserir(
            ChamadoSyncOutboxEntity(
                chamadoLocalId = item.chamadoLocalId,
                operation = item.operation,
                payload = payload,
                idempotencyKey = novaIdempotencyKey(item.operation),
            )
        )
    }

    private suspend fun enfileirarAnexoSeAusente(
        chamadoLocalId: Long,
        caminhoLocal: String
    ): Boolean {
        val arquivo = File(caminhoLocal)
        if (!arquivo.isFile) return false

        val payload = ChamadoAnexoOutboxPayload(
            caminhoLocal = arquivo.absolutePath,
            nomeArquivo = arquivo.name,
            mimeType = detectarMimeType(arquivo),
            tamanhoBytes = arquivo.length(),
            sha256 = calcularSha256(arquivo) ?: return false,
        )
        val payloadJson = gson.toJson(payload)
        val jaExiste = outboxDao.listarPorChamado(chamadoLocalId).any {
            it.operation == ChamadoSyncOutboxEntity.OP_ANEXO && it.payload == payloadJson
        }
        if (jaExiste) return false

        outboxDao.inserir(
            ChamadoSyncOutboxEntity(
                chamadoLocalId = chamadoLocalId,
                operation = ChamadoSyncOutboxEntity.OP_ANEXO,
                payload = payloadJson,
                idempotencyKey = novaIdempotencyKey(ChamadoSyncOutboxEntity.OP_ANEXO),
            )
        )
        return true
    }

    private suspend fun montarDiagnostico(chamado: ChamadoEntity) =
        construirDiagnosticoChamado(
            chamado = chamado,
            historico = chamadoDao.buscarHistorico(chamado.id),
            anexosLocais = chamado.anexosLocais(),
            hashProvider = { arquivo -> calcularSha256(arquivo) },
            // Mesmo conteúdo estruturado do relato.json/manifest.json/logs.txt do
            // protocolo ZIP — paridade de informação com o fluxo antigo, agora
            // enviado automaticamente junto da criação/reenvio do chamado.
            dispositivo = runCatching { deviceInfoCollector.dispositivo() }.getOrNull(),
            android = runCatching { deviceInfoCollector.android() }.getOrNull(),
            app = runCatching { deviceInfoCollector.app() }.getOrNull(),
            sistema = runCatching { deviceInfoCollector.sistema() }.getOrNull(),
            logs = runCatching { appLogCollector.collect() }.getOrNull(),
            seguranca = ChamadoDiagnosticoSegurancaDto(
                tokenSync = chamado.tokenSync,
                sequenciaSync = chamado.sequenciaSync,
                usuarioEmailHash = syncHasher.hashEmail(chamado.usuarioEmail),
            ),
            usuario = ChamadoDiagnosticoUsuarioDto(
                nome = chamado.usuarioNome,
                email = chamado.usuarioEmail,
            ),
        ).toJsonObject(gson)

    private fun ChamadoEntity.anexosLocais(): List<String> =
        anexos?.let { json ->
            runCatching { gson.fromJson(json, Array<String>::class.java)?.toList().orEmpty() }
                .getOrDefault(emptyList())
        }.orEmpty()

    private fun detectarMimeType(arquivo: File): String =
        java.net.URLConnection.guessContentTypeFromName(arquivo.name) ?: "application/octet-stream"

    private suspend fun reconciliarChamadoComRemoto(
        chamado: ChamadoEntity,
        detalheRemoto: br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoRemotoDetalheDto,
    ) {
        val agora = LocalDateTime.now().toString()

        // Reparo pontual: versões anteriores da reconferência sobrescreviam o
        // progresso local com o status (atrasado) do backend. Se a última entrada
        // do histórico for exatamente essa sobrescrita, restaura o status anterior.
        // Não entra em loop: após restaurar, a última entrada passa a ser a corretiva.
        var chamadoAtual = chamado
        val ultimoHistorico = chamadoDao.buscarHistorico(chamado.id).maxByOrNull { it.criadoEm }
        if (ultimoHistorico != null &&
            ultimoHistorico.autor == "Sistema" &&
            ultimoHistorico.mensagem == MSG_RECONCILIACAO_LEGADA &&
            ultimoHistorico.statusAnterior != null &&
            chamadoAtual.status == ultimoHistorico.statusNovo
        ) {
            chamadoDao.atualizarStatus(chamado.id, ultimoHistorico.statusAnterior, agora)
            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    id = 0,
                    chamadoId = chamado.id,
                    chamadoIdentificador = chamado.identificador,
                    statusAnterior = ultimoHistorico.statusNovo,
                    statusNovo = ultimoHistorico.statusAnterior,
                    mensagem = "Status restaurado: a sincronização havia sobrescrito o progresso local indevidamente.",
                    autor = "Sistema",
                    criadoEm = agora,
                )
            )
            chamadoAtual = chamadoAtual.copy(status = ultimoHistorico.statusAnterior)
            Timber.i(
                "evento=chamado_status_reparado chamado=%s de=%s para=%s",
                chamado.identificador, ultimoHistorico.statusNovo, ultimoHistorico.statusAnterior
            )
        }

        val statusRemotoLocal = ChamadoStatusSyncMapper.remotoParaLocal(detalheRemoto.status)
        val statusLocal = ChamadoStatusParser.parse(chamadoAtual.status)
        val codigoPublicoNovo = detalheRemoto.codigoPublico ?: chamadoAtual.codigoPublico

        // A reconciliação aceita apenas transições válidas da máquina de estados.
        // Eventos ou detalhes remotos atrasados não podem regredir o progresso local.
        val statusNovo = statusRemotoLocal?.takeIf { it != statusLocal }

        val requestOriginal = chamadoAtual.payloadCriacaoSyncJson
            ?.let { runCatching { gson.fromJson(it, CriarChamadoSyncRequest::class.java) }.getOrNull() }
        val resultadoIntegridade = chamadoIntegridadeV2.validar(
            requestOriginal = requestOriginal,
            anexosLocais = chamadoAtual.anexosLocais().map(::File),
            versaoIntegridade = detalheRemoto.versaoIntegridade,
            estadoIntegridade = detalheRemoto.estadoIntegridade,
            hashPacoteRemoto = detalheRemoto.hashPacoteMobile,
            hashDiagnosticoRemoto = detalheRemoto.hashDiagnostico,
            manifestoRemoto = detalheRemoto.manifestoAnexosUsuario,
            totalAnexosUsuario = detalheRemoto.totalAnexosUsuario,
        )
        val sequenciaRecebida = detalheRemoto.sequenciaRemota ?: 0L
        val sequenciaAceita = maxOf(chamadoAtual.sequenciaRemota, sequenciaRecebida)
        val verificadoEm =
            if (resultadoIntegridade.estado == EstadoIntegridadeLocal.VERIFICADO) agora else null

        chamadoDao.atualizarIntegridade(
            id = chamado.id,
            payloadCriacaoSyncJson = chamadoAtual.payloadCriacaoSyncJson,
            versaoIntegridade = detalheRemoto.versaoIntegridade,
            estadoIntegridade = detalheRemoto.estadoIntegridade,
            hashPacoteMobile = detalheRemoto.hashPacoteMobile,
            hashDiagnostico = detalheRemoto.hashDiagnostico,
            hashEstadoRemoto = detalheRemoto.hashEstadoRemoto,
            sequenciaRemota = sequenciaAceita,
            estadoVerificacaoIntegridade = resultadoIntegridade.estado.name,
            detalheVerificacaoIntegridade = resultadoIntegridade.detalhe,
            verificadoCompletoEm = verificadoEm,
            metricasJson = detalheRemoto.metricas?.let { gson.toJson(it) },
        )

        if (resultadoIntegridade.estado == EstadoIntegridadeLocal.VERIFICADO) {
            registrarConfirmacaoEquipeTecnicaSeNecessario(chamadoAtual, agora)
        } else if (resultadoIntegridade.estado == EstadoIntegridadeLocal.DIVERGENTE) {
            Timber.w(
                "evento=chamado_integridade_v2_divergente chamado=%s detalhe=%s",
                chamado.identificador,
                resultadoIntegridade.detalhe,
            )

            // Integridade é evidência técnica, não autoridade de status. Uma
            // divergência histórica nunca recria o chamado nem bloqueia análise,
            // respostas e transições vindas do suporte.
        }

        // Datas do backend (recebido_em / atualizado_em) espelhadas localmente.
        val recebidoEmNovo = detalheRemoto.recebidoEm ?: chamadoAtual.recebidoEmRemoto
        val atualizadoEmNovo = detalheRemoto.atualizadoEm ?: chamadoAtual.atualizadoEmRemoto

        // Análise técnica: a reconciliação é a rede de segurança caso o evento
        // ANALISE_ATUALIZADA se perca — espelha sempre que o detalhe trouxer.
        val analiseNova =
            detalheRemoto.analiseTecnica?.toString() ?: chamadoAtual.analiseTecnicaJson
        val analiseAtualizadaEmNova =
            detalheRemoto.analiseAtualizadaEm ?: chamadoAtual.analiseAtualizadaEmRemoto

        // Versão de correção declarada na análise (fluxo sem resposta técnica):
        // preenche solucaoDisponivel* para o ciclo de versão andar.
        val (versaoAnaliseNome, versaoAnaliseCodigo) = extrairVersaoCorrecao(analiseNova)
        val respostaMaisRecente = detalheRemoto.respostas
            .asSequence()
            .filter { it.visivelMobile }
            .maxByOrNull { it.criadoEm.orEmpty() }
        val respostaNova = respostaMaisRecente?.mensagem ?: chamadoAtual.resposta
        val solucaoNomeNova = respostaMaisRecente?.fixedInVersionName
            ?: chamadoAtual.solucaoDisponivelVersionName
            ?: versaoAnaliseNome
        val solucaoCodigoNovo = respostaMaisRecente?.fixedInVersionCode
            ?: chamadoAtual.solucaoDisponivelVersionCode
            ?: versaoAnaliseCodigo
        val anexosNovos = sincronizarAnexosRemotos(chamadoAtual, detalheRemoto)

        sincronizarHistoricoRespostas(chamadoAtual, detalheRemoto, agora)

        val mudouDeFato = statusNovo != null ||
                codigoPublicoNovo != chamadoAtual.codigoPublico ||
                recebidoEmNovo != chamadoAtual.recebidoEmRemoto ||
                atualizadoEmNovo != chamadoAtual.atualizadoEmRemoto ||
                analiseNova != chamadoAtual.analiseTecnicaJson ||
                analiseAtualizadaEmNova != chamadoAtual.analiseAtualizadaEmRemoto ||
                respostaNova != chamadoAtual.resposta ||
                anexosNovos != chamadoAtual.anexos ||
                solucaoNomeNova != chamadoAtual.solucaoDisponivelVersionName ||
                solucaoCodigoNovo != chamadoAtual.solucaoDisponivelVersionCode

        if (!mudouDeFato) {
            // Nada mudou: confirma a reconferência sem tocar em atualizadoEm, para não
            // reordenar a lista (ordenada por atualizadoEm) a cada resync automático.
            chamadoDao.confirmarReconferencia(chamado.id, SYNC_STATUS_SYNCED, agora)
            return
        }

        chamadoDao.atualizar(
            chamadoAtual.copy(
                status = statusNovo?.name ?: chamadoAtual.status,
                codigoPublico = codigoPublicoNovo,
                syncStatus = SYNC_STATUS_SYNCED,
                lastSyncedAt = agora,
                atualizadoEm = agora,
                recebidoEmRemoto = recebidoEmNovo,
                atualizadoEmRemoto = atualizadoEmNovo,
                analiseTecnicaJson = analiseNova,
                analiseAtualizadaEmRemoto = analiseAtualizadaEmNova,
                resposta = respostaNova,
                anexos = anexosNovos,
                solucaoDisponivelVersionName = solucaoNomeNova,
                solucaoDisponivelVersionCode = solucaoCodigoNovo,
            )
        )

        if (statusNovo != null && statusLocal != null) {
            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    id = 0,
                    chamadoId = chamado.id,
                    chamadoIdentificador = chamado.identificador,
                    statusAnterior = statusLocal.name,
                    statusNovo = statusNovo.name,
                    mensagem = "Chamado enviado e confirmado com a equipe técnica.",
                    autor = "Sistema",
                    criadoEm = agora,
                )
            )
        }
    }

    private suspend fun sincronizarHistoricoRespostas(
        chamado: ChamadoEntity,
        detalheRemoto: br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoRemotoDetalheDto,
        agora: String,
    ) {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=sincronizarHistoricoRespostas")
        val historicoExistente = chamadoDao.buscarHistorico(chamado.id)
        detalheRemoto.respostas
            .filter { it.visivelMobile }
            .sortedBy { it.criadoEm.orEmpty() }
            .forEach { resposta ->
                val mensagem = "RESPOSTA_SUPORTE: ${
                    resposta.titulo.orEmpty().ifBlank { "Resposta técnica" }
                }\n${resposta.mensagem}"
                if (historicoExistente.any { it.autor == "Equipe de suporte" && it.mensagem == mensagem }) {
                    return@forEach
                }
                val statusNovo = resposta.statusResultante
                    ?.let(ChamadoStatusSyncMapper::remotoParaLocal)
                    ?.name
                    ?: chamado.status
                chamadoDao.inserirHistorico(
                    HistoricoChamadoEntity(
                        id = 0,
                        chamadoId = chamado.id,
                        chamadoIdentificador = chamado.identificador,
                        statusAnterior = chamado.status,
                        statusNovo = statusNovo,
                        mensagem = mensagem,
                        autor = "Equipe de suporte",
                        criadoEm = resposta.criadoEm ?: agora,
                    )
                )
            }
    }

    private suspend fun sincronizarAnexosRemotos(
        chamado: ChamadoEntity,
        detalheRemoto: br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoRemotoDetalheDto,
    ): String? {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=sincronizarAnexosRemotos")
        val caminhos = chamado.anexosLocais().toMutableList()
        val remoteId = chamado.remoteId ?: return chamado.anexos
        val pasta = File(context.filesDir, "chamados/${chamado.identificador}/retorno_backend")

        detalheRemoto.anexos
            .filterNot { it.origem.equals("MOBILE", ignoreCase = true) }
            .forEach { anexo ->
                val nomeSeguro = anexo.nomeOriginal
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                    .take(120)
                    .ifBlank { "anexo" }
                val destino = File(pasta, "${anexo.id}_$nomeSeguro")
                if (!destino.isFile) {
                    runCatching {
                        val response = apiService.baixarAnexo(remoteId, anexo.id)
                        val body = response.body()
                        if (!response.isSuccessful || body == null) {
                            throw IOException(textoTecnico("Download do anexo ${anexo.id} falhou: HTTP ${response.code()}"))
                        }
                        pasta.mkdirs()
                        val temporario = File(pasta, ".${anexo.id}.download")
                        body.byteStream().use { entrada ->
                            temporario.outputStream().use { saida -> entrada.copyTo(saida) }
                        }
                        val checksumEsperado = anexo.checksumSha256?.takeIf { it.isNotBlank() }
                        if (checksumEsperado != null) {
                            val checksumRecebido = MessageDigest.getInstance("SHA-256")
                                .digest(temporario.readBytes())
                                .joinToString("") { "%02x".format(it) }
                            if (!checksumRecebido.equals(checksumEsperado, ignoreCase = true)) {
                                temporario.delete()
                                throw IOException(textoTecnico("Checksum inválido no anexo remoto ${anexo.id}"))
                            }
                        }
                        if (!temporario.renameTo(destino)) {
                            temporario.copyTo(destino, overwrite = true)
                            temporario.delete()
                        }
                    }.onFailure {
                        Timber.w(
                            it,
                            "Falha ao baixar anexo remoto %s do chamado %s",
                            anexo.id,
                            chamado.identificador
                        )
                    }
                }
                if (destino.isFile && destino.absolutePath !in caminhos) {
                    caminhos += destino.absolutePath
                }
            }

        return caminhos.takeIf { it.isNotEmpty() }?.let(gson::toJson)
    }

    private fun mensagemHistoricoStatusRemoto(status: StatusChamado): String =
        when (status) {
            StatusChamado.ENVIADO_PARA_EQUIPE ->
                "Chamado enviado e confirmado com a equipe técnica."

            StatusChamado.EM_ANALISE ->
                "O chamado está em análise pela equipe técnica."

            StatusChamado.AGUARDANDO_USUARIO ->
                "A equipe técnica solicitou informações adicionais."

            StatusChamado.RESPONDIDO_PELO_USUARIO ->
                "A resposta do usuário foi registrada pela equipe técnica."

            StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ->
                "A equipe técnica informou que a solução foi preparada e aguarda versão."

            StatusChamado.AGUARDANDO_VALIDACAO_USUARIO ->
                "A versão com a solução está disponível para teste."

            StatusChamado.REABERTO ->
                "O chamado foi reaberto para nova análise."

            StatusChamado.RESOLVIDO ->
                "O chamado foi concluído."

            StatusChamado.CANCELADO ->
                "O chamado foi cancelado."

            StatusChamado.ABERTO,
            StatusChamado.PACOTE_EXPORTADO ->
                "Status do chamado atualizado."
        }

    private suspend fun registrarConfirmacaoEquipeTecnicaSeNecessario(
        chamado: ChamadoEntity,
        agora: String,
    ) {
        val mensagem =
            "SYNC_CONFIRMACAO_EQUIPE_TECNICA: chamado sincronizado, validado por hash e confirmado com a equipe técnica."

        val jaRegistrado = chamadoDao.buscarHistorico(chamado.id).any { historico ->
            historico.mensagem == mensagem && historico.statusNovo == chamado.status
        }
        if (jaRegistrado) return

        chamadoDao.inserirHistorico(
            HistoricoChamadoEntity(
                id = 0,
                chamadoId = chamado.id,
                chamadoIdentificador = chamado.identificador,
                statusAnterior = chamado.status,
                statusNovo = chamado.status,
                mensagem = mensagem,
                autor = "Sistema",
                criadoEm = agora,
            )
        )
    }


    /**
     * Versão de correção declarada na análise técnica
     * (`resolution.fixedInVersionName/Code`) — par (nome, código).
     */
    private fun extrairVersaoCorrecao(analiseJson: String?): Pair<String?, Int?> {
        if (analiseJson.isNullOrBlank()) return null to null
        return runCatching {
            val resolution = gson.fromJson(analiseJson, com.google.gson.JsonObject::class.java)
                ?.getAsJsonObject("resolution")
                ?: return null to null

            val nome = resolution.get("fixedInVersionName")
                ?.takeIf { it.isJsonPrimitive }
                ?.asString
                ?.takeIf { it.isNotBlank() }
            val codigo = resolution.get("fixedInVersionCode")
                ?.takeIf { it.isJsonPrimitive }
                ?.asInt
                ?.takeIf { it > 0 }

            nome to codigo
        }.getOrDefault(null to null)
    }

    /** Converte o LocalDateTime local (sem zona) para instante ISO exato no fuso do aparelho. */
    private fun paraInstantIso(valor: String?): String? {
        if (valor.isNullOrBlank()) return null
        return runCatching {
            LocalDateTime.parse(valor)
                .atZone(java.time.ZoneId.systemDefault())
                .toInstant()
                .toString()
        }.getOrElse { valor }
    }

    private fun calcularSha256(arquivo: File): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        arquivo.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var bytesRead = input.read(buffer)
            while (bytesRead >= 0) {
                if (bytesRead > 0) digest.update(buffer, 0, bytesRead)
                bytesRead = input.read(buffer)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    override suspend fun enfileirarReabertura(chamadoLocalId: Long, motivo: String?) {
        outboxDao.inserir(
            ChamadoSyncOutboxEntity(
                chamadoLocalId = chamadoLocalId,
                operation = ChamadoSyncOutboxEntity.OP_REABRIR,
                payload = gson.toJson(ReabrirChamadoSyncRequest(motivo)),
                idempotencyKey = novaIdempotencyKey(ChamadoSyncOutboxEntity.OP_REABRIR),
            )
        )
    }

    override suspend fun enfileirarCancelamento(
        chamadoLocalId: Long,
        motivo: String?,
    ) {
        outboxDao.inserir(
            ChamadoSyncOutboxEntity(
                chamadoLocalId = chamadoLocalId,
                operation =
                    ChamadoSyncOutboxEntity.OP_CANCELAR,
                payload = gson.toJson(
                    CancelarChamadoRequest(
                        motivo = motivo
                            ?.trim()
                            ?.ifBlank { null },
                    )
                ),
                idempotencyKey = novaIdempotencyKey(
                    ChamadoSyncOutboxEntity.OP_CANCELAR
                ),
            )
        )
    }

    override suspend fun sincronizarVersaoInstalada(
        chamadoLocalId: Long,
    ): Result<StatusChamado> {
        Timber.i("evento=chamado_sync_repo_operacao_inicio func=sincronizarVersaoInstalada")
        val chamado = chamadoDao.buscarPorId(chamadoLocalId)
            ?: return Result.failure(
                IllegalArgumentException(
                    textoTecnico("Chamado não encontrado.")
                )
            )

        val fixedInVersionCode =
            chamado.solucaoDisponivelVersionCode
                ?: return Result.failure(
                    IllegalStateException(
                        textoTecnico("Build da correção não informado.")
                    )
                )

        if (
            BuildConfig.VERSION_CODE <
            fixedInVersionCode
        ) {
            return Result.success(
                StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO
            )
        }

        // Offline-first: a confirmação entra na outbox como as demais operações
        // e tenta subir imediatamente; sem rede, o WorkManager reenvia depois.
        val item = enfileirarVersaoSeAusente(chamado.id)
            ?: return statusAtualComoResultado(chamado)

        return try {
            enviarVersaoInstalada(item, chamado)
            statusAtualComoResultado(chamado)
        } catch (error: IOException) {
            Timber.i(
                "Versão instalada de %s aguardando rede na outbox",
                chamado.identificador,
            )
            statusAtualComoResultado(chamado)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    override suspend fun enfileirarConfirmacoesDeVersaoInstalada(): Int {
        val corrigidos = chamadoDao
            .buscarCorrecoesAguardandoReleaseDisponiveis(BuildConfig.VERSION_CODE)

        var enfileirados = 0
        corrigidos.forEach { chamado ->
            // enviarVersaoInstalada revalida o build antes de enviar; aqui só
            // garante que a confirmação está na fila.
            if (enfileirarVersaoSeAusente(chamado.id) != null) enfileirados++
        }

        if (enfileirados > 0) {
            Timber.i(
                "evento=chamado_versao_instalada_detectada build=%d chamados=%d",
                BuildConfig.VERSION_CODE,
                enfileirados,
            )
        }

        return enfileirados
    }

    private suspend fun statusAtualComoResultado(
        chamado: ChamadoEntity,
    ): Result<StatusChamado> {
        val atual = chamadoDao.buscarPorId(chamado.id) ?: chamado
        val status = ChamadoStatusParser.parse(atual.status)
            ?: StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO
        return Result.success(status)
    }

    /**
     * Enfileira a confirmação de versão instalada, se ainda não houver uma
     * pendente. Devolve o item da fila (existente ou recém-criado).
     */
    private suspend fun enfileirarVersaoSeAusente(
        chamadoLocalId: Long,
    ): ChamadoSyncOutboxEntity? {
        val existente = outboxDao.listarPorChamado(chamadoLocalId)
            .firstOrNull { it.operation == ChamadoSyncOutboxEntity.OP_VERSAO }
        if (existente != null) return existente

        val id = outboxDao.inserir(
            ChamadoSyncOutboxEntity(
                chamadoLocalId = chamadoLocalId,
                operation = ChamadoSyncOutboxEntity.OP_VERSAO,
                idempotencyKey = novaIdempotencyKey(ChamadoSyncOutboxEntity.OP_VERSAO),
            )
        )
        return outboxDao.buscarPorId(id)
    }

    private suspend fun enviarVersaoInstalada(
        item: ChamadoSyncOutboxEntity,
        chamado: ChamadoEntity,
    ): Boolean {
        val remoteId = chamado.remoteId ?: return false.also {
            garantirCriacaoAntesDasDemaisOperacoes(chamado)
        }

        val fixedInVersionCode = chamado.solucaoDisponivelVersionCode
        if (fixedInVersionCode == null || BuildConfig.VERSION_CODE < fixedInVersionCode) {
            // O build atual ainda não contém a correção: a operação não se aplica.
            outboxDao.excluir(item)
            return false
        }

        val response = apiService.informarVersaoInstalada(
            remoteId = remoteId,
            idempotencyKey = item.idempotencyKey,
            request = VersaoInstaladaChamadoRequest(
                appVersionName = BuildConfig.VERSION_NAME,
                appBuild = BuildConfig.VERSION_CODE,
            ),
        )

        if (response.code() == 400) {
            // Backend recusou a transição (build não permite validação):
            // definitivo para este build, sem marcar o chamado como ERROR.
            outboxDao.excluir(item)
            return false
        }

        val body = response.body()

        if (!response.isSuccessful || body == null) {
            return tratarFalhaHttp(item, chamado, response)
        }

        val statusLocal = ChamadoStatusSyncMapper.remotoParaLocal(body.status)
        val agora = LocalDateTime.now().toString()

        if (statusLocal != null && chamado.status != statusLocal.name) {
            chamadoDao.atualizarStatus(chamado.id, statusLocal.name, agora)

            if (body.transicaoRealizada) {
                chamadoDao.inserirHistorico(
                    HistoricoChamadoEntity(
                        id = 0,
                        chamadoId = chamado.id,
                        chamadoIdentificador = chamado.identificador,
                        statusAnterior = chamado.status,
                        statusNovo = statusLocal.name,
                        mensagem = "VERSAO_INSTALADA_CONFIRMADA: build " +
                                BuildConfig.VERSION_CODE,
                        autor = "Sistema",
                        criadoEm = agora,
                    )
                )
            }
        }

        chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_SYNCED)
        outboxDao.excluir(item)
        Timber.i(
            "evento=chamado_enviado_backend acao=versao_instalada chamado=%s remoteId=%s",
            chamado.identificador, remoteId
        )
        return true
    }

    override suspend fun enfileirarValidacao(
        chamadoLocalId: Long,
        resolvido: Boolean,
        comentario: String?
    ) {
        outboxDao.inserir(
            ChamadoSyncOutboxEntity(
                chamadoLocalId = chamadoLocalId,
                operation = ChamadoSyncOutboxEntity.OP_VALIDACAO,
                payload = gson.toJson(CriarValidacaoSyncRequest(resolvido, comentario)),
                idempotencyKey = novaIdempotencyKey(ChamadoSyncOutboxEntity.OP_VALIDACAO),
            )
        )
    }

    override suspend fun enfileirarMensagem(chamadoLocalId: Long, texto: String) {
        outboxDao.inserir(
            ChamadoSyncOutboxEntity(
                chamadoLocalId = chamadoLocalId,
                operation = ChamadoSyncOutboxEntity.OP_MENSAGEM,
                payload = gson.toJson(MensagemUsuarioSyncRequest(texto)),
                idempotencyKey = novaIdempotencyKey(ChamadoSyncOutboxEntity.OP_MENSAGEM),
            )
        )
    }

    private fun novaIdempotencyKey(operation: String): String = "$operation:${UUID.randomUUID()}"

    override suspend fun existePendencia(): Boolean = outboxDao.contarPendentes() > 0

    override fun observarPendentes(): kotlinx.coroutines.flow.Flow<Int> =
        outboxDao.observarPendentes()

    override fun observarPendentes(chamadoLocalId: Long): kotlinx.coroutines.flow.Flow<Int> =
        outboxDao.observarPendentesPorChamado(chamadoLocalId)

    override suspend fun contarChamadosAtivos(): Int = chamadoDao.contarAtivos()
}
