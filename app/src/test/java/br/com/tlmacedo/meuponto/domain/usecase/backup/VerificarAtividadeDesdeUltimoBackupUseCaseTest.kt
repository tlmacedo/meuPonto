package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.database.dao.AuditLogDao
import br.com.tlmacedo.meuponto.data.local.database.dao.PontoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.AuditLogEntity
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class VerificarAtividadeDesdeUltimoBackupUseCaseTest {

    private lateinit var pontoDao: PontoDao
    private lateinit var auditLogDao: AuditLogDao
    private lateinit var preferenciasGlobaisDataStore: PreferenciasGlobaisDataStore
    private lateinit var useCase: VerificarAtividadeDesdeUltimoBackupUseCase

    private fun prefsComUltimoBackupLocal(timestamp: Long): PreferenciasGlobais =
        PreferenciasGlobais(ultimoBackupLocal = timestamp)

    @Before
    fun setup() {
        pontoDao = mockk()
        auditLogDao = mockk()
        preferenciasGlobaisDataStore = mockk()
        useCase = VerificarAtividadeDesdeUltimoBackupUseCase(
            pontoDao = pontoDao,
            auditLogDao = auditLogDao,
            preferenciasGlobaisDataStore = preferenciasGlobaisDataStore
        )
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
