package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoSyncOutboxDao
import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoSyncOutboxEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoApiService
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.AppInfoSyncDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoAnexoRemotoDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoManifestoAnexoRemotoDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoRemotoDetalheDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.ChamadoRespostaRemotaDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarAnexoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarChamadoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarValidacaoSyncResponse
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.DispositivoInfoSyncDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.MensagemUsuarioSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.SyncEventoDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.SyncResponseDto
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoDeviceInfoCollector
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoIntegridadeV2
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import br.com.tlmacedo.meuponto.util.logging.AppLogCollector
import br.com.tlmacedo.meuponto.util.security.ChamadoSyncHasher
import com.google.common.truth.Truth.assertThat
import com.google.gson.Gson
import com.google.gson.JsonParser
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.Response
import java.security.MessageDigest
import kotlin.io.path.createTempDirectory
import kotlin.io.path.createTempFile

@OptIn(ExperimentalCoroutinesApi::class)
class ChamadoSyncRepositoryImplTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val chamadoDao = mockk<ChamadoDao>(relaxed = true)
    private val outboxDao = mockk<ChamadoSyncOutboxDao>(relaxed = true)
    private val apiService = mockk<ChamadoApiService>(relaxed = true)
    private val syncPreferences = mockk<ChamadoSyncPreferences>(relaxed = true)
    private val deviceInfoCollector = mockk<ChamadoDeviceInfoCollector>(relaxed = true)
    private val chamadoIntegridadeV2 = ChamadoIntegridadeV2(Gson())
    private val appLogCollector = mockk<AppLogCollector>(relaxed = true)
    private val syncHasher = mockk<ChamadoSyncHasher>(relaxed = true)
    private val context = mockk<Context>()

    private lateinit var repository: ChamadoSyncRepositoryImpl

    @Before
    fun setUp() {
        every { context.filesDir } returns createTempDirectory("chamado-sync-test").toFile()
        repository = ChamadoSyncRepositoryImpl(
            context = context,
            chamadoDao = chamadoDao,
            outboxDao = outboxDao,
            apiService = apiService,
            syncPreferences = syncPreferences,
            gson = Gson(),
            deviceInfoCollector = deviceInfoCollector,
            chamadoIntegridadeV2 = chamadoIntegridadeV2,
            appLogCollector = appLogCollector,
            syncHasher = syncHasher,
        )

        every { syncPreferences.possuiTokens } returns true
        every { syncPreferences.syncCursor } returns 0L
        every { syncPreferences.syncCursor = any() } just Runs
    }

    @Test
    fun `sincronizarEventos revincula pelo codigoLocal quando remoteId nao corresponde`() =
        runTest {
            // O vínculo é o código do chamado: quando o backend atual usa outro
            // UUID (ex.: troca entre backend local e produção), o evento deve
            // revincular e ser aplicado, não ignorado.
            val chamado = chamadoEntity(remoteId = "remote-antigo")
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
            val aplicado = resultado.getOrNull()!!.single()
            assertThat(aplicado.statusNovo?.name).isEqualTo("EM_ANALISE")
            coVerify {
                chamadoDao.atualizarVinculoRemoto(
                    id = chamado.id,
                    remoteId = "remote-123",
                    codigoPublico = "CHM-PUBLICO-123",
                    syncStatus = any(),
                    lastSyncedAt = any(),
                )
            }
            coVerify { chamadoDao.atualizarStatus(chamado.id, "EM_ANALISE", any()) }
        }

    @Test
    fun `sincronizarEventos ignora evento quando nem remoteId nem codigoLocal correspondem`() =
        runTest {
            val evento = SyncEventoDto(
                id = 11L,
                chamadoId = "remote-999",
                codigoPublico = "CHM-PUBLICO-999",
                codigoLocal = "CHM-DESCONHECIDO",
                tipo = SyncEventoDto.TIPO_STATUS_ALTERADO,
                payload = JsonParser.parseString("""{"status":"EM_ANALISE"}""").asJsonObject,
                criadoEm = "2026-07-09T16:00:00",
            )

            coEvery { apiService.sync(any(), any()) } returns Response.success(
                SyncResponseDto(
                    eventos = listOf(evento),
                    proximoCursor = 11L,
                    temMais = false,
                    serverTime = "2026-07-09T16:00:00Z",
                )
            )
            coEvery { chamadoDao.buscarPorRemoteId("remote-999") } returns null
            coEvery { chamadoDao.buscarPorIdentificador("CHM-DESCONHECIDO") } returns null

            val resultado = repository.sincronizarEventos()

            assertThat(resultado.isSuccess).isTrue()
            assertThat(resultado.getOrNull()).isEmpty()
            coVerify(exactly = 0) { chamadoDao.atualizarStatus(any(), any(), any()) }
        }

    @Test
    fun `sincronizarEventos aplica regressao de status vinda do suporte`() = runTest {
        val chamado = chamadoEntity(
            id = 5L,
            remoteId = "remote-5",
            codigoPublico = "CHM-PUBLICO-5",
            status = "AGUARDANDO_VALIDACAO_USUARIO",
            syncStatus = "SYNCED",
        )
        val evento = SyncEventoDto(
            id = 20L,
            chamadoId = "remote-5",
            codigoPublico = "CHM-PUBLICO-5",
            codigoLocal = chamado.identificador,
            tipo = SyncEventoDto.TIPO_STATUS_ALTERADO,
            payload = JsonParser.parseString("""{"status":"RECEBIDO"}""").asJsonObject,
            criadoEm = "2026-07-19T10:00:00",
        )

        coEvery { apiService.sync(any(), any()) } returns Response.success(
            SyncResponseDto(
                eventos = listOf(evento),
                proximoCursor = 20L,
                temMais = false,
                serverTime = "2026-07-19T10:00:00Z",
            )
        )
        coEvery { chamadoDao.buscarPorRemoteId("remote-5") } returns chamado

        val resultado = repository.sincronizarEventos()

        assertThat(resultado.isSuccess).isTrue()
        val aplicado = resultado.getOrNull()!!.single()
        assertThat(aplicado.statusNovo?.name).isEqualTo("ENVIADO_PARA_EQUIPE")
        coVerify {
            chamadoDao.atualizarStatus(chamado.id, "ENVIADO_PARA_EQUIPE", any())
        }
        coVerify {
            chamadoDao.inserirHistorico(match<HistoricoChamadoEntity> {
                it.chamadoId == chamado.id &&
                        it.statusAnterior == "AGUARDANDO_VALIDACAO_USUARIO" &&
                        it.statusNovo == "ENVIADO_PARA_EQUIPE"
            })
        }
    }

    @Test
    fun `sincronizarEventos reconcilia snapshot antes de persistir cursor reiniciado`() = runTest {
        every { syncPreferences.syncCursor } returns 63L
        coEvery { chamadoDao.listarComVinculoRemoto() } returns emptyList()
        coEvery { chamadoDao.listarSemVinculoRemoto() } returns emptyList()
        coEvery { apiService.sync(cursor = 63L, limit = any()) } returns Response.success(
            SyncResponseDto(
                eventos = emptyList(),
                proximoCursor = 0L,
                temMais = false,
                serverTime = "2026-07-19T04:00:00Z",
                resyncNecessario = true,
            )
        )

        val resultado = repository.sincronizarEventos()

        assertThat(resultado.isSuccess).isTrue()
        coVerify(exactly = 1) { chamadoDao.listarComVinculoRemoto() }
        coVerify(exactly = 1) { chamadoDao.listarSemVinculoRemoto() }
        verify(exactly = 1) { syncPreferences.syncCursor = 0L }
    }

    @Test
    fun `processarOutbox aplica resposta real da validacao e atualiza estado local imediatamente`() =
        runTest {
            val chamado = chamadoEntity(
                id = 7L,
                remoteId = "remote-7",
                codigoPublico = "CHM-PUBLICO-7",
                status = "AGUARDANDO_VALIDACAO_USUARIO",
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
            coEvery { apiService.criarValidacao(any(), any(), any()) } returns Response.success(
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
                            it.status == "RESOLVIDO" &&
                            it.syncStatus == "SYNCED" &&
                            it.codigoPublico == "CHM-PUBLICO-7" &&
                            it.lastSyncedAt != null &&
                            it.resolvidoEm != null
                })
            }
            coVerify {
                chamadoDao.inserirHistorico(match<HistoricoChamadoEntity> {
                    it.chamadoId == chamado.id &&
                            it.statusAnterior == "AGUARDANDO_VALIDACAO_USUARIO" &&
                            it.statusNovo == "RESOLVIDO"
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

            coEvery { chamadoDao.listarComVinculoRemoto() } returns listOf(
                chamadoComAnexo
            )
            coEvery { chamadoDao.listarSemVinculoRemoto() } returns emptyList()
            coEvery { apiService.sincronizarChamado("remote-10") } returns Response.success(
                ChamadoRemotoDetalheDto(
                    id = "remote-10",
                    codigoPublico = "CHM-PUBLICO-10",
                    codigoLocal = chamadoComAnexo.identificador,
                    titulo = chamadoComAnexo.titulo,
                    status = "RECEBIDO",
                    criadoEm = "2026-07-09T10:00:00",
                    atualizadoEm = "2026-07-09T10:00:00",
                )
            )

            val resultado = repository.executarResyncCompletoSeNecessario()

            assertThat(resultado.isSuccess).isTrue()
            assertThat(resultado.getOrNull()).isEqualTo(1)
            coVerify {
                chamadoDao.atualizar(match {
                    it.id == chamadoComAnexo.id &&
                            it.codigoPublico == "CHM-PUBLICO-10" &&
                            it.syncStatus == "SYNCED" &&
                            it.lastSyncedAt != null
                })
            }
        }

    @Test
    fun `executarResyncCompletoSeNecessario nao altera atualizadoEm quando nada mudou`() =
        runTest {
            // Regressão: reconferir um chamado sem nenhuma mudança real (status e
            // codigoPublico já batem com o backend) não pode reescrever atualizadoEm,
            // senão a lista (ordenada por atualizadoEm) reordena "sem motivo" a cada
            // resync automático.
            val chamado = chamadoEntity(
                id = 20L,
                remoteId = "remote-20",
                codigoPublico = "CHM-PUBLICO-20",
                status = "ENVIADO_PARA_EQUIPE",
                syncStatus = "SYNCED",
                recebidoEmRemoto = "2026-07-09T10:00:00Z",
                atualizadoEmRemoto = "2026-07-09T10:00:00Z",
            )

            coEvery { chamadoDao.listarComVinculoRemoto() } returns listOf(chamado)
            coEvery { chamadoDao.listarSemVinculoRemoto() } returns emptyList()
            coEvery { apiService.sincronizarChamado("remote-20") } returns Response.success(
                ChamadoRemotoDetalheDto(
                    id = "remote-20",
                    codigoPublico = "CHM-PUBLICO-20",
                    codigoLocal = chamado.identificador,
                    titulo = chamado.titulo,
                    status = "RECEBIDO", // mapeia para ENVIADO_PARA_EQUIPE — já é o status atual
                    criadoEm = "2026-07-09T10:00:00",
                    recebidoEm = "2026-07-09T10:00:00Z",
                    atualizadoEm = "2026-07-09T10:00:00Z",
                )
            )

            val resultado = repository.executarResyncCompletoSeNecessario()

            assertThat(resultado.isSuccess).isTrue()
            coVerify(exactly = 0) { chamadoDao.atualizar(any()) }
            coVerify {
                chamadoDao.confirmarReconferencia(
                    id = 20L,
                    syncStatus = "SYNCED",
                    lastSyncedAt = any(),
                )
            }
        }

    @Test
    fun `reconciliacao adota status canonico do backend mesmo quando local diverge`() =
        runTest {
            // O Backend valida a matriz e audita transições forçadas. O Mobile não
            // mantém um estado paralelo nem promove status por CREATE/bootstrap.
            val chamado = chamadoEntity(
                id = 40L,
                remoteId = "remote-40",
                codigoPublico = "CHM-PUBLICO-40",
                status = "RESOLVIDO_AGUARDANDO_VERSAO",
                syncStatus = "SYNCED",
                atualizadoEm = "2026-07-10T10:00:00", // local mais novo que o backend
                recebidoEmRemoto = "2026-07-09T10:00:00Z",
                atualizadoEmRemoto = "2026-07-09T10:00:00Z",
            )

            coEvery { chamadoDao.listarComVinculoRemoto() } returns listOf(chamado)
            coEvery { chamadoDao.listarSemVinculoRemoto() } returns emptyList()
            coEvery { apiService.sincronizarChamado("remote-40") } returns Response.success(
                ChamadoRemotoDetalheDto(
                    id = "remote-40",
                    codigoPublico = "CHM-PUBLICO-40",
                    codigoLocal = chamado.identificador,
                    titulo = chamado.titulo,
                    status = "RECEBIDO",
                    criadoEm = "2026-07-09T10:00:00Z",
                    atualizadoEm = "2026-07-09T10:00:00Z",
                )
            )

            val resultado = repository.executarResyncCompletoSeNecessario()

            assertThat(resultado.isSuccess).isTrue()
            coVerify {
                chamadoDao.atualizar(match { it.id == 40L && it.status == "ENVIADO_PARA_EQUIPE" })
            }
        }

    @Test
    fun `reconciliacao adota status do backend quando mais atual e chamado nao fechado`() =
        runTest {
            val chamado = chamadoEntity(
                id = 41L,
                remoteId = "remote-41",
                codigoPublico = "CHM-PUBLICO-41",
                status = "ENVIADO_PARA_EQUIPE",
                syncStatus = "SYNCED",
                atualizadoEm = "2026-07-09T10:00:00",
            )

            coEvery { chamadoDao.listarComVinculoRemoto() } returns listOf(chamado)
            coEvery { chamadoDao.listarSemVinculoRemoto() } returns emptyList()
            coEvery { apiService.sincronizarChamado("remote-41") } returns Response.success(
                ChamadoRemotoDetalheDto(
                    id = "remote-41",
                    codigoPublico = "CHM-PUBLICO-41",
                    codigoLocal = chamado.identificador,
                    titulo = chamado.titulo,
                    status = "RETORNO_DISPONIVEL", // mudança legítima da equipe
                    criadoEm = "2026-07-09T10:00:00Z",
                    atualizadoEm = "2026-07-11T10:00:00Z", // backend mais atual
                )
            )

            val resultado = repository.executarResyncCompletoSeNecessario()

            assertThat(resultado.isSuccess).isTrue()
            coVerify {
                chamadoDao.atualizar(match { it.id == 41L && it.status == "RESOLVIDO_AGUARDANDO_VERSAO" })
            }
        }

    @Test
    fun `reconciliacao repara regressao de status causada pela versao anterior`() =
        runTest {
            val chamado = chamadoEntity(
                id = 42L,
                remoteId = "remote-42",
                codigoPublico = "CHM-PUBLICO-42",
                status = "ENVIADO_PARA_EQUIPE", // status regredido pela versão antiga
                syncStatus = "SYNCED",
                atualizadoEm = "2026-07-12T00:00:00",
            )

            coEvery { chamadoDao.buscarHistorico(42L) } returns listOf(
                HistoricoChamadoEntity(
                    id = 1,
                    chamadoId = 42L,
                    chamadoIdentificador = chamado.identificador,
                    statusAnterior = "RESOLVIDO_AGUARDANDO_VERSAO",
                    statusNovo = "ENVIADO_PARA_EQUIPE",
                    mensagem = "Status reconciliado com o backend durante a reconferência automática.",
                    autor = "Sistema",
                    criadoEm = "2026-07-12T00:00:00",
                )
            )
            coEvery { chamadoDao.listarComVinculoRemoto() } returns listOf(chamado)
            coEvery { chamadoDao.listarSemVinculoRemoto() } returns emptyList()
            coEvery { apiService.sincronizarChamado("remote-42") } returns Response.success(
                ChamadoRemotoDetalheDto(
                    id = "remote-42",
                    codigoPublico = "CHM-PUBLICO-42",
                    codigoLocal = chamado.identificador,
                    titulo = chamado.titulo,
                    status = "RECEBIDO",
                    criadoEm = "2026-07-09T10:00:00Z",
                    atualizadoEm = "2026-07-09T10:00:00Z",
                )
            )

            val resultado = repository.executarResyncCompletoSeNecessario()

            assertThat(resultado.isSuccess).isTrue()
            coVerify {
                chamadoDao.atualizarStatus(42L, "RESOLVIDO_AGUARDANDO_VERSAO", any())
            }
            coVerify {
                chamadoDao.inserirHistorico(match {
                    it.chamadoId == 42L && it.statusNovo == "RESOLVIDO_AGUARDANDO_VERSAO" &&
                            it.mensagem.contains("restaurado")
                })
            }
        }

    @Test
    fun `reconciliacao confirma integridade v2 quando pacote diagnostico e manifesto conferem`() =
        runTest {
            val gson = Gson()
            val anexo = createTempFile("sync-anexo-completo", ".txt").toFile().apply {
                writeText("evidencia")
                deleteOnExit()
            }
            val diagnostico = JsonParser.parseString(
                """{"dispositivo":{"modelo":"SM-S948B"},"usuario":{"nome":"Usuario","email":"usuario@test.com"}}"""
            ).asJsonObject
            val request = CriarChamadoSyncRequest(
                codigoLocal = "CHM-LOCAL-1",
                titulo = "Teste",
                descricao = "Descricao",
                categoria = "OUTROS",
                prioridade = "MEDIA",
                app = AppInfoSyncDto(versao = "2.0.0", build = 200),
                dispositivo = DispositivoInfoSyncDto(
                    idLocal = "device-test",
                    modelo = "SM-S948B",
                    android = "16",
                ),
                diagnostico = diagnostico,
            )
            val chamado = chamadoEntity(
                id = 30L,
                remoteId = "remote-30",
                codigoPublico = "CHM-PUBLICO-30",
                status = "ENVIADO_PARA_EQUIPE",
                syncStatus = "SYNCED",
            ).copy(
                anexos = "[\"${anexo.absolutePath}\"]",
                payloadCriacaoSyncJson = gson.toJson(request),
            )
            val checksum = MessageDigest.getInstance("SHA-256")
                .digest(anexo.readBytes())
                .joinToString("") { "%02x".format(it) }
            val manifestoLocal = ChamadoIntegridadeV2.Manifesto(
                nomeNormalizado = anexo.name,
                mimeTypeNormalizado = "text/plain",
                tamanhoBytes = anexo.length(),
                checksumSha256 = checksum,
            )
            val jsonPacote = chamadoIntegridadeV2.serializarPacote(
                request = request,
                manifesto = listOf(manifestoLocal),
            )
            val hashPacote = MessageDigest.getInstance("SHA-256")
                .digest(jsonPacote.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            val hashDiagnostico = MessageDigest.getInstance("SHA-256")
                .digest(
                    chamadoIntegridadeV2.canonicalizarElemento(diagnostico)
                        .toString()
                        .toByteArray(Charsets.UTF_8)
                )
                .joinToString("") { "%02x".format(it) }
            val hashEstadoRemoto = "b".repeat(64)

            coEvery { chamadoDao.listarComVinculoRemoto() } returns listOf(chamado)
            coEvery { chamadoDao.listarSemVinculoRemoto() } returns emptyList()
            coEvery { apiService.sincronizarChamado("remote-30") } returns Response.success(
                ChamadoRemotoDetalheDto(
                    id = "remote-30",
                    codigoPublico = "CHM-PUBLICO-30",
                    codigoLocal = chamado.identificador,
                    titulo = chamado.titulo,
                    status = "RECEBIDO",
                    criadoEm = "2026-07-09T10:00:00",
                    atualizadoEm = "2026-07-09T10:00:00",
                    diagnostico = diagnostico,
                    totalAnexos = 1,
                    versaoIntegridade = 2,
                    estadoIntegridade = "VERIFICAVEL_V2",
                    hashPacoteMobile = hashPacote,
                    hashDiagnostico = hashDiagnostico,
                    hashEstadoRemoto = hashEstadoRemoto,
                    sequenciaRemota = 7L,
                    totalAnexosUsuario = 1,
                    manifestoAnexosUsuario = listOf(
                        ChamadoManifestoAnexoRemotoDto(
                            id = "anexo-remote-1",
                            nomeNormalizado = anexo.name,
                            mimeTypeNormalizado = "text/plain",
                            tamanhoBytes = anexo.length(),
                            checksumSha256 = checksum,
                            origem = "MOBILE",
                        )
                    ),
                )
            )

            val resultado = repository.executarResyncCompletoSeNecessario()

            assertThat(resultado.isSuccess).isTrue()
            coVerify(exactly = 1) {
                chamadoDao.atualizarIntegridade(
                    id = 30L,
                    payloadCriacaoSyncJson = chamado.payloadCriacaoSyncJson,
                    versaoIntegridade = 2,
                    estadoIntegridade = "VERIFICAVEL_V2",
                    hashPacoteMobile = hashPacote,
                    hashDiagnostico = hashDiagnostico,
                    hashEstadoRemoto = hashEstadoRemoto,
                    sequenciaRemota = 7L,
                    estadoVerificacaoIntegridade = "VERIFICADO",
                    detalheVerificacaoIntegridade = "Integridade v2 confirmada.",
                    verificadoCompletoEm = any(),
                )
            }
            coVerify(exactly = 0) { chamadoDao.marcarVerificadoCompleto(any(), any()) }
        }

    @Test
    fun `reconciliacao aplica resposta e baixa anexo de suporte do snapshot`() = runTest {
        val chamado = chamadoEntity(
            id = 43L,
            remoteId = "remote-43",
            codigoPublico = "CHM-PUBLICO-43",
            status = "ENVIADO_PARA_EQUIPE",
            syncStatus = "SYNCED",
        )
        val bytes = "arquivo da equipe".toByteArray()
        val checksum = MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
        coEvery { chamadoDao.listarComVinculoRemoto() } returns listOf(chamado)
        coEvery { chamadoDao.listarSemVinculoRemoto() } returns emptyList()
        coEvery { chamadoDao.buscarHistorico(chamado.id) } returns emptyList()
        coEvery { apiService.baixarAnexo("remote-43", "anexo-43") } returns Response.success(
            bytes.toResponseBody("application/pdf".toMediaType())
        )
        coEvery { apiService.sincronizarChamado("remote-43") } returns Response.success(
            ChamadoRemotoDetalheDto(
                id = "remote-43",
                codigoPublico = "CHM-PUBLICO-43",
                codigoLocal = chamado.identificador,
                titulo = chamado.titulo,
                status = "AGUARDANDO_VALIDACAO_USUARIO",
                criadoEm = "2026-07-09T10:00:00Z",
                atualizadoEm = "2026-07-19T10:00:00Z",
                respostas = listOf(
                    ChamadoRespostaRemotaDto(
                        id = "resposta-43",
                        chamadoId = "remote-43",
                        titulo = "Retorno do suporte",
                        mensagem = "Correção pronta para validação.",
                        statusResultante = "AGUARDANDO_VALIDACAO_USUARIO",
                        visivelMobile = true,
                        criadoPorTipo = "SUPORTE",
                        criadoEm = "2026-07-19T09:59:00Z",
                        fixedInVersionName = "1.2.25",
                        fixedInVersionCode = 25,
                    )
                ),
                anexos = listOf(
                    ChamadoAnexoRemotoDto(
                        id = "anexo-43",
                        chamadoId = "remote-43",
                        nomeOriginal = "retorno.pdf",
                        contentType = "application/pdf",
                        tamanhoBytes = bytes.size.toLong(),
                        checksumSha256 = checksum,
                        origem = "SUPORTE",
                        criadoPorTipo = "SUPORTE",
                        criadoEm = "2026-07-19T09:59:00Z",
                    )
                ),
            )
        )

        val resultado = repository.executarResyncCompletoSeNecessario()

        assertThat(resultado.isSuccess).isTrue()
        coVerify {
            chamadoDao.atualizar(match {
                it.id == 43L &&
                        it.status == "AGUARDANDO_VALIDACAO_USUARIO" &&
                        it.resposta == "Correção pronta para validação." &&
                        it.solucaoDisponivelVersionCode == 25 &&
                        it.anexos.orEmpty().contains("anexo-43_retorno.pdf")
            })
        }
        coVerify {
            chamadoDao.inserirHistorico(match {
                it.chamadoId == 43L &&
                        it.autor == "Equipe de suporte" &&
                        it.mensagem.contains("Correção pronta para validação.")
            })
        }
    }

    @Test
    fun `reconciliacao nao marca verificadoCompletoEm quando backend nao confirma anexos completos`() =
        runTest {
            val anexo = createTempFile("sync-anexo-incompleto", ".txt").toFile().apply {
                writeText("evidencia")
                deleteOnExit()
            }
            val chamado = chamadoEntity(
                id = 31L,
                remoteId = "remote-31",
                codigoPublico = "CHM-PUBLICO-31",
                status = "ENVIADO_PARA_EQUIPE",
                syncStatus = "SYNCED",
            ).copy(anexos = "[\"${anexo.absolutePath}\"]")

            coEvery { chamadoDao.listarComVinculoRemoto() } returns listOf(chamado)
            coEvery { chamadoDao.listarSemVinculoRemoto() } returns emptyList()
            coEvery { apiService.sincronizarChamado("remote-31") } returns Response.success(
                ChamadoRemotoDetalheDto(
                    id = "remote-31",
                    codigoPublico = "CHM-PUBLICO-31",
                    codigoLocal = chamado.identificador,
                    titulo = chamado.titulo,
                    status = "RECEBIDO",
                    criadoEm = "2026-07-09T10:00:00",
                    atualizadoEm = "2026-07-09T10:00:00",
                    diagnostico = JsonParser.parseString("""{"dispositivo":{"modelo":"SM-S948B"}}""").asJsonObject,
                    totalAnexos = 0, // backend ainda não confirma o anexo que o chamado tem localmente
                )
            )

            val resultado = repository.executarResyncCompletoSeNecessario()

            assertThat(resultado.isSuccess).isTrue()
            coVerify(exactly = 0) { chamadoDao.marcarVerificadoCompleto(any(), any()) }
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

    @Test
    fun `processarOutbox bloqueia acao sem recriar chamado remoto quando mensagem recebe 404`() =
        runTest {
            val chamado = chamadoEntity(
                id = 12L,
                remoteId = "remote-12",
                codigoPublico = "CHM-PUBLICO-12",
                syncStatus = "PENDING",
            )
            val mensagem = ChamadoSyncOutboxEntity(
                id = 3L,
                chamadoLocalId = chamado.id,
                operation = ChamadoSyncOutboxEntity.OP_MENSAGEM,
                payload = Gson().toJson(MensagemUsuarioSyncRequest("Ainda acontece")),
                idempotencyKey = "MENSAGEM:1",
            )
            val anexo = ChamadoSyncOutboxEntity(
                id = 4L,
                chamadoLocalId = chamado.id,
                operation = ChamadoSyncOutboxEntity.OP_ANEXO,
                payload = Gson().toJson(
                    mapOf(
                        "caminhoLocal" to createTempFile("replay-anexo", ".txt").toFile().apply {
                            writeText("evidencia")
                            deleteOnExit()
                        }.absolutePath,
                        "nomeArquivo" to "evidencia.txt",
                        "mimeType" to "text/plain",
                        "tamanhoBytes" to 9L,
                        "sha256" to "dummy"
                    )
                ),
                idempotencyKey = "ANEXO:1",
            )
            coEvery { outboxDao.listarPendentes() } returns listOf(mensagem)
            coEvery { outboxDao.buscarPorId(mensagem.id) } returns mensagem
            coEvery { chamadoDao.buscarPorId(chamado.id) } returns chamado
            coEvery {
                apiService.enviarMensagem(
                    "remote-12",
                    "MENSAGEM:1",
                    any()
                )
            } returns Response.error(
                404,
                """{"erro":"CHAMADO_NAO_ENCONTRADO"}"""
                    .toResponseBody("application/json".toMediaType())
            )
            val resultado = repository.processarOutbox()

            assertThat(resultado.isSuccess).isTrue()
            assertThat(resultado.getOrNull()).isEqualTo(0)
            coVerify {
                outboxDao.bloquearPorChamado(
                    chamado.id,
                    null,
                    "VINCULO_REMOTO_NAO_ENCONTRADO",
                    any()
                )
            }
            coVerify(exactly = 0) { outboxDao.excluir(mensagem) }
            coVerify(exactly = 0) { outboxDao.excluir(anexo) }
            coVerify { chamadoDao.atualizarSyncStatus(chamado.id, "CONFLICT") }
            coVerify(exactly = 0) { outboxDao.inserir(match { it.operation == ChamadoSyncOutboxEntity.OP_CREATE }) }
        }

    @Test
    fun `ownership 409 bloqueia fila do chamado sem apagar operacao ou idempotencia`() = runTest {
        val chamado = chamadoEntity(id = 13L, syncStatus = "PENDING")
        val create = ChamadoSyncOutboxEntity(
            id = 30L,
            chamadoLocalId = chamado.id,
            operation = ChamadoSyncOutboxEntity.OP_CREATE,
            idempotencyKey = "CREATE:imutavel",
        )
        coEvery { outboxDao.listarPendentes() } returns listOf(create)
        coEvery { outboxDao.buscarPorId(create.id) } returns create
        coEvery { chamadoDao.buscarPorId(chamado.id) } returns chamado
        coEvery { apiService.criarChamado(any()) } returns Response.error(
            409,
            """{"erro":"CHAMADO_OWNERSHIP_CONFLITO","conflitoId":"conf-1"}"""
                .toResponseBody("application/json".toMediaType()),
        )

        val resultado = repository.processarOutbox()

        assertThat(resultado.isSuccess).isTrue()
        coVerify {
            outboxDao.bloquearPorChamado(
                chamado.id,
                "conf-1",
                "CHAMADO_OWNERSHIP_CONFLITO",
                any(),
            )
        }
        coVerify { chamadoDao.atualizarSyncStatus(chamado.id, "CONFLICT") }
        coVerify(exactly = 0) { outboxDao.excluir(create) }
    }

    @Test
    fun `resync vincula dispositivo pela posse do remoteId e nao cria chamado`() = runTest {
        val chamado = chamadoEntity(
            id = 88L,
            remoteId = "8b441f96-8f22-4c48-a094-a82f8e3fd0c4",
            codigoPublico = "CHM-20260718-A531D5B0",
            status = "ENVIADO_PARA_EQUIPE",
            syncStatus = "CONFLICT",
        )
        val snapshot = ChamadoRemotoDetalheDto(
            id = chamado.remoteId!!,
            codigoPublico = chamado.codigoPublico!!,
            codigoLocal = chamado.identificador,
            titulo = chamado.titulo,
            status = "RESOLVIDO_AGUARDANDO_VERSAO",
            criadoEm = "2026-07-18T21:19:04Z",
            atualizadoEm = "2026-07-18T23:50:00Z",
        )
        coEvery { chamadoDao.listarComVinculoRemoto() } returns listOf(chamado)
        coEvery { chamadoDao.listarSemVinculoRemoto() } returns emptyList()
        coEvery { apiService.sincronizarChamado(chamado.remoteId!!) } returns Response.success(
            snapshot
        )

        val resultado = repository.executarResyncCompletoSeNecessario()

        assertThat(resultado.isSuccess).isTrue()
        coVerify { apiService.sincronizarChamado(chamado.remoteId!!) }
        coVerify { outboxDao.excluirOperacao(chamado.id, ChamadoSyncOutboxEntity.OP_CREATE) }
        coVerify(exactly = 0) { outboxDao.inserir(match { it.operation == ChamadoSyncOutboxEntity.OP_CREATE }) }
    }

    private fun chamadoEntity(
        id: Long = 1L,
        identificador: String = "CHM-LOCAL-1",
        remoteId: String? = null,
        codigoPublico: String? = null,
        status: String = "ABERTO",
        syncStatus: String = "LOCAL_ONLY",
        anexos: String? = null,
        atualizadoEm: String = "2026-07-09T10:00:00",
        recebidoEmRemoto: String? = null,
        atualizadoEmRemoto: String? = null,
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
        atualizadoEm = atualizadoEm,
        anexos = anexos,
        remoteId = remoteId,
        codigoPublico = codigoPublico,
        syncStatus = syncStatus,
        recebidoEmRemoto = recebidoEmRemoto,
        atualizadoEmRemoto = atualizadoEmRemoto,
    )
}
