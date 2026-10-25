package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.data.local.database.entity.CloudSyncQueueEntity
import br.com.tlmacedo.meuponto.domain.model.SincronizacaoStatus
import br.com.tlmacedo.meuponto.presentation.components.EstiloVisualizacaoTurno
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Caracteriza o status de sincronização e as preferências visuais observadas pela Home. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelPreferenciasSyncCaracterizacaoTest {

    private val fixture = HomeViewModelFixture()

    @After
    fun tearDown() = fixture.encerrar()

    private fun entidade(erro: String?) = mockk<CloudSyncQueueEntity>(relaxed = true).also {
        every { it.ultimoErro } returns erro
    }

    @Test
    fun `fila vazia significa sincronizado`() {
        every { fixture.cloudSyncQueueDao.observarTodos() } returns flowOf(emptyList())
        fixture.iniciar()
        assertEquals(SincronizacaoStatus.Sincronizado, fixture.estado.sincronizacaoStatus)
    }

    @Test
    fun `fila com erro significa erro e sem erro significa pendente com a contagem`() {
        every { fixture.cloudSyncQueueDao.observarTodos() } returns flowOf(listOf(entidade(null), entidade("x")))
        fixture.iniciar()
        assertEquals(SincronizacaoStatus.Erro, fixture.estado.sincronizacaoStatus)
    }

    @Test
    fun `fila sem erros mostra pendente com o tamanho`() {
        every { fixture.cloudSyncQueueDao.observarTodos() } returns flowOf(listOf(entidade(null), entidade(null)))
        every { fixture.cloudSyncQueueDao.contarPendentes() } returns flowOf(0)
        fixture.iniciar()
        assertEquals(SincronizacaoStatus.Pendente(2), fixture.estado.sincronizacaoStatus)
    }

    @Test
    fun `preferencias observadas alimentam o estado`() {
        every { fixture.preferenciasRepository.observarManterResumoBotaoRegistroFixos() } returns MutableStateFlow(true)
        every { fixture.preferenciasRepository.observarEstiloVisualizacaoTurno() } returns
            flowOf(EstiloVisualizacaoTurno.BLOCOS.key)
        fixture.iniciar()

        assertTrue(fixture.estado.manterResumoBotaoRegistroFixos)
        assertEquals(EstiloVisualizacaoTurno.BLOCOS.key, fixture.estado.estiloVisualizacaoTurno)
    }

    @Test
    fun `definir resumo e botao fixos atualiza o estado e persiste`() {
        fixture.iniciar()
        fixture.agir(HomeAction.DefinirResumoBotaoRegistroFixos(true))
        assertTrue(fixture.estado.manterResumoBotaoRegistroFixos)
        coVerify { fixture.preferenciasRepository.definirManterResumoBotaoRegistroFixos(true) }
    }
}
