package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

class DescansoOuFeriadoProviderTest {

    private val feriados = mockk<FeriadoRepository>()
    private val versoes = mockk<VersaoJornadaRepository>()
    private val horarios = mockk<HorarioDiaSemanaRepository>()
    private val provider = DescansoOuFeriadoProvider(feriados, versoes, horarios)

    // Referência: segunda-feira 2026-10-12
    private val hoje = LocalDate.of(2026, 10, 12)

    private fun semanaComercial() = DiaSemana.entries.map {
        HorarioDiaSemana.criarPadrao(empregoId = 1, diaSemana = it)
    }

    private fun preparar(feriadosCadastrados: List<Feriado> = emptyList(), horariosSemana: List<HorarioDiaSemana> = semanaComercial()) {
        coEvery { feriados.buscarTodosAtivos() } returns feriadosCadastrados
        coEvery { versoes.buscarPorEmpregoEData(1L, any()) } returns VersaoJornada(id = 5, empregoId = 1, dataInicio = hoje.minusYears(1))
        coEvery { horarios.buscarPorVersaoJornada(5L) } returns horariosSemana
    }

    @Test
    fun `domingo sem expediente e descanso`() = runTest {
        preparar()
        assertTrue(provider.para(1L, hoje)(LocalDate.of(2026, 10, 18)))
    }

    @Test
    fun `feriado cadastrado em dia util e descanso`() = runTest {
        val natal = Feriado(nome = "Natal", tipo = TipoFeriado.NACIONAL, diaMes = MonthDay.of(12, 25))
        preparar(listOf(natal))
        // 25/12/2026 é sexta-feira
        assertTrue(provider.para(1L, hoje)(LocalDate.of(2026, 12, 25)))
    }

    @Test
    fun `dia util comum nao e descanso`() = runTest {
        preparar()
        assertFalse(provider.para(1L, hoje)(LocalDate.of(2026, 10, 14)))
    }

    @Test
    fun `dia util sem expediente na jornada do emprego e descanso`() = runTest {
        val semSexta = semanaComercial().map {
            if (it.diaSemana == DiaSemana.SEXTA) it.copy(ativo = false, cargaHorariaMinutos = 0) else it
        }
        preparar(horariosSemana = semSexta)
        assertTrue(provider.para(1L, hoje)(LocalDate.of(2026, 10, 16)))
    }
}
