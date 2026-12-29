package br.com.tlmacedo.meuponto.presentation.screen.historicociclos

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.CalcularSaldosDiariosPeriodoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ObterResumoPeriodoCompletoUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * C-20: o "Ciclo Atual" da tela Histórico de Ciclos mostra o saldo do CICLO do banco (a mesma série
 * usada nos ciclos fechados e que bate com a Home), e não o saldo desde o último dia de RH
 * (`calcularAteData` aplica o zeramento por período de RH e dava só o saldo do mês).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoricoCiclosViewModelCicloAtualTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val empregoId = 1L

    @Test
    fun `ciclo atual usa a serie do ciclo ate hoje e nao calcularAteData`() {
        val hoje = LocalDate.now()
        val inicioCiclo = hoje.minusMonths(3)
        val versao = VersaoJornada(
            id = 1L,
            empregoId = empregoId,
            dataInicio = inicioCiclo.minusMonths(1),
            bancoHorasHabilitado = true,
            periodoBancoMeses = 6,
            dataInicioCicloBancoAtual = inicioCiclo,
            zerarSaldoPeriodoRH = true,
            diaInicioFechamentoRH = 11
        )

        val emprego = mockk<ObterEmpregoAtivoUseCase>()
        every { emprego.observar() } returns flowOf(Emprego(id = empregoId, nome = "Teste"))
        val fechamentos = mockk<FechamentoPeriodoRepository>()
        coEvery { fechamentos.buscarPorEmpregoId(empregoId) } returns emptyList()
        val versoes = mockk<VersaoJornadaRepository>()
        coEvery { versoes.buscarVigente(empregoId) } returns versao

        val banco = mockk<CalcularBancoHorasUseCase>(relaxed = true)
        // O fim do ciclo (início + 6 meses - 1 dia) é futuro: o intervalo é limitado a hoje.
        coEvery {
            banco.calcularSerieBancoHistoricoNoIntervalo(empregoId, inicioCiclo, hoje)
        } returns mapOf(hoje.minusDays(1) to 500, hoje to 702)

        val context = mockk<android.content.Context>(relaxed = true)
        val vm = HistoricoCiclosViewModel(
            context = context,
            textos = resolvedorDeTeste(context),
            obterEmpregoAtivoUseCase = emprego,
            fechamentoPeriodoRepository = fechamentos,
            versaoJornadaRepository = versoes,
            calcularBancoHorasUseCase = banco,
            obterResumoPeriodoCompletoUseCase = mockk<ObterResumoPeriodoCompletoUseCase>(relaxed = true),
            calcularSaldosDiariosPeriodoUseCase = mockk<CalcularSaldosDiariosPeriodoUseCase>(relaxed = true)
        )

        val ciclos = vm.uiState.value.ciclos
        assertTrue("Deve haver o ciclo atual.", ciclos.isNotEmpty() && ciclos.first().isCicloAtual)
        assertEquals("Saldo do ciclo atual = último valor da série do ciclo.", 702, ciclos.first().saldoAtualMinutos)
        assertEquals(inicioCiclo, ciclos.first().dataInicio)
        coVerify(exactly = 0) { banco.calcularAteData(any(), any()) }
    }
}
