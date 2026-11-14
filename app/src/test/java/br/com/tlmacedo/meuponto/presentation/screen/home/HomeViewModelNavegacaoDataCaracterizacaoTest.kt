package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.coEvery
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Caracteriza a navegação entre dias, a prévia de dias vizinhos e o seletor de data. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelNavegacaoDataCaracterizacaoTest {

    private val emprego = Emprego(id = 5, nome = "Empresa")
    private val fixture = HomeViewModelFixture(empregoAtivo = emprego)
    private val hoje = LocalDate.now()

    @After
    fun tearDown() = fixture.encerrar()

    @Test
    fun `trocar de data zera os dados do dia ate a nova carga`() {
        fixture.iniciar()
        val alvo = hoje.minusDays(4)

        fixture.viewModel.onAction(HomeAction.SelecionarData(alvo))

        // Antes de rodar o dispatcher: o estado ja foi zerado de forma sincrona.
        val estado = fixture.estado
        assertEquals(alvo, estado.dataSelecionada)
        assertTrue(estado.pontosHoje.isEmpty())
        assertNull(estado.resumoDiaCompleto)
        assertNull(estado.bancoHorasDiaAnteriorMinutos)
        assertNull(estado.pendenciaDiaSelecionado)
        assertTrue(estado.isLoading)
        assertEquals(ResumoDia(data = alvo), estado.resumoDia)
    }

    @Test
    fun `trocar de data fecha os modais de ponto abertos`() {
        fixture.iniciar()
        val ponto = Ponto(id = 1, empregoId = 5, dataHora = LocalDateTime.now(), horaConsiderada = LocalTime.now())
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))
        fixture.agir(HomeAction.AbrirExclusaoModal(ponto))
        assertTrue(fixture.estado.temModalAberto)

        fixture.agir(HomeAction.SelecionarData(hoje.minusDays(1)))

        assertFalse(fixture.estado.temModalAberto)
    }

    @Test
    fun `seletor de data abre e fecha`() {
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirDatePicker)
        assertTrue(fixture.estado.showDatePicker)
        fixture.agir(HomeAction.FecharDatePicker)
        assertFalse(fixture.estado.showDatePicker)
    }

    @Test
    fun `previa do dia le o resumo pontual sem alterar o estado`() = runTest {
        fixture.iniciar()
        val data = hoje.minusDays(1)
        val ponto = Ponto(id = 1, empregoId = 5, dataHora = LocalDateTime.of(data, LocalTime.of(8, 0)), horaConsiderada = LocalTime.of(8, 0))
        coEvery { fixture.obterResumoDiaCompletoUseCase(5, data) } returns
            ResumoDiaCompleto(data = data, resumoDia = ResumoDia(data = data), pontos = listOf(ponto))
        val antes = fixture.estado

        val previa = fixture.viewModel.carregarPreviaDia(data)

        assertEquals(data, previa.data)
        assertFalse(previa.carregando)
        assertTrue(previa.temPontos)
        assertEquals(antes, fixture.estado)
    }

    @Test
    fun `previa do dia degrada para vazia quando a leitura falha`() = runTest {
        fixture.iniciar()
        val data = hoje.minusDays(2)
        coEvery { fixture.obterResumoDiaCompletoUseCase(5, data) } throws IllegalStateException("falha")

        val previa = fixture.viewModel.carregarPreviaDia(data)

        assertEquals(DiaPreviewUiState(data = data, carregando = false), previa)
    }

    @Test
    fun `previa sem emprego ativo devolve estado vazio`() = runTest {
        val semEmprego = HomeViewModelFixture()
        try {
            semEmprego.iniciar()
            val previa = semEmprego.viewModel.carregarPreviaDia(hoje)
            assertEquals(DiaPreviewUiState(data = hoje, carregando = false), previa)
        } finally {
            semEmprego.encerrar()
        }
    }

    @Test
    fun `marca de saida antiga nao desfaz data escolhida depois da saida`() {
        fixture.iniciar()
        // Deep link/toque no Histórico escolhe o dia agora; a saída registrada é bem anterior.
        val alvo = hoje.minusDays(1)
        fixture.agir(HomeAction.SelecionarData(alvo))

        val saiuHaMuito = System.currentTimeMillis() - HomeRetornoAoDiaAtual.LIMITE_SEGUNDO_PLANO_MS - 1_000
        fixture.agir(HomeAction.RetornouAoPrimeiroPlano(saiuHaMuito))

        assertEquals(alvo, fixture.estado.dataSelecionada)
    }

    @Test
    fun `retornar ao primeiro plano rapidamente mantem o dia selecionado`() {
        fixture.iniciar()
        val alvo = hoje.minusDays(1)
        fixture.agir(HomeAction.SelecionarData(alvo))

        fixture.agir(HomeAction.RetornouAoPrimeiroPlano(System.currentTimeMillis() - 5_000))

        assertEquals(alvo, fixture.estado.dataSelecionada)
    }
}
