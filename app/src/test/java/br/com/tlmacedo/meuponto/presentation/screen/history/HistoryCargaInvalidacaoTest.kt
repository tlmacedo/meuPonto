package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.Ponto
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/**
 * O saldo inicial depende de dados que a janela não observa (pontos anteriores a ela, jornada,
 * configuração do emprego). Mudar qualquer um deles invalida o cache, mesmo entre cargas (troca de
 * emprego e volta). Onda 1B, Task 11a, fix round 1.
 */
class HistoryCargaInvalidacaoTest {

    private val mes = YearMonth.of(2026, 10)
    private val inicio = mes.atDay(1)
    private val fim = mes.atEndOfMonth()

    private var chamadasBanco = 0
    private val todosPontos = MutableStateFlow(emptyList<Ponto>())
    private val versoes = MutableStateFlow(emptyList<br.com.tlmacedo.meuponto.domain.model.VersaoJornada>())

    private var bancoFalha = false
    private val banco = mockk<CalcularBancoHorasUseCase> {
        coEvery { calcularBancoHistoricoAteData(any(), any()) } answers {
            chamadasBanco++
            if (bancoFalha) error("banco indisponível") else 0
        }
    }

    private fun pontoAntigo() = Ponto(
        empregoId = 1L,
        dataHora = LocalDateTime.of(2026, 7, 10, 8, 0),
        horaConsiderada = LocalTime.of(8, 0)
    )

    private val feriadoInativo = br.com.tlmacedo.meuponto.domain.model.feriado.Feriado(
        id = 1L,
        nome = "Feriado desativado",
        tipo = br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado.NACIONAL,
        diaMes = java.time.MonthDay.of(11, 15),
        ativo = false
    )

    private val carga: HistoryCarga = run {
        val ponto = mockk<PontoRepository>(relaxed = true)
        every { ponto.observarPorEmpregoEPeriodo(any(), any(), any()) } returns flowOf(emptyList())
        every { ponto.observarPorEmprego(any()) } returns todosPontos
        val ausencia = mockk<AusenciaRepository>(relaxed = true)
        every { ausencia.observarAtivasPorEmprego(any()) } returns flowOf(emptyList())
        val feriados = mockk<FeriadoRepository>(relaxed = true)
        // Um feriado inativo: a janela (observarTodos) o vê, o mês de RH (observarTodosAtivos) não.
        every { feriados.observarTodos() } returns flowOf(listOf(feriadoInativo))
        every { feriados.observarTodosAtivos() } returns flowOf(emptyList())
        val ajustes = mockk<AjusteSaldoRepository>(relaxed = true)
        every { ajustes.observarPorEmprego(any()) } returns flowOf(emptyList())
        val versaoRepo = mockk<VersaoJornadaRepository>(relaxed = true)
        every { versaoRepo.observarPorEmprego(any()) } returns versoes
        val configuracoes = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
        every { configuracoes.observarPorEmpregoId(any()) } returns flowOf(null)
        val montar = mockk<MontarDiasHistoricoUseCase>()
        coEvery { montar(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns
            ResultadoDiasHistorico(emptyList(), emptyMap(), ResumoPeriodo(), emptyList(), emptyList())
        HistoryCarga(
            ponto, ausencia, feriados, ajustes, mockk<ResolverFotoPontoUseCase>(relaxed = true), montar,
            HistorySaldoCalculador(banco), versaoRepo, configuracoes
        )
    }

    private suspend fun primeiraEmissao() =
        carga.observarPorMes(1L, mockk(relaxed = true), null, inicio, fim).first()

    @Test
    fun `segunda carga igual reaproveita o cache`() = runTest {
        primeiraEmissao()
        val antes = chamadasBanco

        primeiraEmissao()

        assertEquals(antes, chamadasBanco)
    }

    @Test
    fun `ponto fora da janela alterado recalcula o saldo inicial`() = runTest {
        primeiraEmissao()
        val antes = chamadasBanco

        // Edição de um ponto de julho com a janela só em outubro (e carga nova depois da edição).
        todosPontos.value = listOf(pontoAntigo())
        primeiraEmissao()

        assertEquals(antes * 2, chamadasBanco)
    }

    @Test
    fun `troca de emprego e volta depois de alterar dados do primeiro recalcula`() = runTest {
        primeiraEmissao()
        val antes = chamadasBanco
        // Emprego B ocupa o cache (outro emprego, outra chave).
        carga.observarPorMes(2L, mockk(relaxed = true), null, inicio, fim).first()
        assertEquals(antes * 2, chamadasBanco)

        todosPontos.value = listOf(pontoAntigo())
        val antesDaVolta = chamadasBanco
        primeiraEmissao()

        assertEquals(antesDaVolta + antes, chamadasBanco)
    }

    @Test
    fun `mudar a versao de jornada invalida o cache`() = runTest {
        primeiraEmissao()
        val antes = chamadasBanco

        versoes.value = listOf(mockk(relaxed = true))
        primeiraEmissao()

        assertEquals(antes * 2, chamadasBanco)
    }

    @Test
    fun `invalidarSaldos forca novo calculo`() = runTest {
        primeiraEmissao()
        val antes = chamadasBanco

        carga.invalidarSaldos()
        primeiraEmissao()

        assertEquals(antes * 2, chamadasBanco)
    }

    private suspend fun emissaoDoMesRh() =
        carga.observar(1L, mockk(relaxed = true), null, inicio, fim).first()

    @Test
    fun `janela e mes de RH com feriado inativo nao esvaziam o cache um do outro`() = runTest {
        primeiraEmissao()
        emissaoDoMesRh()
        val antes = chamadasBanco

        repeat(3) {
            primeiraEmissao()
            emissaoDoMesRh()
        }

        assertEquals(antes, chamadasBanco)
    }

    @Test
    fun `com os dois fluxos ponto fora da janela ainda invalida`() = runTest {
        primeiraEmissao()
        emissaoDoMesRh()
        val antes = chamadasBanco

        todosPontos.value = listOf(pontoAntigo())
        primeiraEmissao()

        assertEquals(true, chamadasBanco > antes)
    }

    @Test
    fun `saldo inicial indisponivel chega como null na janela e no mes de RH`() = runTest {
        bancoFalha = true

        assertNull(primeiraEmissao().saldoInicial)
        assertNull(emissaoDoMesRh().saldoInicial)
    }

    @Test
    fun `saldo inicial calculado continua sendo numero`() = runTest {
        assertEquals(0, primeiraEmissao().saldoInicial)
        assertEquals(0, emissaoDoMesRh().saldoInicial)
    }
}
