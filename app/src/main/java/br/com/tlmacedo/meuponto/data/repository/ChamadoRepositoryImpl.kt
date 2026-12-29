// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/ChamadoRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.data.mapper.toDomainOrNull
import br.com.tlmacedo.meuponto.data.mapper.toEntity
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoApiService
import br.com.tlmacedo.meuponto.domain.model.chamado.AvaliacaoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.chamado.TextoChamadoDados
import br.com.tlmacedo.meuponto.util.ChamadoStatusSyncMapper
import br.com.tlmacedo.meuponto.util.security.ChamadoSyncHasher
import br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.io.File
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChamadoRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val chamadoDao: ChamadoDao,
    private val chamadoApiService: ChamadoApiService,
    private val authRepository: AuthRepository,
    private val syncHasher: ChamadoSyncHasher,
    private val chamadoSyncRepository: ChamadoSyncRepository,
    private val chamadoSyncScheduler: ChamadoSyncScheduler
) : ChamadoRepository {
    companion object {
        private const val MAX_TAMANHO_ANEXO_BYTES = 25L * 1024L * 1024L
    }


    override fun observarTodos(): Flow<List<Chamado>> = flow {
        sincronizarCorrecoesComVersaoInstalada()
        emitAll(
            chamadoDao.observarTodos()
                .map { list -> list.map { it.toDomain() } }
        )
    }

    override fun observarTodosPorUsuario(usuarioEmail: String): Flow<List<Chamado>> = flow {
        sincronizarCorrecoesComVersaoInstalada()
        emitAll(
            chamadoDao.observarTodosPorUsuario(usuarioEmail)
                .map { list -> list.map { it.toDomain() } })
    }

    override fun observarPorId(id: Long): Flow<Chamado?> =
        chamadoDao.observarPorId(id).map { it?.toDomain() }

    override fun observarHistorico(chamadoId: Long): Flow<List<HistoricoChamado>> =
        chamadoDao.observarHistorico(chamadoId).map(::mapearHistoricoTolerante)

    override fun observarTodoHistorico(): Flow<List<HistoricoChamado>> =
        chamadoDao.observarTodoHistorico().map(::mapearHistoricoTolerante)

    override suspend fun criar(chamado: Chamado, anexos: List<Uri>): Result<Chamado> {
        Timber.i("evento=chamado_repo_operacao_inicio func=criar")
        return try {
            val paths = copiarAnexosParaStorage(chamado.identificador, anexos)
            val chamadoComAnexos = chamado.copy(
                anexos = if (paths.isNotEmpty()) ArrayList(paths) else null
            )
            criarChamado(chamadoComAnexos)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao preparar anexos do chamado")
            Result.failure(e)
        }
    }

    private fun copiarAnexosParaStorage(identificador: String, uris: List<Uri>): List<String> {
        val dir = File(context.filesDir, "chamados/$identificador").also { it.mkdirs() }
        return uris.mapIndexedNotNull { index, uri ->
            runCatching {
                val nome = resolverNomeArquivo(uri) ?: "anexo_${index + 1}"
                val tamanho = resolverTamanhoArquivo(uri)

                if (tamanho != null && tamanho > MAX_TAMANHO_ANEXO_BYTES) {
                    throw FalhaDominio(
                        TextoChamadoDados.ANEXO_ACIMA_DO_LIMITE.texto(nome, formatarTamanhoAnexoChamado(tamanho))
                    )
                }

                val destino = File(dir, nome)
                context.contentResolver.openInputStream(uri)?.use { entrada ->
                    destino.outputStream().use { saida ->
                        entrada.copyTo(saida)
                    }
                }

                if (destino.length() > MAX_TAMANHO_ANEXO_BYTES) {
                    destino.delete()
                    throw FalhaDominio(TextoChamadoDados.ANEXO_ULTRAPASSA_LIMITE.texto(nome))
                }

                destino.absolutePath
            }.onFailure { e ->
                Timber.e(e, "Erro ao copiar anexo $uri para storage interno")
                throw e
            }.getOrNull()
        }
    }

    private fun resolverNomeArquivo(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    private fun resolverTamanhoArquivo(uri: Uri): Long? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else null
                } else {
                    null
                }
            }

    private fun formatarTamanhoAnexoChamado(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return java.lang.String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f MB", mb)
    }

    override suspend fun atualizarStatus(
        chamadoId: Long,
        novoStatus: StatusChamado,
        mensagem: String
    ): Result<Chamado> {
        Timber.i("evento=chamado_repo_operacao_inicio func=atualizarStatus")
        return try {
            val agora = LocalDateTime.now().toString()
            val chamado = chamadoDao.buscarPorId(chamadoId)
                ?: return TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_AO_ATUALIZAR.texto().comoFalha()
            val usuario = authRepository.observarUsuarioLogado().firstOrNull()

            chamadoDao.atualizarStatus(chamadoId, novoStatus.name, agora)

            // Registrar no histórico local
            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    id = 0,
                    chamadoId = chamadoId,
                    chamadoIdentificador = chamado.identificador,
                    statusAnterior = chamado.status,
                    statusNovo = novoStatus.name,
                    mensagem = mensagem,
                    autor = usuario?.nome ?: "Sistema",
                    criadoEm = agora
                )
            )

            val atualizado = chamadoDao.buscarPorId(chamadoId)?.toDomain()
            if (atualizado != null) Result.success(atualizado)
            else TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_APOS_ATUALIZACAO.texto().comoFalha()
        } catch (e: Exception) {
            Timber.e(e, "Erro ao atualizar status do chamado")
            Result.failure(e)
        }
    }

    override suspend fun salvarAvaliacao(
        chamadoId: Long,
        avaliacao: AvaliacaoChamado
    ): Result<Unit> {
        Timber.i("evento=chamado_repo_operacao_inicio func=salvarAvaliacao")
        return try {
            val agora = LocalDateTime.now().toString()
            chamadoDao.registrarAvaliacao(
                id = chamadoId,
                nota = avaliacao.nota.toString(),
                comentario = avaliacao.comentario,
                avaliadoEm = avaliacao.avaliadoEm.toString(),
                atualizadoEm = agora
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao salvar avaliação local do chamado")
            Result.failure(e)
        }
    }

    override suspend fun sincronizarChamado(identificador: String): Result<Chamado> {
        Timber.i("evento=chamado_repo_operacao_inicio func=sincronizarChamado")
        return sincronizarStatus(identificador)
    }

    override suspend fun buscarPorId(id: Long): Chamado? =
        chamadoDao.buscarPorId(id)?.toDomain()

    override suspend fun buscarHistorico(chamadoId: Long): List<HistoricoChamado> =
        mapearHistoricoTolerante(chamadoDao.buscarHistorico(chamadoId))

    private fun mapearHistoricoTolerante(
        entities: List<HistoricoChamadoEntity>,
    ): List<HistoricoChamado> = entities.mapNotNull { entity ->
        entity.toDomainOrNull().also { mapped ->
            if (mapped == null) {
                Timber.w(
                    "Histórico de chamado ignorado na projeção: id=%s chamadoId=%s statusAnterior=%s statusNovo=%s criadoEm=%s",
                    entity.id,
                    entity.chamadoId,
                    entity.statusAnterior,
                    entity.statusNovo,
                    entity.criadoEm,
                )
            }
        }
    }

    override suspend fun buscarPorIdentificador(identificador: String): Chamado? =
        chamadoDao.buscarPorIdentificador(identificador)?.toDomain()

    override suspend fun contarAguardandoFechamento(): Int =
        chamadoDao.contarAguardandoFechamento()

    override suspend fun buscarChamadosComSolucaoDisponivelNaoAlertados(versionCode: Int): List<Chamado> =
        chamadoDao.buscarChamadosComSolucaoDisponivelNaoAlertados(versionCode).map { it.toDomain() }

    override suspend fun marcarUpdateAlertado(chamadoIds: List<Long>) {
        if (chamadoIds.isEmpty()) return
        val agora = LocalDateTime.now().toString()
        chamadoDao.marcarUpdateAlertado(chamadoIds, alertadoEm = agora, atualizadoEm = agora)
    }

    /**
     * Quando a versão instalada já contém a correção informada pela equipe,
     * o chamado NÃO deve ser resolvido automaticamente.
     *
     * Regra:
     * - promover para SOLUCAO_INSTALADA_AGUARDANDO_TESTE
     * - avisar o usuário para testar
     * - só fechar quando o próprio usuário confirmar manualmente
     */
    private suspend fun sincronizarCorrecoesComVersaoInstalada() {
        Timber.i("evento=chamado_repo_operacao_inicio func=sincronizarCorrecoesComVersaoInstalada")
        chamadoDao
            .buscarCorrecoesAguardandoReleaseDisponiveis(
                BuildConfig.VERSION_CODE
            )
            .forEach { chamado ->
                chamadoSyncRepository
                    .sincronizarVersaoInstalada(
                        chamado.id
                    )
                    .onFailure { error ->
                        Timber.w(
                            error,
                            "Falha ao confirmar versão instalada "
                                + "para %s",
                            chamado.identificador,
                        )
                    }
            }
    }

    override suspend fun listarChamadosComSolucaoDisponivelNaoAlertados(versionCode: Int): List<Chamado> {
        Timber.i("evento=chamado_repo_operacao_inicio func=listarChamadosComSolucaoDisponivelNaoAlertados")
        sincronizarCorrecoesComVersaoInstalada()
        return chamadoDao.buscarChamadosComSolucaoDisponivelNaoAlertados(versionCode)
            .map { it.toDomain() }
    }

    override suspend fun marcarAlertaSolucaoExibido(chamadoIds: List<Long>) {
        if (chamadoIds.isEmpty()) return
        chamadoDao.marcarAlertaSolucaoExibido(
            chamadoIds = chamadoIds.distinct(),
            exibidoEm = LocalDateTime.now().toString()
        )
    }

    override suspend fun criarChamado(chamado: Chamado): Result<Chamado> {
        Timber.i("evento=chamado_repo_operacao_inicio func=criarChamado")
        return try {
            // Salva localmente primeiro e captura o ID gerado pelo Room
            val localId = chamadoDao.inserir(chamado.toEntity())
            val chamadoComId = chamado.copy(id = localId)

            // Gerar tokenSync (usado pelo protocolo ZIP, que permanece como fallback)
            val tokenSync = syncHasher.gerarTokenSync(
                identificador = chamadoComId.identificador,
                email = chamadoComId.usuarioEmail,
                criadoEm = chamadoComId.criadoEm.toString()
            )

            val chamadoFinal = chamadoComId.copy(
                tokenSync = tokenSync,
                sequenciaSync = 0  // 0 = nenhuma resposta importada ainda
            )
            chamadoDao.atualizar(chamadoFinal.toEntity())

            // Envio ao backend via outbox: o worker faz o upload assim que houver
            // rede (offline-first — o usuário não precisa fazer nada).
            if (chamadoSyncRepository.habilitado) {
                chamadoSyncRepository.enfileirarCriacao(localId)
                chamadoFinal.anexos.orEmpty().forEach { caminho ->
                    chamadoSyncRepository.enfileirarAnexo(localId, caminho)
                }
                chamadoSyncScheduler.agendarSyncImediato()
            }

            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    id = 0,
                    chamadoId = chamadoFinal.id,
                    chamadoIdentificador = chamadoFinal.identificador,
                    statusAnterior = null,
                    statusNovo = StatusChamado.ABERTO.name,
                    mensagem = "CHAMADO_CRIADO: chamado aberto pelo usuário.",
                    autor = chamadoFinal.usuarioNome.ifBlank { "Usuário" },
                    criadoEm = chamadoFinal.criadoEm.toString()
                )
            )

            Result.success(chamadoFinal)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao criar chamado")
            Result.failure(e)
        }
    }

    override suspend fun sincronizarStatus(id: String): Result<Chamado> {
        Timber.i("evento=chamado_repo_operacao_inicio func=sincronizarStatus")
        return try {
            val existente = chamadoDao.buscarPorIdentificador(id)
                ?: return TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_LOCALMENTE.texto().comoFalha()

            val remoteId = existente.remoteId
                ?: return TextoChamadoDados.CHAMADO_NAO_SINCRONIZADO.texto().comoFalha()

            val response = chamadoApiService.buscarChamado(remoteId)
            val detalhe = response.body()

            if (!response.isSuccessful || detalhe == null) {
                return TextoChamadoDados.ERRO_HTTP.texto(response.code()).comoFalha()
            }

            val statusLocal = ChamadoStatusSyncMapper.remotoParaLocal(detalhe.status)

            if (statusLocal != null && statusLocal.name != existente.status) {
                chamadoDao.atualizarStatus(
                    existente.id,
                    statusLocal.name,
                    LocalDateTime.now().toString()
                )
            }

            val atualizado = chamadoDao.buscarPorId(existente.id)!!.toDomain()
            Result.success(atualizado)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao sincronizar status do chamado")
            Result.failure(e)
        }
    }

    override suspend fun avaliarChamado(
        id: String,
        nota: Int,
        comentario: String?
    ): Result<Unit> {
        return try {
            // Avaliação é registrada localmente; quando o chamado está vinculado ao
            // backend, sobe como validação (resolvido = nota >= 4) via outbox.
            val existente = chamadoDao.buscarPorIdentificador(id)
                ?: return TextoChamadoDados.CHAMADO_NAO_ENCONTRADO.texto().comoFalha()

            salvarAvaliacao(
                existente.id,
                AvaliacaoChamado(
                    nota = nota,
                    comentario = comentario,
                    avaliadoEm = LocalDateTime.now()
                )
            )

            if (chamadoSyncRepository.habilitado && existente.remoteId != null) {
                chamadoSyncRepository.enfileirarValidacao(
                    chamadoLocalId = existente.id,
                    resolvido = nota >= 4,
                    comentario = comentario,
                )
                chamadoSyncScheduler.agendarSyncImediato()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao avaliar chamado")
            Result.failure(e)
        }
    }

    override fun listarChamadosAbertos(): Flow<List<Chamado>> = flow {
        sincronizarCorrecoesComVersaoInstalada()
        emitAll(chamadoDao.observarAbertos().map { list -> list.map { it.toDomain() } })
    }

    private fun calcularStatusPersistidoAposResposta(resposta: RespostaChamado): StatusChamado {
        val statusIndicaCorrecaoTecnica =
            resposta.novoStatus == StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ||
                    resposta.novoStatus == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO ||
                    resposta.novoStatus == StatusChamado.RESOLVIDO

        val versaoAlvo = resposta.solucaoDisponivelVersionCode
        val solucaoEstaEmVersaoFutura = versaoAlvo != null && versaoAlvo > BuildConfig.VERSION_CODE
        val solucaoJaEstaInstalada = versaoAlvo != null && versaoAlvo <= BuildConfig.VERSION_CODE

        return when {
            statusIndicaCorrecaoTecnica && solucaoEstaEmVersaoFutura ->
                StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO

            statusIndicaCorrecaoTecnica && solucaoJaEstaInstalada ->
                StatusChamado.AGUARDANDO_VALIDACAO_USUARIO

            else -> resposta.novoStatus
        }
    }

    private fun devePreencherResolvidoEm(status: StatusChamado): Boolean {
        return status == StatusChamado.RESOLVIDO ||
                status == StatusChamado.CANCELADO
    }

    /**
     * Aplica uma resposta importada da equipe de suporte ao chamado.
     *
     * - Atualiza status, resposta, sequenciaSync e timestamps na tabela `chamados`
     * - Insere uma entrada no histórico para a mudança de status
     * - Insere uma entrada adicional para cada comentário da equipe
     * - Todas as escritas são feitas com `suspend` do Room (sem transação explícita;
     *   em caso de falha parcial o chamado pode ficar com dados inconsistentes,
     *   mas é um caso extremamente improvável e recuperável na próxima importação)
     */
    override suspend fun aplicarResposta(
        chamadoId: Long,
        resposta: RespostaChamado
    ): Result<Chamado> {
        return try {
            val agora = LocalDateTime.now().toString()
            val chamadoAtual = chamadoDao.buscarPorId(chamadoId)
                ?: return TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_AO_APLICAR_RESPOSTA.texto().comoFalha()

            val statusPersistido = calcularStatusPersistidoAposResposta(resposta)
            val resolvidoEm = if (devePreencherResolvidoEm(statusPersistido)) {
                resposta.processadoEm.toString()
            } else {
                null
            }

            // Construir texto da resposta incluindo comentários e solicitações
            val textoResposta = buildString {
                append(resposta.mensagem)
                if (resposta.comentarios.isNotEmpty()) {
                    append("\n\n📋 Comentários:\n")
                    resposta.comentarios.forEach { append("• $it\n") }
                }
                if (resposta.solicitacoes.isNotEmpty()) {
                    append("\n📎 Solicitações:\n")
                    resposta.solicitacoes.forEach { append("• $it\n") }
                }
            }.trim()

            // Atualizar o chamado de forma atômica via query targetada
            chamadoDao.aplicarRespostaImportada(
                id = chamadoId,
                status = statusPersistido.name,
                resposta = textoResposta,
                sequenciaSync = resposta.sequencia,
                atualizadoEm = agora,
                resolvidoEm = resolvidoEm,
                solucaoDisponivelVersionName = if (
                    statusPersistido == StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ||
                    statusPersistido == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO ||
                    devePreencherResolvidoEm(statusPersistido)
                ) {
                    resposta.solucaoDisponivelVersionName
                } else {
                    null
                },
                solucaoDisponivelVersionCode = if (
                    statusPersistido == StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ||
                    statusPersistido == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO ||
                    devePreencherResolvidoEm(statusPersistido)
                ) {
                    resposta.solucaoDisponivelVersionCode
                } else {
                    null
                }
            )

            // Entrada principal no histórico: mudança de status
            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    chamadoId = chamadoId,
                    chamadoIdentificador = chamadoAtual.identificador,
                    statusAnterior = chamadoAtual.status,
                    statusNovo = statusPersistido.name,
                    mensagem = when (statusPersistido) {
                        StatusChamado.AGUARDANDO_USUARIO ->
                            if (resposta.supportStatus == StatusChamado.NAO_REPRODUZIDO) {
                                "RETORNO_NAO_REPRODUZIDO_RECEBIDO: ${resposta.mensagem}"
                            } else {
                                "SOLICITACAO_EQUIPE_RECEBIDA: ${resposta.mensagem}"
                            }

                        StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ->
                            "RESOLUCAO_EQUIPE_RECEBIDA: ${resposta.mensagem}"

                        StatusChamado.AGUARDANDO_VALIDACAO_USUARIO ->
                            "SOLUCAO_INSTALADA_DETECTADA: ${resposta.mensagem}"

                        StatusChamado.CANCELADO ->
                            if (resposta.supportStatus == StatusChamado.DUPLICADO) {
                                "RETORNO_DUPLICADO_RECEBIDO: ${resposta.mensagem}"
                            } else {
                                "PACOTE_EQUIPE_IMPORTADO: [${resposta.respondidoPor}] ${resposta.mensagem}"
                            }

                        else ->
                            "PACOTE_EQUIPE_IMPORTADO: [${resposta.respondidoPor}] ${resposta.mensagem}"
                    },
                    autor = resposta.respondidoPor,
                    criadoEm = resposta.processadoEm.toString()
                )
            )

            // Entradas adicionais por comentário da equipe
            resposta.comentarios.forEachIndexed { index, comentario ->
                chamadoDao.inserirHistorico(
                    HistoricoChamadoEntity(
                        chamadoId = chamadoId,
                        chamadoIdentificador = chamadoAtual.identificador,
                        statusAnterior = resposta.novoStatus.name,
                        statusNovo = statusPersistido.name,
                        mensagem = comentario,
                        autor = resposta.respondidoPor,
                        criadoEm = resposta.processadoEm.plusSeconds(index.toLong() + 1).toString()
                    )
                )
            }

            val chamadoAtualizado = chamadoDao.buscarPorId(chamadoId)?.toDomain()
            if (chamadoAtualizado != null) {
                Result.success(chamadoAtualizado)
            } else {
                TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_APOS_APLICAR_RESPOSTA.texto().comoFalha()
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao aplicar resposta importada ao chamado $chamadoId")
            Result.failure(e)
        }
    }
}
