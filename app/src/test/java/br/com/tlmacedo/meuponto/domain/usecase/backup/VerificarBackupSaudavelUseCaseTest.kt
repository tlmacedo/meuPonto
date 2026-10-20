package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class VerificarBackupSaudavelUseCaseTest {

    private val dataStore = mockk<PreferenciasGlobaisDataStore>()
    private val useCase = VerificarBackupSaudavelUseCase(dataStore)
    private val haDezDias = Instant.now().minus(10, ChronoUnit.DAYS).toEpochMilli()

    @Test
    fun `backup antigo sem confirmacao de em dia fica atrasado`() = runTest {
        every { dataStore.preferenciasGlobais } returns flowOf(PreferenciasGlobais(ultimoBackupLocal = haDezDias))

        val status = useCase()

        assertEquals(VerificarBackupSaudavelUseCase.StatusBackup.Atrasado(10), status)
    }

    @Test
    fun `backup pulado por falta de alteracao e confirmado em dia nao gera alerta falso`() = runTest {
        every { dataStore.preferenciasGlobais } returns flowOf(
            PreferenciasGlobais(
                ultimoBackupLocal = haDezDias,
                backupLocalEmDiaEm = System.currentTimeMillis()
            )
        )

        assertEquals(VerificarBackupSaudavelUseCase.StatusBackup.Saudavel, useCase())
    }

    @Test
    fun `confirmacao da nuvem tambem vale`() = runTest {
        every { dataStore.preferenciasGlobais } returns flowOf(
            PreferenciasGlobais(ultimoBackupNuvem = haDezDias, backupNuvemEmDiaEm = System.currentTimeMillis())
        )

        assertEquals(VerificarBackupSaudavelUseCase.StatusBackup.Saudavel, useCase())
    }
}
