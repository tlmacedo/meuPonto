package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Caracteriza a carga do dia: emprego ativo, configuração, pontos, resumo e pendências. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelCargaDoDiaCaracterizacaoTest {

    private val emprego = Emprego(id = 5, nome = "Empresa")
    private val config = ConfiguracaoEmprego(empregoId = 5, habilitarNsr = true)
    private val fixture = HomeViewModelFixture(empregoAtivo = emprego, configuracao = config)
    private val hoje = LocalDate.now()

    private fun ponto(id: Long, data: LocalDate, hora: LocalTime) = Ponto(
        id = id,
        empregoId = 5,
        dataHora = LocalDateTime.of(data, hora),
        horaConsiderada = hora
    )

    private fun resumo(data: LocalDate, pontos: List<Ponto> = emptyList()) =
        ResumoDiaCompleto(data = data, resumoDia = ResumoDia(data = data), pontos = pontos)

    @After
    fun tearDown() = fixture.encerrar()

    @Test
    fun `emprego ativo e configuracao sao carregados no inicio`() {
        fixture.iniciar()
        assertEquals(emprego, fixture.estado.empregoAtivo)
        assertEquals(config, fixture.estado.configuracaoEmprego)
    }

    @Test
    fun `resumo observado preenche pontos, resumo e encerra o carregamento`() {
        val pontos = listOf(ponto(1, hoje, LocalTime.of(8, 0)))
        val completo = resumo(hoje, pontos)
        every { fixture.obterResumoDiaCompletoUseCase.observar(5, hoje) } returns flowOf(completo)

        fixture.iniciar()

        assertEquals(pontos, fixture.estado.pontosHoje)
        assertSame(completo, fixture.estado.resumoDiaCompleto)
        assertEquals(completo.resumoDia, fixture.estado.resumoDia)
        assertFalse(fixture.estado.isLoading)
        assertFalse(fixture.estado.isResumoDiaCalculando)
        coVerify { fixture.resolverFotoPontoUseCase(pontos.first()) }
        coVerify { fixture.syncPontoStatusWithWearUseCase() }
    }

    @Test
    fun `dia diferente de hoje nao sincroniza o Wear`() {
        val ontem = hoje.minusDays(1)
        every { fixture.obterResumoDiaCompletoUseCase.observar(5, any()) } returns flowOf(resumo(ontem))
        fixture.iniciar { /* estado inicial usa hoje; navegamos depois */ }
        clearMocks(fixture.syncPontoStatusWithWearUseCase, answers = false)

        fixture.agir(HomeAction.SelecionarData(ontem))

        coVerify(exactly = 0) { fixture.syncPontoStatusWithWearUseCase() }
        assertEquals(ontem, fixture.estado.dataSelecionada)
    }

    @Test
    fun `validacao de integridade preenche a pendencia do dia e a de hoje`() {
        val pendencia = mockk<PendenciaDia>(relaxed = true)
        every { pendencia.data } returns hoje
        every { fixture.obterResumoDiaCompletoUseCase.observar(5, hoje) } returns
            flowOf(resumo(hoje, listOf(ponto(1, hoje, LocalTime.of(8, 0)))))
        coEvery { fixture.validarIntegridadeDiaUseCase(any(), any(), any()) } returns pendencia

        fixture.iniciar()

        assertSame(pendencia, fixture.estado.pendenciaDiaSelecionado)
        assertSame(pendencia, fixture.estado.inconsistenciaHoje)
    }

    @Test
    fun `pendencias gerais consolidam os grupos sem repetir datas, da mais recente para a mais antiga`() {
        val p1 = mockk<PendenciaDia>(relaxed = true).also { every { it.data } returns hoje.minusDays(5) }
        val p2 = mockk<PendenciaDia>(relaxed = true).also { every { it.data } returns hoje.minusDays(1) }
        val repetida = mockk<PendenciaDia>(relaxed = true).also { every { it.data } returns hoje.minusDays(5) }
        coEvery { fixture.listarPendenciasPontoUseCase(5, any(), any()) } returns
            ListarPendenciasPontoUseCase.ResultadoPendencias(
                bloqueados = listOf(p1),
                pendentes = listOf(p2),
                informativos = listOf(repetida),
                emAndamento = emptyList(),
                normais = emptyList()
            )

        fixture.iniciar()

        assertEquals(listOf(p2, p1), fixture.estado.pendenciasGerais)
    }

    @Test
    fun `falha ao listar pendencias gerais nao altera o estado`() {
        coEvery { fixture.listarPendenciasPontoUseCase(any(), any(), any()) } throws IllegalStateException("x")
        fixture.iniciar()
        assertEquals(emptyList<PendenciaDia>(), fixture.estado.pendenciasGerais)
    }

    @Test
    fun `selecionar data e destacar por ponto resolve o item do turno apos carregar os intervalos`() {
        val data = hoje.minusDays(3)
        val pontos = listOf(
            ponto(11, data, LocalTime.of(8, 0)),
            ponto(12, data, LocalTime.of(12, 0))
        )
        val completo = resumo(data, pontos)
        every { fixture.obterResumoDiaCompletoUseCase.observar(5, data) } returns flowOf(completo)
        fixture.iniciar()

        fixture.agir(HomeAction.SelecionarDataEDestacarItem(data = data, itemKey = null, pontoId = 12))

        assertEquals("intervalo-11", fixture.estado.itemKeyParaDestacar)
        fixture.agir(HomeAction.LimparItemDestacado)
        assertNull(fixture.estado.itemKeyParaDestacar)
    }

    @Test
    fun `selecionar data e destacar com itemKey grava a chave imediatamente`() {
        fixture.iniciar()
        fixture.agir(HomeAction.SelecionarDataEDestacarItem(data = hoje.minusDays(2), itemKey = "ausencia-4", pontoId = null))
        assertEquals("ausencia-4", fixture.estado.itemKeyParaDestacar)
    }

    @Test
    fun `recarregar configuracao busca de novo no repositorio`() {
        fixture.iniciar()
        val nova = config.copy(habilitarNsr = false)
        coEvery { fixture.configuracaoEmpregoRepository.buscarPorEmpregoId(5) } returns nova

        fixture.agir(HomeAction.RecarregarConfiguracaoEmprego)

        assertEquals(nova, fixture.estado.configuracaoEmprego)
        assertNotNull(fixture.estado.empregoAtivo)
    }

    @Test
    fun `dismissar o popup de inconsistencia marca a flag`() {
        fixture.iniciar()
        fixture.viewModel.dismissarPopupInconsistencia()
        fixture.rodar()
        assertEquals(true, fixture.estado.inconsistenciaPopupDismissed)
    }
}
