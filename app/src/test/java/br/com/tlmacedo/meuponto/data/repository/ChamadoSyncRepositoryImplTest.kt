package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoSyncOutboxDao
import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoSyncOutboxEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoApiService
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarAnexoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarValidacaoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.SyncEventoDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.SyncResponseDto
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import com.google.gson.Gson
import com.google.gson.JsonParser
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.Response
import kotlin.io.path.createTempFile

@OptIn(ExperimentalCoroutinesApi::class)
class ChamadoSyncRepositoryImplTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val chamadoDao = mockk<ChamadoDao>(relaxed = true)
    private val outboxDao = mockk<ChamadoSyncOutboxDao>(relaxed = true)
    private val apiService = mockk<ChamadoApiService>(relaxed = true)
    private val syncPreferences = mockk<ChamadoSyncPreferences>(relaxed = true)

    private lateinit var repository: ChamadoSyncRepositoryImpl

    @Before
    fun setUp() {
        repository = ChamadoSyncRepositoryImpl(
            chamadoDao = chamadoDao,
            outboxDao = outboxDao,
            apiService = apiService,
            syncPreferences = syncPreferences,
            gson = Gson(),
        )

        every { syncPreferences.possuiTokens } returns true
        every { syncPreferences.syncCursor } returns 0L
        every { syncPreferences.syncCursor = any() } just Runs
        every { syncPreferences.resyncCompletoVersion } returns 0
        every { syncPreferences.resyncCompletoVersion = any() } just Runs
    }

    @Test
    fun `sincronizarEventos usa codigoLocal como fallback quando remoteId ainda nao foi vinculado`() =
        runTest {
            val chamado = chamadoEntity()
            val evento = SyncEventoDto(
                id = 10L,
                chamadoId = "remote-123",
                codigoPublico = "CHM-PUBLICO-123",
                codigoLocal = chamado.identificador,
                tipo = SyncEventoDto.TIPO_STATUS_ALTERADO,
                payload = JsonParser.parseString("""{"status":"EM_ANALISE"}""").asJsonObject,
                criadoEm = "2026-07-09T16:00:00",
            )

            coEvery { apiService.sync(any(), any()) } returns Response.success(
                SyncResponseDto(
                    eventos = listOf(evento),
                    proximoCursor = 10L,
                    temMais = false,
                    serverTime = "2026-07-09T16:00:00Z",
                )
            )
            coEvery { chamadoDao.buscarPorRemoteId("remote-123") } returns null
            coEvery { chamadoDao.buscarPorIdentificador(chamado.identificador) } returns chamado

            val resultado = repository.sincronizarEventos()

            assertThat(resultado.exceptionOrNull()?.message).isNull()
            assertThat(resultado.isSuccess).isTrue()
            assertThat(resultado.getOrNull()).hasSize(1)
            coVerify(exactly = 1) { chamadoDao.buscarPorIdentificador(chamado.identificador) }
            coVerify(exactly = 0) { chamadoDao.buscarPorIdentificador("CHM-PUBLICO-123") }
            coVerify { chamadoDao.atualizarStatus(chamado.id, "ENVIADO_PARA_EQUIPE", any()) }
        }

    @Test
    fun `processarOutbox aplica resposta real da validacao e atualiza estado local imediatamente`() =
        runTest {
            val chamado = chamadoEntity(
                id = 7L,
                remoteId = "remote-7",
                codigoPublico = "CHM-PUBLICO-7",
                status = "SOLUCAO_INSTALADA_AGUARDANDO_TESTE",
                syncStatus = "PENDING",
            )
            val outbox = ChamadoSyncOutboxEntity(
                id = 1L,
                chamadoLocalId = chamado.id,
                operation = ChamadoSyncOutboxEntity.OP_VALIDACAO,
                payload = Gson().toJson(mapOf("resolvido" to true, "comentario" to "Resolvido")),
                idempotencyKey = "VALIDACAO:1",
            )

            coEvery { outboxDao.listarPendentes() } returns listOf(outbox)
            coEvery { chamadoDao.buscarPorId(chamado.id) } returns chamado
            coEvery { apiService.criarValidacao(any(), any()) } returns Response.success(
                CriarValidacaoSyncResponse(
                    id = "val-1",
                    chamadoId = "remote-7",
                    codigoPublico = "CHM-PUBLICO-7",
                    resolvido = true,
                    statusChamado = "RESOLVIDO",
                    mensagem = "Validação registrada. Chamado marcado como resolvido.",
                )
            )

            val resultado = repository.processarOutbox()

            assertThat(resultado.exceptionOrNull()?.message).isNull()
            assertThat(resultado.isSuccess).isTrue()
            assertThat(resultado.getOrNull()).isEqualTo(1)
            coVerify {
                chamadoDao.atualizar(match {
                    it.id == chamado.id &&
                            it.status == "FECHADO" &&
                            it.syncStatus == "SYNCED" &&
                            it.codigoPublico == "CHM-PUBLICO-7" &&
                            it.lastSyncedAt != null &&
                            it.resolvidoEm != null
                })
            }
            coVerify {
                chamadoDao.inserirHistorico(match<HistoricoChamadoEntity> {
                    it.chamadoId == chamado.id &&
                            it.statusAnterior == "SOLUCAO_INSTALADA_AGUARDANDO_TESTE" &&
                            it.statusNovo == "FECHADO"
                })
            }
            coVerify { outboxDao.excluir(outbox) }
        }

    @Test
    fun `executarResyncCompletoSeNecessario reenfileira apenas chamados sincronizados com vinculo remoto`() =
        runTest {
            val chamadoSincronizado = chamadoEntity(
                id = 10L,
                remoteId = "remote-10",
                syncStatus = "SYNCED",
            )
            val anexo = createTempFile("sync-anexo", ".txt").toFile().apply {
                writeText("evidencia")
                deleteOnExit()
            }
            val chamadoComAnexo = chamadoSincronizado.copy(anexos = "[\"${anexo.absolutePath}\"]")

            coEvery { chamadoDao.listarSincronizadosComVinculoRemoto() } returns listOf(
                chamadoComAnexo
            )
            coEvery { outboxDao.listarPorChamado(chamadoComAnexo.id) } returnsMany listOf(
                emptyList(),
                emptyList()
            )

            val resultado = repository.executarResyncCompletoSeNecessario()

            assertThat(resultado.isSuccess).isTrue()
            assertThat(resultado.getOrNull()).isEqualTo(2)
            coVerify(exactly = 2) { outboxDao.inserir(any()) }
            every { syncPreferences.resyncCompletoVersion = 1 } just Runs
        }

    @Test
    fun `processarOutbox envia anexo multipart quando chamado ja possui vinculo remoto`() =
        runTest {
            val arquivo = createTempFile("anexo", ".txt").toFile().apply {
                writeText("conteudo do anexo")
                deleteOnExit()
            }
            val payload = Gson().toJson(
                mapOf(
                    "caminhoLocal" to arquivo.absolutePath,
                    "nomeArquivo" to arquivo.name,
                    "mimeType" to "text/plain",
                    "tamanhoBytes" to arquivo.length(),
                    "sha256" to "dummy"
                )
            )
            val chamado = chamadoEntity(
                id = 11L,
                remoteId = "remote-11",
                codigoPublico = "CHM-PUBLICO-11",
                syncStatus = "PENDING",
            )
            val outbox = ChamadoSyncOutboxEntity(
                id = 2L,
                chamadoLocalId = chamado.id,
                operation = ChamadoSyncOutboxEntity.OP_ANEXO,
                payload = payload,
                idempotencyKey = "ANEXO:1",
            )

            coEvery { outboxDao.listarPendentes() } returns listOf(outbox)
            coEvery { chamadoDao.buscarPorId(chamado.id) } returns chamado
            coEvery {
                apiService.enviarAnexoMultipart(
                    any(),
                    any(),
                    any()
                )
            } returns Response.success(
                CriarAnexoSyncResponse(
                    id = "anexo-1",
                    chamadoId = "remote-11",
                    codigoPublico = "CHM-PUBLICO-11",
                    nomeOriginal = arquivo.name,
                    contentType = "text/plain",
                    tamanhoBytes = arquivo.length(),
                    mensagem = "Anexo recebido com sucesso.",
                )
            )

            val resultado = repository.processarOutbox()

            assertThat(resultado.isSuccess).isTrue()
            assertThat(resultado.getOrNull()).isEqualTo(1)
            coVerify { apiService.enviarAnexoMultipart("remote-11", "ANEXO:1", any()) }
            coVerify { chamadoDao.atualizarSyncStatus(chamado.id, "SYNCED") }
            coVerify { outboxDao.excluir(outbox) }
        }

    private fun chamadoEntity(
        id: Long = 1L,
        identificador: String = "CHM-LOCAL-1",
        remoteId: String? = null,
        codigoPublico: String? = null,
        status: String = "ABERTO",
        syncStatus: String = "LOCAL_ONLY",
        anexos: String? = null,
    ) = ChamadoEntity(
        id = id,
        identificador = identificador,
        titulo = "Teste",
        descricao = "Descricao",
        categoria = "OUTROS",
        prioridade = "MEDIA",
        status = status,
        usuarioNome = "Usuario",
        usuarioEmail = "usuario@test.com",
        criadoEm = "2026-07-09T10:00:00",
        atualizadoEm = "2026-07-09T10:00:00",
        anexos = anexos,
        remoteId = remoteId,
        codigoPublico = codigoPublico,
        syncStatus = syncStatus,
    )
}
