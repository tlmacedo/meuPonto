package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VerificarAtividadeDesdeUltimoBackupUseCaseTest {

    private lateinit var dataStore: PreferenciasGlobaisDataStore
    private lateinit var impressaoDigital: ImpressaoDigitalDadosBackup
    private lateinit var checkpointManager: DatabaseCheckpointManager
    private lateinit var useCase: VerificarAtividadeDesdeUltimoBackupUseCase

    private val todosDestinos = TipoBackupDestino.values().toList()

    @Before
    fun setup() {
        dataStore = mockk(relaxed = true)
        impressaoDigital = mockk()
        checkpointManager = mockk(relaxed = true)
        coEvery { dataStore.obterImpressaoDigitalBackup(any()) } returns null
        coEvery { impressaoDigital.calcular(any()) } returns "FP-ATUAL"
        every { checkpointManager.checkpointsDeBackupOcupados } returns 0L
        useCase = VerificarAtividadeDesdeUltimoBackupUseCase(dataStore, impressaoDigital, checkpointManager)
    }

    @Test
    fun `impressao igual a salva do destino indica sem alteracao nos 4 destinos`() = runTest {
        todosDestinos.forEach { destino ->
            coEvery { dataStore.obterImpressaoDigitalBackup(destino) } returns "FP-ATUAL"

            val v = useCase.verificar(destino)

            assertFalse("destino $destino", v.houveAlteracao)
            assertEquals("FP-ATUAL", v.impressaoDigital)
        }
    }

    @Test
    fun `impressao diferente da salva indica alteracao nos 4 destinos`() = runTest {
        todosDestinos.forEach { destino ->
            coEvery { dataStore.obterImpressaoDigitalBackup(destino) } returns "FP-ANTIGO"
            assertTrue("destino $destino", useCase.verificar(destino).houveAlteracao)
        }
    }

    @Test
    fun `impressao salva de um destino nao vale para outro`() = runTest {
        coEvery { dataStore.obterImpressaoDigitalBackup(TipoBackupDestino.LOCAL) } returns "FP-ATUAL"
        coEvery { dataStore.obterImpressaoDigitalBackup(TipoBackupDestino.DROPBOX) } returns "FP-ANTIGO"

        assertFalse(useCase.verificar(TipoBackupDestino.LOCAL).houveAlteracao)
        assertTrue(useCase.verificar(TipoBackupDestino.DROPBOX).houveAlteracao)
    }

    @Test
    fun `sem impressao salva do destino sempre houve alteracao e devolve a impressao atual`() = runTest {
        todosDestinos.forEach { destino ->
            coEvery { dataStore.obterImpressaoDigitalBackup(destino) } returns null

            val v = useCase.verificar(destino)

            assertTrue("destino $destino", v.houveAlteracao)
            assertEquals("FP-ATUAL", v.impressaoDigital)
        }
    }

    @Test
    fun `somente o destino local inclui os DataStores no calculo`() = runTest {
        todosDestinos.forEach { destino -> useCase.verificar(destino) }

        io.mockk.coVerify(exactly = 1) { impressaoDigital.calcular(true) }
        io.mockk.coVerify(exactly = 3) { impressaoDigital.calcular(false) }
        useCase.verificar(TipoBackupDestino.LOCAL)
        io.mockk.coVerify(exactly = 2) { impressaoDigital.calcular(true) }
    }

    @Test
    fun `calculo da impressao que lanca excecao conta como alteracao e nao devolve impressao`() = runTest {
        coEvery { impressaoDigital.calcular(any()) } throws IllegalStateException("banco fechado")
        todosDestinos.forEach { destino ->
            coEvery { dataStore.obterImpressaoDigitalBackup(destino) } returns "FP-ATUAL"

            val v = useCase.verificar(destino)

            assertTrue("destino $destino", v.houveAlteracao)
            assertNull(v.impressaoDigital)
        }
    }

    @Test
    fun `backup forcado ignora a checagem mas ainda devolve a impressao para ser salva`() = runTest {
        todosDestinos.forEach { destino ->
            coEvery { dataStore.obterImpressaoDigitalBackup(destino) } returns "FP-ATUAL"

            val v = useCase.verificar(destino, forcar = true)

            assertTrue("destino $destino", v.houveAlteracao)
            assertEquals("FP-ATUAL", v.impressaoDigital)
        }
    }

    @Test
    fun `registrar sucesso salva a impressao calculada antes do backup`() = runTest {
        useCase.registrarSucesso(TipoBackupDestino.ONE_DRIVE, VerificacaoBackup(true, "FP-ANTES"))

        coVerify(exactly = 1) { dataStore.salvarImpressaoDigitalBackup(TipoBackupDestino.ONE_DRIVE, "FP-ANTES") }
    }

    @Test
    fun `registrar sucesso sem impressao nao salva nada`() = runTest {
        useCase.registrarSucesso(TipoBackupDestino.LOCAL, VerificacaoBackup(true, null))
        coVerify(exactly = 0) { dataStore.salvarImpressaoDigitalBackup(any(), any()) }
    }

    @Test
    fun `checkpoint ocupado durante o backup impede salvar a impressao`() = runTest {
        val v = useCase.verificar(TipoBackupDestino.GOOGLE_DRIVE)
        every { checkpointManager.checkpointsDeBackupOcupados } returns 1L

        useCase.registrarSucesso(TipoBackupDestino.GOOGLE_DRIVE, v)

        coVerify(exactly = 0) { dataStore.salvarImpressaoDigitalBackup(any(), any()) }
    }

    @Test
    fun `checkpoint ocupado anterior a verificacao nao impede salvar`() = runTest {
        every { checkpointManager.checkpointsDeBackupOcupados } returns 3L
        val v = useCase.verificar(TipoBackupDestino.DROPBOX)

        useCase.registrarSucesso(TipoBackupDestino.DROPBOX, v)

        coVerify(exactly = 1) { dataStore.salvarImpressaoDigitalBackup(TipoBackupDestino.DROPBOX, "FP-ATUAL") }
    }

    @Test
    fun `registrar sem alteracao confirma o destino em dia`() = runTest {
        useCase.registrarSemAlteracao(TipoBackupDestino.GOOGLE_DRIVE)
        coVerify(exactly = 1) { dataStore.registrarBackupEmDia(TipoBackupDestino.GOOGLE_DRIVE) }
    }
}
