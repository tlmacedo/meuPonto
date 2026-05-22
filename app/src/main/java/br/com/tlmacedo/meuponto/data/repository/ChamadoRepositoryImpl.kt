// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/ChamadoRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import android.net.Uri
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
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TipoChamado
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChamadoRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val chamadoDao: ChamadoDao,
    private val chamadoApiService: ChamadoApiService,
    private val authRepository: AuthRepository
) : ChamadoRepository {

    override fun observarTodos(): Flow<List<Chamado>> =
        chamadoDao.observarTodos().map { list -> list.map { it.toDomain() } }

    override fun observarTodosPorUsuario(usuarioEmail: String): Flow<List<Chamado>> =
        chamadoDao.observarTodosPorUsuario(usuarioEmail).map { list -> list.map { it.toDomain() } }

    override fun observarPorId(id: Long): Flow<Chamado?> =
        chamadoDao.observarPorId(id).map { it?.toDomain() }

    override fun observarHistorico(chamadoId: Long): Flow<List<HistoricoChamado>> =
        chamadoDao.observarHistorico(chamadoId).map { list -> list.map { it.toDomain() } }

    override suspend fun criar(chamado: Chamado, anexos: List<Uri>): Result<Chamado> {
        val chamadoComAnexos = chamado.copy(
            anexos = if (anexos.isNotEmpty()) ArrayList(anexos.map { it.toString() }) else null
        )
        return criarChamado(chamadoComAnexos)
    }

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

    override suspend fun atualizarCamposQA(
        chamado: Chamado,
        mensagemHistorico: String
    ): Result<Chamado> {
        return try {
            val agora = LocalDateTime.now().toString()
            val anterior = chamadoDao.buscarPorId(chamado.id)
            val usuario = authRepository.observarUsuarioLogado().firstOrNull()

            chamadoDao.atualizarCamposQA(
                id = chamado.id,
                tipo = chamado.tipo?.name,
                severidade = chamado.severidade?.name,
                prioridade = chamado.prioridade.name,
                area = chamado.area,
                responsavelQA = chamado.responsavelQA,
                responsavelDev = chamado.responsavelDev,
                buildEncontrado = chamado.buildEncontrado,
                buildAlvo = chamado.buildAlvo,
                resultadoAtual = chamado.resultadoAtual,
                resultadoEsperado = chamado.resultadoEsperado,
                hipoteseInicial = chamado.hipoteseInicial,
                causaRaiz = chamado.causaRaiz,
                solucaoAplicada = chamado.solucaoAplicada,
                criteriosAceite = chamado.criteriosAceite,
                versaoCorrigida = chamado.versaoCorrigida,
                resposta = chamado.resposta,
                status = chamado.status.name,
                atualizadoEm = agora
            )

            if (anterior != null && anterior.status != chamado.status.name) {
                chamadoDao.inserirHistorico(
                    HistoricoChamadoEntity(
                        id = 0,
                        chamadoId = chamado.id,
                        chamadoIdentificador = chamado.identificador,
                        statusAnterior = anterior.status,
                        statusNovo = chamado.status.name,
                        mensagem = mensagemHistorico.ifBlank { "Status atualizado pelo QA." },
                        autor = usuario?.nome ?: "QA",
                        criadoEm = agora
                    )
                )
            }

            val atualizado = chamadoDao.buscarPorId(chamado.id)?.toDomain()
            if (atualizado != null) Result.success(atualizado)
            else Result.failure(Exception("Chamado não encontrado após atualização"))
        } catch (e: Exception) {
            Timber.e(e, "Erro ao atualizar campos QA do chamado")
            Result.failure(e)
        }
    }

    override suspend fun inserirLocal(chamado: Chamado): Result<Chamado> {
        return try {
            val localId = chamadoDao.inserir(chamado.toEntity())
            Result.success(chamado.copy(id = localId))
        } catch (e: Exception) {
            Timber.e(e, "Erro ao inserir chamado localmente")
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

    override suspend fun sincronizarChamado(identificador: String): Result<Chamado> =
        sincronizarStatus(identificador)

    override suspend fun buscarPorId(id: Long): Chamado? =
        chamadoDao.buscarPorId(id)?.toDomain()

    override suspend fun criarChamado(chamado: Chamado): Result<Chamado> {
        return try {
            val localId = chamadoDao.inserir(chamado.toEntity())
            val chamadoComId = chamado.copy(id = localId)

            val request = CriarChamadoRequest(
                titulo = chamadoComId.titulo,
                descricao = chamadoComId.descricao,
                passosParaReproduzir = chamadoComId.passosParaReproduzir,
                deviceInfo = chamadoComId.deviceInfo,
                tipo = chamadoComId.tipo ?: TipoChamado.SUPORTE,
                empregoId = chamadoComId.empregoId,
                usuarioEmail = chamadoComId.usuarioEmail,
                usuarioNome = chamadoComId.usuarioNome
            )

            val response = chamadoApiService.criarChamado(request)
            if (response.isSuccessful) {
                val body = response.body()!!
                val chamadoSincronizado = chamadoComId.copy(identificador = body.identificador)
                chamadoDao.atualizar(chamadoSincronizado.toEntity())
                Result.success(chamadoSincronizado)
            } else {
                Timber.w("Falha ao criar chamado na API: ${response.code()}")
                Result.success(chamadoComId)
            }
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
                val existente = chamadoDao.buscarPorIdentificador(id)
                val entityParaSalvar = chamadoRemoto.copy(id = existente?.id ?: 0).toEntity()

                if (existente != null) chamadoDao.atualizar(entityParaSalvar)
                else chamadoDao.inserir(entityParaSalvar)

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

    override fun listarChamadosAbertos(): Flow<List<Chamado>> =
        chamadoDao.observarAbertos().map { list -> list.map { it.toDomain() } }
}
