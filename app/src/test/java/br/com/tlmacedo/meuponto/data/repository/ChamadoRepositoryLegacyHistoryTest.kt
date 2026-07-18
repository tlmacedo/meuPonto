package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoApiService
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.util.security.ChamadoSyncHasher
import br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ChamadoRepositoryLegacyHistoryTest {

    @Test
    fun `historico fechado e evento desconhecido nao derrubam observacao`() = runTest {
        val chamadoDao = mockk<ChamadoDao>(relaxed = true)
        every { chamadoDao.observarTodoHistorico() } returns flowOf(
            listOf(
                historico(id = 1, statusNovo = "FECHADO"),
                historico(id = 2, statusNovo = "STATUS_FUTURO_DESCONHECIDO"),
            )
        )
        val repository = ChamadoRepositoryImpl(
            context = mockk<Context>(relaxed = true),
            chamadoDao = chamadoDao,
            chamadoApiService = mockk<ChamadoApiService>(relaxed = true),
            authRepository = mockk<AuthRepository>(relaxed = true),
            syncHasher = mockk<ChamadoSyncHasher>(relaxed = true),
            chamadoSyncRepository = mockk<ChamadoSyncRepository>(relaxed = true),
            chamadoSyncScheduler = mockk<ChamadoSyncScheduler>(relaxed = true),
        )

        val result = repository.observarTodoHistorico().first()

        assertThat(result).hasSize(1)
        assertThat(result.single().id).isEqualTo(1)
        assertThat(result.single().statusNovo).isEqualTo(StatusChamado.RESOLVIDO)
        assertThat(result.single().mensagem).isEqualTo("Mensagem 1")
    }

    private fun historico(id: Long, statusNovo: String) = HistoricoChamadoEntity(
        id = id,
        chamadoId = 10,
        chamadoIdentificador = "CHM-10",
        statusAnterior = "RESOLVIDO",
        statusNovo = statusNovo,
        mensagem = "Mensagem $id",
        autor = "Sistema",
        criadoEm = "2026-05-25T14:35:47",
    )
}
