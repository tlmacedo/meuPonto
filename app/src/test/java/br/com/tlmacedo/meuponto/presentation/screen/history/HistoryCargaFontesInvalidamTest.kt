package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.YearMonth

/**
 * Cada fonte que entra na impressão digital do cache de saldos (ajustes, ausências, feriados,
 * pontos, versões de jornada e configuração do emprego) invalida o cache quando muda, nos dois
 * fluxos (janela e mês de RH). Review do PR #100, item E.
 */
@RunWith(Parameterized::class)
class HistoryCargaFontesInvalidamTest(
    @Suppress("unused") private val nome: String,
    private val fluxoDaJanela: Boolean,
    private val mudar: (Fontes) -> Unit
) {

    /** Uma fonte controlável por dado observado. */
    class Fontes {
        val pontos = MutableStateFlow(emptyList<Ponto>())
        val versoes = MutableStateFlow(emptyList<VersaoJornada>())
        val configuracao = MutableStateFlow<ConfiguracaoEmprego?>(null)
        val ausencias = MutableStateFlow(emptyList<Ausencia>())
        val feriadosTodos = MutableStateFlow(emptyList<Feriado>())
        val feriadosAtivos = MutableStateFlow(emptyList<Feriado>())
        val ajustes = MutableStateFlow(emptyList<AjusteSaldo>())
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun casos(): List<Array<Any>> = listOf(
            caso("ajustes (janela)", true) { it.ajustes.value = listOf(mockk(relaxed = true)) },
            caso("ajustes (mês de RH)", false) { it.ajustes.value = listOf(mockk(relaxed = true)) },
            caso("ausências (janela)", true) { it.ausencias.value = listOf(mockk(relaxed = true)) },
            caso("ausências (mês de RH)", false) { it.ausencias.value = listOf(mockk(relaxed = true)) },
            caso("feriados (janela)", true) { it.feriadosTodos.value = listOf(mockk(relaxed = true)) },
            caso("feriados ativos (mês de RH)", false) { it.feriadosAtivos.value = listOf(mockk(relaxed = true)) },
            caso("pontos (janela)", true) { it.pontos.value = listOf(mockk(relaxed = true)) },
            caso("pontos (mês de RH)", false) { it.pontos.value = listOf(mockk(relaxed = true)) },
            caso("versões de jornada (janela)", true) { it.versoes.value = listOf(mockk(relaxed = true)) },
            caso("versões de jornada (mês de RH)", false) { it.versoes.value = listOf(mockk(relaxed = true)) },
            caso("configuração do emprego (janela)", true) { it.configuracao.value = mockk(relaxed = true) },
            caso("configuração do emprego (mês de RH)", false) { it.configuracao.value = mockk(relaxed = true) },
        )

        private fun caso(nome: String, janela: Boolean, mudar: (Fontes) -> Unit): Array<Any> =
            arrayOf(nome, janela, mudar)
    }

    private val mes = YearMonth.of(2026, 10)
    private val inicio = mes.atDay(1)
    private val fim = mes.atEndOfMonth()
    private val fontes = Fontes()
    private var chamadasBanco = 0

    private val carga: HistoryCarga = run {
        val banco = mockk<CalcularBancoHorasUseCase> {
            coEvery { calcularBancoHistoricoAteData(any(), any()) } answers { chamadasBanco++; 0 }
        }
        val ponto = mockk<PontoRepository>(relaxed = true)
        every { ponto.observarPorEmpregoEPeriodo(any(), any(), any()) } returns flowOf(emptyList())
        every { ponto.observarPorEmprego(any()) } returns fontes.pontos
        val ausencia = mockk<AusenciaRepository>(relaxed = true)
        every { ausencia.observarAtivasPorEmprego(any()) } returns fontes.ausencias
        val feriados = mockk<FeriadoRepository>(relaxed = true)
        every { feriados.observarTodos() } returns fontes.feriadosTodos
        every { feriados.observarTodosAtivos() } returns fontes.feriadosAtivos
        val ajustes = mockk<AjusteSaldoRepository>(relaxed = true)
        every { ajustes.observarPorEmprego(any()) } returns fontes.ajustes
        val versaoRepo = mockk<VersaoJornadaRepository>(relaxed = true)
        every { versaoRepo.observarPorEmprego(any()) } returns fontes.versoes
        val configuracoes = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
        every { configuracoes.observarPorEmpregoId(any()) } returns fontes.configuracao
        val montar = mockk<MontarDiasHistoricoUseCase>()
        coEvery { montar(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns
            ResultadoDiasHistorico(emptyList(), emptyMap(), ResumoPeriodo(), emptyList(), emptyList())
        HistoryCarga(
            ponto, ausencia, feriados, ajustes, mockk<ResolverFotoPontoUseCase>(relaxed = true), montar,
            HistorySaldoCalculador(banco), versaoRepo, configuracoes
        )
    }

    private suspend fun emissao() = if (fluxoDaJanela) {
        carga.observarPorMes(1L, mockk(relaxed = true), null, inicio, fim).first()
    } else {
        carga.observar(1L, mockk(relaxed = true), null, inicio, fim).first()
    }

    @Test
    fun `mudar a fonte invalida o cache de saldos`() = runTest {
        emissao()
        val antes = chamadasBanco

        mudar(fontes)
        emissao()

        assertTrue("sem recálculo: antes=$antes depois=$chamadasBanco", chamadasBanco > antes)
    }
}
