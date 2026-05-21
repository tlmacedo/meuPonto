package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais
import br.com.tlmacedo.meuponto.domain.repository.CloudBackupRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class ConcluirAutenticacaoGoogleDriveUseCaseTest {

    private lateinit var cloudBackupRepository: CloudBackupRepository
    private lateinit var preferenciasGlobaisDataStore: PreferenciasGlobaisDataStore
    private lateinit var useCase: ConcluirAutenticacaoGoogleDriveUseCase

    @Before
    fun setup() {
        cloudBackupRepository = mockk()
        preferenciasGlobaisDataStore = mockk(relaxed = true)
        every { preferenciasGlobaisDataStore.preferenciasGlobais } returns flowOf(
            PreferenciasGlobais(
                backupAutomaticoAtivo = true,
                backupNuvemAtivo = true
            )
        )
        useCase = ConcluirAutenticacaoGoogleDriveUseCase(
            cloudBackupRepository = cloudBackupRepository,
            preferenciasGlobaisDataStore = preferenciasGlobaisDataStore
        )
    }

    @Test
    fun `token vazio retorna erro e nao salva preferencias`() = runTest {
        val resultado = useCase("")

        assertThat(resultado).isInstanceOf(ConcluirAutenticacaoGoogleDriveUseCase.Resultado.Erro::class.java)
        coVerify(exactly = 0) {
            preferenciasGlobaisDataStore.salvarBackup(
                backupAutomaticoAtivo = any(),
                backupNuvemAtivo = any(),
                contaGoogle = any()
            )
        }
    }

    @Test
    fun `token valido salva conta obtida preservando preferencias de backup`() = runTest {
        coEvery { cloudBackupRepository.obterEmailContaAutenticada("token") } returns "user@example.com"

        val resultado = useCase("token")

        assertThat(resultado).isEqualTo(
            ConcluirAutenticacaoGoogleDriveUseCase.Resultado.Sucesso("user@example.com")
        )
        coVerify {
            preferenciasGlobaisDataStore.salvarBackup(
                backupAutomaticoAtivo = true,
                backupNuvemAtivo = true,
                contaGoogle = "user@example.com"
            )
        }
    }

    @Test
    fun `token valido sem email salva conta padrao`() = runTest {
        coEvery { cloudBackupRepository.obterEmailContaAutenticada("token") } returns null

        val resultado = useCase("token")

        assertThat(resultado).isEqualTo(
            ConcluirAutenticacaoGoogleDriveUseCase.Resultado.Sucesso("Google Drive autorizado")
        )
        coVerify {
            preferenciasGlobaisDataStore.salvarBackup(
                backupAutomaticoAtivo = true,
                backupNuvemAtivo = true,
                contaGoogle = "Google Drive autorizado"
            )
        }
    }
}
