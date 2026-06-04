// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/ChamadoRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.data.mapper.toEntity
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoApiService
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.AvaliacaoRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarChamadoRequest
import br.com.tlmacedo.meuponto.domain.model.chamado.AvaliacaoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.util.security.ChamadoSyncHasher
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
    private val syncHasher: ChamadoSyncHasher
) : ChamadoRepository {

    override fun observarTodos(): Flow<List<Chamado>> = flow {
        promoverCorrecoesDisponiveisParaAguardandoTeste()
        emitAll(
            chamadoDao.observarTodos()
                .map { list -> list.map { it.toDomain() } }
        )
    }

    override fun observarTodosPorUsuario(usuarioEmail: String): Flow<List<Chamado>> = flow {
        promoverCorrecoesDisponiveisParaAguardandoTeste()
        emitAll(
            chamadoDao.observarTodosPorUsuario(usuarioEmail)
                .map { list -> list.map { it.toDomain() } })
    }

    override fun observarPorId(id: Long): Flow<Chamado?> =
        chamadoDao.observarPorId(id).map { it?.toDomain() }

    override fun observarHistorico(chamadoId: Long): Flow<List<HistoricoChamado>> =
        chamadoDao.observarHistorico(chamadoId).map { list -> list.map { it.toDomain() } }

    override suspend fun criar(chamado: Chamado, anexos: List<Uri>): Result<Chamado> {
        val paths = copiarAnexosParaStorage(chamado.identificador, anexos)
        val chamadoComAnexos = chamado.copy(
            anexos = if (paths.isNotEmpty()) ArrayList(paths) else null
        )
        return criarChamado(chamadoComAnexos)
    }

    private fun copiarAnexosParaStorage(identificador: String, uris: List<Uri>): List<String> {
        val dir = File(context.filesDir, "chamados/$identificador").also { it.mkdirs() }
        return uris.mapIndexedNotNull { index, uri ->
            runCatching {
                val nome = resolverNomeArquivo(uri) ?: "anexo_${index + 1}"
                val destino = File(dir, nome)
                context.contentResolver.openInputStream(uri)?.use { entrada ->
                    destino.outputStream().use { saida -> entrada.copyTo(saida) }
                }
                destino.absolutePath
            }.onFailure { e ->
                Timber.e(e, "Erro ao copiar anexo $uri para storage interno")
            }.getOrNull()
        }
    }

    private fun resolverNomeArquivo(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    override suspend fun atualizarStatus(
        chamadoId: Long,
        novoStatus: StatusChamado,
        mensagem: String
    ): Result<Chamado> {
        return try {
            val agora = LocalDateTime.now().toString()
            val chamado = chamadoDao.buscarPorId(chamadoId)
                ?: return Result.failure(Exception("Chamado não encontrado"))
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
            else Result.failure(Exception("Chamado não encontrado após atualização"))
        } catch (e: Exception) {
            Timber.e(e, "Erro ao atualizar status do chamado")
            Result.failure(e)
        }
    }

    override suspend fun salvarAvaliacao(
        chamadoId: Long,
        avaliacao: AvaliacaoChamado
    ): Result<Unit> {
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
        return sincronizarStatus(identificador)
    }

    override suspend fun buscarPorId(id: Long): Chamado? =
        chamadoDao.buscarPorId(id)?.toDomain()

    override suspend fun buscarHistorico(chamadoId: Long): List<HistoricoChamado> =
        chamadoDao.buscarHistorico(chamadoId).map { it.toDomain() }

    override suspend fun buscarPorIdentificador(identificador: String): Chamado? =
        chamadoDao.buscarPorIdentificador(identificador)?.toDomain()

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
    private suspend fun promoverCorrecoesDisponiveisParaAguardandoTeste() {
        val agora = LocalDateTime.now().toString()
        val disponiveis =
            chamadoDao.buscarCorrecoesAguardandoReleaseDisponiveis(BuildConfig.VERSION_CODE)
        if (disponiveis.isEmpty()) return

        disponiveis.forEach { chamado ->
            if (chamado.status == StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE.name) return@forEach

            chamadoDao.atualizarStatus(
                id = chamado.id,
                status = StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE.name,
                atualizadoEm = agora
            )

            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    id = 0,
                    chamadoId = chamado.id,
                    chamadoIdentificador = chamado.identificador,
                    statusAnterior = chamado.status,
                    statusNovo = StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE.name,
                    mensagem = "SOLUCAO_INSTALADA_DETECTADA: a versão instalada (${BuildConfig.VERSION_NAME}) já contém a correção informada pela equipe. Teste o comportamento e feche o chamado apenas se estiver realmente resolvido.",
                    autor = "Sistema",
                    criadoEm = agora
                )
            )
        }
    }

    override suspend fun listarChamadosComSolucaoDisponivelNaoAlertados(versionCode: Int): List<Chamado> {
        promoverCorrecoesDisponiveisParaAguardandoTeste()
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
        return try {
            // Salva localmente primeiro e captura o ID gerado pelo Room
            val localId = chamadoDao.inserir(chamado.toEntity())
            val chamadoComId = chamado.copy(id = localId)

            // Envia para a API
            val request = CriarChamadoRequest(
                titulo = chamadoComId.titulo,
                descricao = chamadoComId.descricao,
                passosParaReproduzir = chamadoComId.passosParaReproduzir,
                deviceInfo = chamadoComId.deviceInfo,
                categoria = chamadoComId.categoria,
                prioridade = chamadoComId.prioridade,
                empregoId = chamadoComId.empregoId,
                usuarioEmail = chamadoComId.usuarioEmail,
                usuarioNome = chamadoComId.usuarioNome
            )

            val response = chamadoApiService.criarChamado(request)
            val finalIdentificador = if (response.isSuccessful) {
                response.body()!!.identificador
            } else {
                Timber.w("Falha ao criar chamado na API: ${response.code()}")
                chamadoComId.identificador
            }

            // Gerar tokenSync com o identificador final (pode ser o da API ou o local)
            val tokenSync = syncHasher.gerarTokenSync(
                identificador = finalIdentificador,
                email = chamadoComId.usuarioEmail,
                criadoEm = chamadoComId.criadoEm.toString()
            )

            val chamadoFinal = chamadoComId.copy(
                identificador = finalIdentificador,
                tokenSync = tokenSync,
                sequenciaSync = 0  // 0 = nenhuma resposta importada ainda
            )
            chamadoDao.atualizar(chamadoFinal.toEntity())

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
        return try {
            val response = chamadoApiService.buscarChamado(id)
            if (response.isSuccessful) {
                val chamadoRemoto = response.body()!!.toDomain()
                // Busca se já existe localmente para manter o ID interno
                val existente = chamadoDao.buscarPorIdentificador(id)
                val entityParaSalvar = chamadoRemoto.copy(id = existente?.id ?: 0).toEntity()

                if (existente != null) {
                    chamadoDao.atualizar(entityParaSalvar)
                } else {
                    chamadoDao.inserir(entityParaSalvar)
                }

                Result.success(chamadoRemoto)
            } else {
                Result.failure(Exception("Erro HTTP ${response.code()}"))
            }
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
            val request = AvaliacaoRequest(nota = nota, comentario = comentario)
            val response = chamadoApiService.avaliarChamado(id, request)
            if (response.isSuccessful) {
                // Se enviou para a API com sucesso, atualiza localmente se encontrar pelo identificador
                val existente = chamadoDao.buscarPorIdentificador(id)
                if (existente != null) {
                    salvarAvaliacao(
                        existente.id,
                        AvaliacaoChamado(
                            nota = nota,
                            comentario = comentario,
                            avaliadoEm = LocalDateTime.now()
                        )
                    )
                }
                Result.success(Unit)
            } else {
                Result.failure(Exception("Erro HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao avaliar chamado")
            Result.failure(e)
        }
    }

    override fun listarChamadosAbertos(): Flow<List<Chamado>> = flow {
        promoverCorrecoesDisponiveisParaAguardandoTeste()
        emitAll(chamadoDao.observarAbertos().map { list -> list.map { it.toDomain() } })
    }

    private fun calcularStatusPersistidoAposResposta(resposta: RespostaChamado): StatusChamado {
        if (resposta.novoStatus == StatusChamado.NAO_REPRODUZIDO) {
            return StatusChamado.AGUARDANDO_USUARIO
        }
        if (resposta.novoStatus == StatusChamado.DUPLICADO) {
            return StatusChamado.CANCELADO
        }

        val statusIndicaCorrecaoTecnica = resposta.novoStatus == StatusChamado.RESOLVIDO ||
                resposta.novoStatus == StatusChamado.FECHADO ||
                resposta.novoStatus == StatusChamado.CORRIGIDO_AGUARDANDO_RELEASE ||
                resposta.novoStatus == StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO

        val versaoAlvo = resposta.solucaoDisponivelVersionCode
        val solucaoEstaEmVersaoFutura = versaoAlvo != null && versaoAlvo > BuildConfig.VERSION_CODE
        val solucaoJaEstaInstalada = versaoAlvo != null && versaoAlvo <= BuildConfig.VERSION_CODE

        return when {
            statusIndicaCorrecaoTecnica && solucaoEstaEmVersaoFutura ->
                StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO

            statusIndicaCorrecaoTecnica && solucaoJaEstaInstalada ->
                StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE

            else -> resposta.novoStatus
        }
    }

    private fun devePreencherResolvidoEm(status: StatusChamado): Boolean {
        return status == StatusChamado.FECHADO ||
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
                ?: return Result.failure(Exception("Chamado não encontrado ao aplicar resposta."))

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
                    statusPersistido == StatusChamado.CORRIGIDO_AGUARDANDO_RELEASE ||
                    statusPersistido == StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ||
                    statusPersistido == StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE ||
                    devePreencherResolvidoEm(statusPersistido)
                ) {
                    resposta.solucaoDisponivelVersionName
                } else {
                    null
                },
                solucaoDisponivelVersionCode = if (
                    statusPersistido == StatusChamado.CORRIGIDO_AGUARDANDO_RELEASE ||
                    statusPersistido == StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ||
                    statusPersistido == StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE ||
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
                            if (resposta.novoStatus == StatusChamado.NAO_REPRODUZIDO) {
                                "RETORNO_NAO_REPRODUZIDO_RECEBIDO: ${resposta.mensagem}"
                            } else {
                                "SOLICITACAO_EQUIPE_RECEBIDA: ${resposta.mensagem}"
                            }

                        StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ->
                            "RESOLUCAO_EQUIPE_RECEBIDA: ${resposta.mensagem}"

                        StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE ->
                            "SOLUCAO_INSTALADA_DETECTADA: ${resposta.mensagem}"

                        StatusChamado.CANCELADO ->
                            if (resposta.novoStatus == StatusChamado.DUPLICADO) {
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
                Result.failure(Exception("Chamado não encontrado após aplicar resposta."))
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao aplicar resposta importada ao chamado $chamadoId")
            Result.failure(e)
        }
    }
}
