// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/ChamadoSyncRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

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
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoAnexoOutboxPayload
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoDiagnosticoSegurancaDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarChamadoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarValidacaoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarValidacaoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.DispositivoInfoSyncDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.MensagemUsuarioSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ReabrirChamadoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.RegistrarDispositivoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.SyncEventoDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.construirDiagnosticoChamado
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.toJsonObject
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoDeviceInfoCollector
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncEventoAplicado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.util.ChamadoStatusSyncMapper
import br.com.tlmacedo.meuponto.util.logging.AppLogCollector
import br.com.tlmacedo.meuponto.util.security.ChamadoSyncHasher
import com.google.gson.Gson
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
    private val chamadoDao: ChamadoDao,
    private val outboxDao: ChamadoSyncOutboxDao,
    private val apiService: ChamadoApiService,
    private val syncPreferences: ChamadoSyncPreferences,
    private val gson: Gson,
    private val deviceInfoCollector: ChamadoDeviceInfoCollector,
    private val appLogCollector: AppLogCollector,
    private val syncHasher: ChamadoSyncHasher,
) : ChamadoSyncRepository {

    companion object {
        private const val SYNC_STATUS_PENDING = "PENDING"
        private const val SYNC_STATUS_SYNCED = "SYNCED"
        private const val SYNC_STATUS_ERROR = "ERROR"
        private const val TAMANHO_LOTE_BOOTSTRAP = 50
        private const val MAX_PAGINAS_POR_CICLO = 20
    }

    override val habilitado: Boolean
        get() = BuildConfig.CHAMADO_API_BASE_URL.isNotBlank() || syncPreferences.possuiTokens

    override suspend fun garantirDispositivoRegistrado(): Result<Unit> {
        if (!habilitado) return Result.failure(IllegalStateException("Sync de chamados desabilitado."))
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
                return Result.failure(IOException("Registro do dispositivo falhou: HTTP ${response.code()}"))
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
                    ChamadoSyncOutboxEntity.OP_VALIDACAO -> enviarValidacao(item, chamado)
                    ChamadoSyncOutboxEntity.OP_MENSAGEM -> enviarMensagem(item, chamado)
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
        val response = apiService.criarChamado(
            CriarChamadoSyncRequest(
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
            )
        )

        val body = response.body()

        if (!response.isSuccessful || body == null) {
            return tratarFalhaHttp(item, chamado, response)
        }

        vincularChamadoRemoto(chamado, body.id, body.codigoPublico, body.status)
        outboxDao.excluir(item)
        Timber.i(
            "evento=chamado_enviado_backend acao=criacao chamado=%s remoteId=%s codigoPublico=%s",
            chamado.identificador, body.id, body.codigoPublico
        )
        return true
    }

    private suspend fun enviarAnexo(
        item: ChamadoSyncOutboxEntity,
        chamado: ChamadoEntity,
    ): Boolean {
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

        chamadoDao.atualizarSyncStatus(chamado.id, SYNC_STATUS_SYNCED)
        outboxDao.excluir(item)
        Timber.i(
            "evento=chamado_enviado_backend acao=reabertura chamado=%s remoteId=%s",
            chamado.identificador, remoteId
        )
        return true
    }

    private suspend fun enviarMensagem(
        item: ChamadoSyncOutboxEntity,
        chamado: ChamadoEntity
    ): Boolean {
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

        val response = apiService.criarValidacao(remoteId, request)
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
        val erro = "HTTP ${response.code()}: ${response.errorBody()?.string()?.take(300)}"

        if (response.code() in 500..599) {
            throw IOException(erro)
        }

        if (response.code() == 404 && item.operation != ChamadoSyncOutboxEntity.OP_CREATE) {
            Timber.w(
                "Operação %s do chamado %s recebeu 404; reconstruindo fila para recriar e repetir ações pendentes",
                item.operation,
                chamado.identificador,
            )
            reconstruirFilaParaRecriacao(chamado)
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
        val registro = garantirDispositivoRegistrado()
        if (registro.isFailure) return Result.failure(registro.exceptionOrNull()!!)

        val aplicados = mutableListOf<ChamadoSyncEventoAplicado>()

        return try {
            var paginas = 0

            while (paginas < MAX_PAGINAS_POR_CICLO) {
                val response = apiService.sync(cursor = syncPreferences.syncCursor)
                val body = response.body()

                if (!response.isSuccessful || body == null) {
                    return Result.failure(IOException("Sync falhou: HTTP ${response.code()}"))
                }

                body.eventos.forEach { evento ->
                    aplicarEvento(evento)?.let { aplicados.add(it) }
                }

                // Só avança o cursor depois de persistir os eventos da página.
                syncPreferences.syncCursor = body.proximoCursor

                if (!body.temMais) break
                paginas++
            }

            Result.success(aplicados)
        } catch (e: Exception) {
            Timber.w(e, "Erro no sync incremental de chamados")
            Result.failure(e)
        }
    }

    private suspend fun aplicarEvento(evento: SyncEventoDto): ChamadoSyncEventoAplicado? {
        val chamado = chamadoDao.buscarPorRemoteId(evento.chamadoId)
            ?: evento.codigoLocal?.let { chamadoDao.buscarPorIdentificador(it) }
            ?: return null.also {
                Timber.d(
                    "Evento %d ignorado: chamado remoto %s sem par local (codigoLocal=%s)",
                    evento.id,
                    evento.chamadoId,
                    evento.codigoLocal
                )
            }

        val agora = LocalDateTime.now().toString()

        return when (evento.tipo) {
            SyncEventoDto.TIPO_STATUS_ALTERADO -> {
                val statusRemoto = evento.payload?.get("status")?.asString ?: return null
                val statusLocal =
                    ChamadoStatusSyncMapper.remotoParaLocal(statusRemoto) ?: return null

                if (statusLocal.name == chamado.status) return null

                chamadoDao.atualizarStatus(chamado.id, statusLocal.name, agora)
                chamadoDao.inserirHistorico(
                    HistoricoChamadoEntity(
                        id = 0,
                        chamadoId = chamado.id,
                        chamadoIdentificador = chamado.identificador,
                        statusAnterior = chamado.status,
                        statusNovo = statusLocal.name,
                        mensagem = "Status atualizado pela equipe de suporte.",
                        autor = "Equipe de suporte",
                        criadoEm = agora,
                    )
                )

                ChamadoSyncEventoAplicado(
                    chamadoLocalId = chamado.id,
                    identificador = chamado.identificador,
                    tipo = evento.tipo,
                    statusAnterior = runCatching { StatusChamado.valueOf(chamado.status) }.getOrNull(),
                    statusNovo = statusLocal,
                )
            }

            SyncEventoDto.TIPO_RESPOSTA_CRIADA -> {
                val respostaId = evento.payload?.get("respostaId")?.asString
                val resposta = buscarRespostaRemota(chamado, respostaId) ?: return null

                chamadoDao.inserirHistorico(
                    HistoricoChamadoEntity(
                        id = 0,
                        chamadoId = chamado.id,
                        chamadoIdentificador = chamado.identificador,
                        statusAnterior = null,
                        statusNovo = chamado.status,
                        mensagem = "RESPOSTA_SUPORTE: ${
                            resposta.titulo.orEmpty().ifBlank { "Resposta técnica" }
                        }\n${resposta.mensagem}",
                        autor = "Equipe de suporte",
                        criadoEm = agora,
                    )
                )

                chamadoDao.atualizar(
                    chamado.copy(
                        resposta = resposta.mensagem,
                        lastSyncedAt = agora,
                    )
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
                            BootstrapItemDto(
                                codigoLocal = chamado.identificador,
                                titulo = chamado.titulo,
                                descricao = chamado.descricao,
                                categoria = chamado.categoria,
                                prioridade = chamado.prioridade,
                                statusLocal = chamado.status,
                                criadoEmLocal = chamado.criadoEm,
                                app = AppInfoSyncDto(
                                    versao = BuildConfig.VERSION_NAME,
                                    build = BuildConfig.VERSION_CODE
                                ),
                                diagnostico = montarDiagnostico(chamado),
                            )
                        }
                    )
                )

                val body = response.body()
                    ?: throw IOException("Bootstrap falhou: HTTP ${response.code()}")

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

            chamadoDao.listarComVinculoRemoto().forEach { chamado ->
                val remoteId = chamado.remoteId ?: return@forEach
                val response = runCatching { apiService.buscarChamado(remoteId) }
                    .getOrElse {
                        Timber.w(it, "Falha ao reconferir chamado remoto %s", chamado.identificador)
                        return@forEach
                    }

                when {
                    response.code() == 404 -> {
                        reconstruirFilaParaRecriacao(chamado)
                        ajustes++
                    }

                    !response.isSuccessful -> {
                        Timber.w(
                            "Reconferência ignorada para %s: HTTP %d",
                            chamado.identificador,
                            response.code(),
                        )
                    }

                    response.body() == null -> {
                        Timber.w("Reconferência sem corpo para %s", chamado.identificador)
                    }

                    else -> {
                        reconciliarChamadoComRemoto(chamado, response.body()!!)
                        ajustes++
                    }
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

            Result.success(ajustes)
        } catch (e: Exception) {
            Timber.w(e, "Erro ao executar reconferência recorrente dos chamados")
            Result.failure(e)
        }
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
        val statusAtual = runCatching { StatusChamado.valueOf(chamado.status) }.getOrNull()

        if (statusLocal != null && statusAtual != null &&
            ChamadoStatusSyncMapper.isPuramenteLocal(statusAtual) && statusLocal != statusAtual
        ) {
            chamadoDao.atualizarStatus(chamado.id, statusLocal.name, agora)
            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    id = 0,
                    chamadoId = chamado.id,
                    chamadoIdentificador = chamado.identificador,
                    statusAnterior = chamado.status,
                    statusNovo = statusLocal.name,
                    mensagem = "Chamado recebido pela equipe de suporte.",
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
        val statusAnterior = runCatching { StatusChamado.valueOf(chamado.status) }.getOrNull()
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
        val statusNovo = ChamadoStatusSyncMapper.remotoParaLocal(detalheRemoto.status)
        val statusAnterior = runCatching { StatusChamado.valueOf(chamado.status) }.getOrNull()
        val codigoPublicoNovo = detalheRemoto.codigoPublico ?: chamado.codigoPublico

        val mudouDeFato = (statusNovo != null && statusNovo != statusAnterior) ||
                codigoPublicoNovo != chamado.codigoPublico

        // Verificação real de completude: só marca `verificadoCompletoEm` quando o
        // backend, no próprio round-trip que acabamos de fazer, confirma ter tanto o
        // diagnóstico (device info/logs/segurança) quanto todos os anexos enviados —
        // nunca com base só em `syncStatus`, que só prova "a última chamada teve sucesso".
        val diagnosticoPresente =
            detalheRemoto.diagnostico != null && detalheRemoto.diagnostico.size() > 0
        val anexosLocalCount = chamado.anexosLocais().size
        val anexosOk = detalheRemoto.totalAnexos >= anexosLocalCount
        val completo = diagnosticoPresente && anexosOk
        if (completo) {
            chamadoDao.marcarVerificadoCompleto(chamado.id, agora)
            Timber.i(
                "evento=chamado_verificado_completo chamado=%s remoteId=%s totalAnexos=%d",
                chamado.identificador, chamado.remoteId, detalheRemoto.totalAnexos
            )
        }

        if (!mudouDeFato) {
            // Nada mudou: confirma a reconferência sem tocar em atualizadoEm, para não
            // reordenar a lista (ordenada por atualizadoEm) a cada resync automático.
            chamadoDao.confirmarReconferencia(chamado.id, SYNC_STATUS_SYNCED, agora)
            return
        }

        chamadoDao.atualizar(
            chamado.copy(
                status = statusNovo?.name ?: chamado.status,
                codigoPublico = codigoPublicoNovo,
                syncStatus = SYNC_STATUS_SYNCED,
                lastSyncedAt = agora,
                atualizadoEm = agora,
            )
        )

        if (statusNovo != null && statusAnterior != null && statusNovo != statusAnterior) {
            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    id = 0,
                    chamadoId = chamado.id,
                    chamadoIdentificador = chamado.identificador,
                    statusAnterior = statusAnterior.name,
                    statusNovo = statusNovo.name,
                    mensagem = "Status reconciliado com o backend durante a reconferência automática.",
                    autor = "Sistema",
                    criadoEm = agora,
                )
            )
        }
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

    override suspend fun contarChamadosAtivos(): Int = chamadoDao.contarAtivos()
}
