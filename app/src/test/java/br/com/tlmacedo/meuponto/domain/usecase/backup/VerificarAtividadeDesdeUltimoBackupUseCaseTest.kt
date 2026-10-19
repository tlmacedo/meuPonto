package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.database.dao.AuditLogDao
import br.com.tlmacedo.meuponto.data.local.database.dao.PontoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.AuditLogEntity
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class VerificarAtividadeDesdeUltimoBackupUseCaseTest {

    private lateinit var pontoDao: PontoDao
    private lateinit var auditLogDao: AuditLogDao
    private lateinit var preferenciasGlobaisDataStore: PreferenciasGlobaisDataStore
    private lateinit var impressaoDigital: ImpressaoDigitalDadosBackup
    private lateinit var useCase: VerificarAtividadeDesdeUltimoBackupUseCase

    private fun prefsComUltimoBackupLocal(timestamp: Long): PreferenciasGlobais =
        PreferenciasGlobais(ultimoBackupLocal = timestamp)

    @Before
    fun setup() {
        pontoDao = mockk()
        auditLogDao = mockk()
        preferenciasGlobaisDataStore = mockk(relaxed = true)
        impressaoDigital = mockk()
        // Por padrão não há impressão digital salva (primeira checagem após a atualização do app).
        coEvery { preferenciasGlobaisDataStore.obterImpressaoDigitalBackup(any()) } returns null
        coEvery { impressaoDigital.calcular() } returns "FP-ATUAL"
        useCase = VerificarAtividadeDesdeUltimoBackupUseCase(
            pontoDao = pontoDao,
            auditLogDao = auditLogDao,
            preferenciasGlobaisDataStore = preferenciasGlobaisDataStore,
            impressaoDigital = impressaoDigital
        )
    }

    private val todosDestinos = TipoBackupDestino.values().toList()

    @Test
    fun `impressao igual a salva do destino indica sem alteracao nos 4 destinos`() = runTest {
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns flowOf(PreferenciasGlobais())
        todosDestinos.forEach { destino ->
            coEvery { preferenciasGlobaisDataStore.obterImpressaoDigitalBackup(destino) } returns "FP-ATUAL"
            // Mesmo com atividade recente por timestamp, a impressão manda quando existe.
            coEvery { pontoDao.buscarUltimaAtualizacao() } returns 9_999L
            coEvery { auditLogDao.buscarLogMaisRecenteRelevanteParaBackup() } returns null

            val v = useCase.verificar(destino)

            assertFalse("destino $destino", v.houveAlteracao)
            assertEquals("FP-ATUAL", v.impressaoDigital)
        }
    }

    @Test
    fun `impressao diferente da salva indica alteracao nos 4 destinos`() = runTest {
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns flowOf(PreferenciasGlobais())
        todosDestinos.forEach { destino ->
            coEvery { preferenciasGlobaisDataStore.obterImpressaoDigitalBackup(destino) } returns "FP-ANTIGO"

            val v = useCase.verificar(destino)

            assertTrue("destino $destino", v.houveAlteracao)
            assertEquals("FP-ATUAL", v.impressaoDigital)
        }
    }

    @Test
    fun `impressao salva de um destino nao vale para outro`() = runTest {
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns flowOf(PreferenciasGlobais())
        coEvery { preferenciasGlobaisDataStore.obterImpressaoDigitalBackup(TipoBackupDestino.LOCAL) } returns "FP-ATUAL"
        coEvery { preferenciasGlobaisDataStore.obterImpressaoDigitalBackup(TipoBackupDestino.DROPBOX) } returns "FP-ANTIGO"

        assertFalse(useCase.verificar(TipoBackupDestino.LOCAL).houveAlteracao)
        assertTrue(useCase.verificar(TipoBackupDestino.DROPBOX).houveAlteracao)
    }

    @Test
    fun `sem impressao salva usa a regra antiga por timestamp e devolve a impressao atual`() = runTest {
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns flowOf(prefsComUltimoBackupLocal(1_000L))
        coEvery { auditLogDao.buscarLogMaisRecenteRelevanteParaBackup() } returns null

        coEvery { pontoDao.buscarUltimaAtualizacao() } returns 500L
        val semAtividade = useCase.verificar(TipoBackupDestino.LOCAL)
        coEvery { pontoDao.buscarUltimaAtualizacao() } returns 2_000L
        val comAtividade = useCase.verificar(TipoBackupDestino.LOCAL)

        assertFalse(semAtividade.houveAlteracao)
        assertTrue(comAtividade.houveAlteracao)
        assertEquals("FP-ATUAL", comAtividade.impressaoDigital)
    }

    @Test
    fun `calculo da impressao que lanca excecao conta como alteracao e nao devolve impressao`() = runTest {
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns flowOf(PreferenciasGlobais())
        coEvery { impressaoDigital.calcular() } throws IllegalStateException("banco fechado")
        todosDestinos.forEach { destino ->
            coEvery { preferenciasGlobaisDataStore.obterImpressaoDigitalBackup(destino) } returns "FP-ATUAL"

            val v = useCase.verificar(destino)

            assertTrue("destino $destino", v.houveAlteracao)
            assertNull(v.impressaoDigital)
        }
    }

    @Test
    fun `backup forcado ignora a checagem mas ainda devolve a impressao para ser salva`() = runTest {
        todosDestinos.forEach { destino ->
            coEvery { preferenciasGlobaisDataStore.obterImpressaoDigitalBackup(destino) } returns "FP-ATUAL"

            val v = useCase.verificar(destino, forcar = true)

            assertTrue("destino $destino", v.houveAlteracao)
            assertEquals("FP-ATUAL", v.impressaoDigital)
        }
    }

    @Test
    fun `registrar sucesso salva a impressao calculada antes do backup`() = runTest {
        useCase.registrarSucesso(TipoBackupDestino.ONE_DRIVE, VerificacaoBackup(true, "FP-ANTES"))

        coVerify(exactly = 1) {
            preferenciasGlobaisDataStore.salvarImpressaoDigitalBackup(TipoBackupDestino.ONE_DRIVE, "FP-ANTES")
        }
    }

    @Test
    fun `registrar sucesso sem impressao nao salva nada`() = runTest {
        useCase.registrarSucesso(TipoBackupDestino.LOCAL, VerificacaoBackup(true, null))

        coVerify(exactly = 0) { preferenciasGlobaisDataStore.salvarImpressaoDigitalBackup(any(), any()) }
    }

    @Test
    fun `registrar sem alteracao confirma o destino em dia`() = runTest {
        useCase.registrarSemAlteracao(TipoBackupDestino.GOOGLE_DRIVE)

        coVerify(exactly = 1) { preferenciasGlobaisDataStore.registrarBackupEmDia(TipoBackupDestino.GOOGLE_DRIVE) }
    }

    @Test
    fun `sem atividade em ponto ou auditoria apos o ultimo backup deve retornar false`() = runTest {
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns flowOf(prefsComUltimoBackupLocal(1_000L))
        coEvery { pontoDao.buscarUltimaAtualizacao() } returns 500L
        coEvery { auditLogDao.buscarLogMaisRecenteRelevanteParaBackup() } returns null

        val resultado = useCase(TipoBackupDestino.LOCAL)

        assertFalse(resultado)
    }

    @Test
    fun `ponto atualizado apos o ultimo backup deve retornar true`() = runTest {
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns flowOf(prefsComUltimoBackupLocal(1_000L))
        coEvery { pontoDao.buscarUltimaAtualizacao() } returns 2_000L
        coEvery { auditLogDao.buscarLogMaisRecenteRelevanteParaBackup() } returns null

        val resultado = useCase(TipoBackupDestino.LOCAL)

        assertTrue(resultado)
    }

    @Test
    fun `apenas log de auditoria de ponto apos o ultimo backup deve retornar true`() = runTest {
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns flowOf(prefsComUltimoBackupLocal(1_000L))
        coEvery { pontoDao.buscarUltimaAtualizacao() } returns 500L
        val criadoEmDepoisDoBackup = LocalDateTime.now()
        coEvery { auditLogDao.buscarLogMaisRecenteRelevanteParaBackup() } returns AuditLogEntity(
            id = 1L,
            entidade = "pontos",
            entidadeId = 42L,
            acao = AcaoAuditoria.UPDATE,
            criadoEm = criadoEmDepoisDoBackup
        )
        val timestampLogMillis = criadoEmDepoisDoBackup
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns
            flowOf(prefsComUltimoBackupLocal(timestampLogMillis - 1))

        val resultado = useCase(TipoBackupDestino.LOCAL)

        assertTrue(resultado)
    }

    @Test
    fun `deve ler o timestamp do destino correto para cada tipo de backup`() = runTest {
        val prefs = PreferenciasGlobais(
            ultimoBackupLocal = 100L,
            ultimoBackupNuvem = 200L,
            ultimoBackupDropbox = 300L,
            ultimoBackupOneDrive = 400L
        )
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns flowOf(prefs)
        coEvery { pontoDao.buscarUltimaAtualizacao() } returns 250L
        coEvery { auditLogDao.buscarLogMaisRecenteRelevanteParaBackup() } returns null

        assertTrue(useCase(TipoBackupDestino.LOCAL))
        assertTrue(useCase(TipoBackupDestino.GOOGLE_DRIVE))
        assertFalse(useCase(TipoBackupDestino.DROPBOX))
        assertFalse(useCase(TipoBackupDestino.ONE_DRIVE))
    }
}
