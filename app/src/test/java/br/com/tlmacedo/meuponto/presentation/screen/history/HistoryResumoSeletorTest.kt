package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.usecase.banco.PeriodoCicloBanco
import io.mockk.coVerify
import io.mockk.every
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/** Seletor Mês de RH | Ciclo do banco (Task 4): visibilidade, rótulos por modo, ação e memoização do ciclo. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryResumoSeletorTest {

    private val h = HistoryVmHarness()

    private val versaoComBanco = VersaoJornada(
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 1, 1),
        diaInicioFechamentoRH = 11,
        bancoHorasHabilitado = true,
        periodoBancoMeses = 3,
        dataInicioCicloBancoAtual = LocalDate.of(2026, 10, 1)
    )

    private fun estado(ciclo: Boolean, banco: Boolean = true, dia: LocalDate = LocalDate.of(2026, 10, 25)) =
        HistoryUiState(
            diaInicioFechamento = 11,
            diaVisivel = dia,
            resumoPorCiclo = ciclo,
            bancoHorasHabilitado = banco,
            versaoCiclo = if (banco) versaoComBanco else null
        )

    @Before fun setUp() = h.preparar()

    @After fun tearDown() = h.encerrar()

    @Test
    fun `seletor so e desenhado com banco de horas habilitado`() {
        assertTrue(seletorResumoVisivel(estado(ciclo = false, banco = true)))
        assertFalse(seletorResumoVisivel(estado(ciclo = false, banco = false)))
        assertFalse(seletorResumoVisivel(estado(ciclo = true, banco = false)))
    }

    @Test
    fun `rotulos do cartao no modo Mes de RH seguem o mes de RH`() {
        val rotulos = estado(ciclo = false).rotulosDoResumo(recursosHistorico)

        assertEquals("Outubro de 2026", rotulos.nome)
        assertEquals("11/10 a 10/11", rotulos.intervalo)
    }

    @Test
    fun `rotulos do cartao no modo Ciclo mostram Ciclo do banco e o intervalo do ciclo`() {
        val rotulos = estado(ciclo = true).rotulosDoResumo(recursosHistorico)

        assertEquals("Ciclo do banco", rotulos.nome)
        assertEquals("01/10/26 a 31/12/26", rotulos.intervalo)
    }

    @Test
    fun `preferencia Ciclo sem banco cai no Mes de RH nos rotulos`() {
        val rotulos = estado(ciclo = true, banco = false).rotulosDoResumo(recursosHistorico)

        assertEquals("Outubro de 2026", rotulos.nome)
    }

    @Test
    fun `rotulo da folha de detalhes por modo`() {
        assertEquals("Mês de RH · 11/10 a 10/11", estado(ciclo = false).rotuloFolhaDetalhes(recursosHistorico))
        assertEquals("Ciclo do banco · 01/10/26 a 31/12/26", estado(ciclo = true).rotuloFolhaDetalhes(recursosHistorico))
    }

    @Test
    fun `ciclo que comecou no passado e termina no futuro nao e previsao`() {
        val hoje = LocalDate.now()
        val versao = versaoComBanco.copy(dataInicioCicloBancoAtual = hoje.minusDays(10), periodoBancoMeses = 0, periodoBancoDias = 30)
        val estado = estado(ciclo = true, dia = hoje).copy(versaoCiclo = versao)

        assertTrue(estado.periodoResumoVisivel.dataFim.isAfter(hoje))
        assertFalse(estado.rotulosDoResumo(recursosHistorico).previsao)
    }

    @Test
    fun `ciclo que ainda nao comecou e previsao`() {
        val hoje = LocalDate.now()
        val versao = versaoComBanco.copy(dataInicioCicloBancoAtual = hoje.minusDays(10), periodoBancoMeses = 0, periodoBancoDias = 30)
        val estado = estado(ciclo = true, dia = hoje.plusDays(60)).copy(versaoCiclo = versao)

        assertTrue(estado.rotulosDoResumo(recursosHistorico).previsao)
    }

    @Test
    fun `a acao grava a preferencia de resumo por ciclo`() {
        every { h.preferenciasRepository.observarHistoricoResumoCiclo() } returns MutableStateFlow(false)
        val viewModel = h.criarViewModel()

        viewModel.onAction(HistoryAction.DefinirResumoCiclo(true))
        h.avancar()
        viewModel.onAction(HistoryAction.DefinirResumoCiclo(false))
        h.avancar()

        coVerify(exactly = 1) { h.preferenciasRepository.definirHistoricoResumoCiclo(true) }
        coVerify(exactly = 1) { h.preferenciasRepository.definirHistoricoResumoCiclo(false) }
    }

    // ---- Memoização do ciclo ----

    @Test
    fun `memo devolve o mesmo periodo e nao recalcula para dias do mesmo ciclo`() {
        var calculos = 0
        val memo = MemoCicloVisivel { dia, versao ->
            calculos++
            br.com.tlmacedo.meuponto.domain.usecase.banco.periodoDoCicloBanco(dia, versao)
        }

        val a = memo.obter(LocalDate.of(2026, 10, 25), versaoComBanco)
        val b = memo.obter(LocalDate.of(2026, 10, 25), versaoComBanco)
        val c = memo.obter(LocalDate.of(2026, 12, 1), versaoComBanco.copy())

        assertEquals(PeriodoHistorico(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31), DIA_FECHAMENTO_CICLO), a)
        assertSame(a, b)
        assertSame(a, c)
        assertEquals(1, calculos)
    }

    @Test
    fun `memo recalcula em outro ciclo ou com outra versao`() {
        var calculos = 0
        val memo = MemoCicloVisivel { dia, versao ->
            calculos++
            br.com.tlmacedo.meuponto.domain.usecase.banco.periodoDoCicloBanco(dia, versao)
        }

        val a = memo.obter(LocalDate.of(2026, 10, 25), versaoComBanco)
        val outroCiclo = memo.obter(LocalDate.of(2026, 8, 1), versaoComBanco)
        val outraVersao = memo.obter(LocalDate.of(2026, 8, 1), versaoComBanco.copy(periodoBancoMeses = 1))

        assertNotSame(a, outroCiclo)
        assertEquals(LocalDate.of(2026, 7, 1), outroCiclo?.dataInicio)
        assertEquals(LocalDate.of(2026, 8, 1), outraVersao?.dataInicio)
        assertEquals(3, calculos)
    }

    @Test
    fun `memo nao guarda resultado nulo`() {
        val memo = MemoCicloVisivel { _, _ -> null as PeriodoCicloBanco? }

        assertNull(memo.obter(LocalDate.of(2026, 10, 25), versaoComBanco))
    }
}
