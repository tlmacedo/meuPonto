package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ValidarIntegridadeDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

/**
 * A janela lê TODOS os feriados (inclusive inativos, para a lista poder reativá-los); o caso de uso
 * descarta os inativos ao montar os dias, então o resumo do período não os conta (Task 10, minor).
 */
class HistoryCargaFeriadosTest {

    private val dia = LocalDate.of(2026, 3, 10)
    private val feriadosRecebidos = mutableMapOf<LocalDate, List<Feriado>>()

    private val obterResumoDia = mockk<ObterResumoDiaCompletoUseCase>(relaxed = true) {
        every {
            invokeComDados(
                data = any(), pontos = any(), ausencias = any(), feriados = any(), horarioDia = any(),
                cargaHorariaBasePadrao = any(), acrescimoPontes = any(), toleranciaIntervaloGlobal = any()
            )
        } answers {
            val data = firstArg<LocalDate>()
            feriadosRecebidos[data] = arg(4)
            ResumoDiaCompleto(data = data, resumoDia = ResumoDia(data = data))
        }
    }

    private val feriadoAtivo = Feriado(
        id = 1L,
        nome = "Feriado de teste",
        tipo = TipoFeriado.NACIONAL,
        diaMes = MonthDay.of(dia.monthValue, dia.dayOfMonth),
        ativo = true
    )
    private val feriadoInativo = feriadoAtivo.copy(ativo = false)

    private fun carregar(feriado: Feriado): CargaHistorico {
        val ponto = mockk<PontoRepository>(relaxed = true)
        every { ponto.observarPorEmpregoEPeriodo(any(), any(), any()) } returns flowOf(emptyList())
        val ausencia = mockk<AusenciaRepository>(relaxed = true)
        every { ausencia.observarAtivasPorEmprego(any()) } returns flowOf(emptyList())
        val feriados = mockk<FeriadoRepository>(relaxed = true)
        every { feriados.observarTodos() } returns flowOf(listOf(feriado))
        val ajustes = mockk<AjusteSaldoRepository>(relaxed = true)
        every { ajustes.observarPorEmprego(any()) } returns flowOf(emptyList())
        every { ponto.observarPorEmprego(any()) } returns flowOf(emptyList())
        val versoes = mockk<VersaoJornadaRepository>(relaxed = true)
        every { versoes.observarPorEmprego(any()) } returns flowOf(emptyList())
        val configuracoes = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
        every { configuracoes.observarPorEmpregoId(any()) } returns flowOf(null)
        val montar = MontarDiasHistoricoUseCase(
            versoes,
            mockk<HorarioDiaSemanaRepository>(relaxed = true),
            obterResumoDia,
            mockk<ValidarIntegridadeDiaUseCase>(relaxed = true),
            mockk<PontoRepository>(relaxed = true),
            mockk<br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository>(relaxed = true)
        )
        val carga = HistoryCarga(
            ponto, ausencia, feriados, ajustes,
            mockk<ResolverFotoPontoUseCase>(relaxed = true), montar,
            HistorySaldoCalculador(mockk<CalcularBancoHorasUseCase>(relaxed = true)),
            versoes, configuracoes
        )
        var resultado: CargaHistorico? = null
        runTest {
            resultado = carga.observarPorMes(
                1L, mockk(relaxed = true), null, dia.withDayOfMonth(1), dia.withDayOfMonth(31)
            ).first()
        }
        return resultado!!
    }

    @Test
    fun `feriado inativo chega a lista mas nao entra no calculo do dia nem no resumo`() {
        val carga = carregar(feriadoInativo)

        assertEquals(listOf(feriadoInativo), carga.resultado.todosFeriados)
        assertTrue(feriadosRecebidos[dia].orEmpty().isEmpty())
        assertEquals(0, carga.resultado.resumoPeriodo.quantidadeFeriados)
        assertTrue(carga.resultado.resumoPeriodo.nomesFeriados.isEmpty())
    }

    @Test
    fun `feriado ativo entra no calculo do dia`() {
        carregar(feriadoAtivo)

        assertEquals(listOf(feriadoAtivo), feriadosRecebidos[dia])
    }
}
