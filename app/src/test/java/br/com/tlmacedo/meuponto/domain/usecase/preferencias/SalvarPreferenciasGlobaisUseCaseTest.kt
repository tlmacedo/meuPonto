package br.com.tlmacedo.meuponto.domain.usecase.preferencias

import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.FormatoData
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.FormatoHora
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.TemaEscuro
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek

class SalvarPreferenciasGlobaisUseCaseTest {

    private lateinit var dataStore: PreferenciasGlobaisDataStore
    private lateinit var useCase: SalvarPreferenciasGlobaisUseCase

    @Before
    fun setup() {
        dataStore = mockk(relaxed = true)
        useCase = SalvarPreferenciasGlobaisUseCase(dataStore)
    }

    @Test
    fun `salvarAparencia deve delegar para o dataStore`() = runTest {
        useCase.salvarAparencia(
            temaEscuro = TemaEscuro.SISTEMA,
            usarCoresDoSistema = true,
            corDestaque = 0xFF0000L
        )
        coVerify {
            dataStore.salvarAparencia(
                TemaEscuro.SISTEMA,
                true,
                0xFF0000L
            )
        }
    }

    @Test
    fun `salvarNotificacoes deve delegar para o dataStore`() = runTest {
        useCase.salvarNotificacoes(
            lembretePontoAtivo = true,
            alertaFeriadoAtivo = false,
            alertaBancoHorasAtivo = true,
            antecedenciaAlertaFeriadoDias = 3
        )
        coVerify {
            dataStore.salvarNotificacoes(true, false, true, 3)
        }
    }

    @Test
    fun `salvarLocalizacao deve delegar para o dataStore`() = runTest {
        useCase.salvarLocalizacao(
            nome = "Escritório",
            latitude = -3.1190,
            longitude = -60.0217,
            raioGeofencing = 100,
            registroAutomatico = false
        )
        coVerify {
            dataStore.salvarLocalizacao("Escritório", -3.1190, -60.0217, 100, false)
        }
    }

    @Test
    fun `salvarFormatos deve delegar para o dataStore`() = runTest {
        useCase.salvarFormatos(
            formatoData = FormatoData.DD_MM_YYYY,
            formatoHora = FormatoHora.H24,
            primeiroDiaSemana = DayOfWeek.MONDAY
        )
        coVerify {
            dataStore.salvarFormatos(FormatoData.DD_MM_YYYY, FormatoHora.H24, DayOfWeek.MONDAY)
        }
    }

    @Test
    fun `salvarBackup deve delegar para o dataStore`() = runTest {
        useCase.salvarBackup(backupAutomaticoAtivo = true)
        coVerify { dataStore.salvarBackup(true) }
    }

    @Test
    fun `registrarBackupRealizado deve delegar para o dataStore`() = runTest {
        useCase.registrarBackupRealizado()
        coVerify { dataStore.registrarBackupRealizado() }
    }
}
