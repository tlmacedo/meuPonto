package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ListarDiasComHoraExtraUseCaseTest {

    private lateinit var obterResumoPeriodoCompletoUseCase: ObterResumoPeriodoCompletoUseCase
    private lateinit var configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository
    private lateinit var useCase: ListarDiasComHoraExtraUseCase

    private val empregoId = 1L
    private val dataInicio = LocalDate.of(2026, 9, 1)
    private val dataFim = LocalDate.of(2026, 9, 5)

    private fun configuracao(limite: Int): ConfiguracaoEmprego = mockk(relaxed = true) {
        every { limiteHoraExtraSemComentario } returns limite
    }

    private fun resumoDia(data: LocalDate, saldo: Int, pontos: List<Ponto> = emptyList()): ResumoDiaCompleto =
        mockk(relaxed = true) {
            every { this@mockk.data } returns data
            every { saldoDiaMinutos } returns saldo
            every { this@mockk.pontos } returns pontos
        }

    private fun ponto(
        observacao: String?,
        dataHora: LocalDateTime = LocalDateTime.of(2026, 9, 1, 8, 0)
    ): Ponto = mockk(relaxed = true) {
        every { this@mockk.observacao } returns observacao
        every { this@mockk.dataHora } returns dataHora
        every { hora } returns dataHora.toLocalTime()
    }

    private fun resumoPeriodo(resumos: List<ResumoDiaCompleto>): GerarResumoPeriodoUseCase.ResumoPeriodo =
        mockk(relaxed = true) {
            every { this@mockk.resumos } returns resumos
        }

    @Before
    fun setup() {
        obterResumoPeriodoCompletoUseCase = mockk()
        configuracaoEmpregoRepository = mockk()
        useCase = ListarDiasComHoraExtraUseCase(
            obterResumoPeriodoCompletoUseCase = obterResumoPeriodoCompletoUseCase,
            configuracaoEmpregoRepository = configuracaoEmpregoRepository,
            // Resolvedor real sobre os textos pt-BR do app (C-88).
            textos = resolvedorDeTeste()
        )
    }

    @Test
    fun `dia com saldo abaixo do limite nao deve aparecer na lista`() = runTest {
        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns configuracao(limite = 60)
        val dia = resumoDia(data = LocalDate.of(2026, 9, 1), saldo = 30)
        coEvery { obterResumoPeriodoCompletoUseCase(empregoId, dataInicio, dataFim) } returns resumoPeriodo(listOf(dia))

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `dia com saldo igual ao limite deve aparecer na lista`() = runTest {
        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns configuracao(limite = 60)
        val dia = resumoDia(data = LocalDate.of(2026, 9, 1), saldo = 60)
        coEvery { obterResumoPeriodoCompletoUseCase(empregoId, dataInicio, dataFim) } returns resumoPeriodo(listOf(dia))

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertEquals(1, resultado.size)
        assertEquals(60, resultado.first().saldoMinutos)
    }

    @Test
    fun `dia com saldo zero e limite zero nao deve aparecer na lista`() = runTest {
        // Decisão do product owner: saldo zero (folgas, feriados, dias perfeitamente
        // batidos) nunca deve ser considerado hora extra, mesmo com o limite padrão em 0.
        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns configuracao(limite = 0)
        val dia = resumoDia(data = LocalDate.of(2026, 9, 1), saldo = 0)
        coEvery { obterResumoPeriodoCompletoUseCase(empregoId, dataInicio, dataFim) } returns resumoPeriodo(listOf(dia))

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `dia sem nenhuma observacao deve exibir Sem justificativa`() = runTest {
        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns configuracao(limite = 60)
        val dia = resumoDia(
            data = LocalDate.of(2026, 9, 1),
            saldo = 120,
            pontos = listOf(ponto(observacao = null), ponto(observacao = ""))
        )
        coEvery { obterResumoPeriodoCompletoUseCase(empregoId, dataInicio, dataFim) } returns resumoPeriodo(listOf(dia))

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertEquals("Sem justificativa", resultado.first().justificativa)
    }

    @Test
    fun `multiplas observacoes no mesmo dia devem ser concatenadas`() = runTest {
        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns configuracao(limite = 60)
        val dia = resumoDia(
            data = LocalDate.of(2026, 9, 1),
            saldo = 120,
            pontos = listOf(
                ponto(observacao = "Cobertura de plantão"),
                ponto(observacao = null),
                ponto(observacao = "Fechamento mensal")
            )
        )
        coEvery { obterResumoPeriodoCompletoUseCase(empregoId, dataInicio, dataFim) } returns resumoPeriodo(listOf(dia))

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertEquals("Cobertura de plantão | Fechamento mensal", resultado.first().justificativa)
    }

    @Test
    fun `resultado deve vir ordenado por data`() = runTest {
        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns configuracao(limite = 60)
        val diaMaisNovo = resumoDia(data = LocalDate.of(2026, 9, 5), saldo = 90)
        val diaMaisAntigo = resumoDia(data = LocalDate.of(2026, 9, 1), saldo = 90)
        coEvery { obterResumoPeriodoCompletoUseCase(empregoId, dataInicio, dataFim) } returns
            resumoPeriodo(listOf(diaMaisNovo, diaMaisAntigo))

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertEquals(LocalDate.of(2026, 9, 1), resultado[0].data)
        assertEquals(LocalDate.of(2026, 9, 5), resultado[1].data)
    }

    @Test
    fun `horarios dos pontos devem vir em ordem cronologica`() = runTest {
        // CHM-20261116-866C2756: o relatório mostra os horários batidos no dia.
        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns configuracao(limite = 0)
        val dia = resumoDia(
            data = LocalDate.of(2026, 9, 1),
            saldo = 44,
            pontos = listOf(
                ponto(observacao = null, dataHora = LocalDateTime.of(2026, 9, 1, 13, 0)),
                ponto(observacao = "Suporte", dataHora = LocalDateTime.of(2026, 9, 1, 8, 0)),
                ponto(observacao = null, dataHora = LocalDateTime.of(2026, 9, 1, 12, 0))
            )
        )
        coEvery { obterResumoPeriodoCompletoUseCase(empregoId, dataInicio, dataFim) } returns resumoPeriodo(listOf(dia))

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertEquals(listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(13, 0)), resultado.first().horarios)
    }
}
