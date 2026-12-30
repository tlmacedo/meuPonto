package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.JustificativaDia
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularPrevisaoPontosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste

/** Dias úteis sem registro entram na lista de pendências depois da 1ª batida do emprego. */
class ListarPendenciasPontoUseCaseTest {

    private val empregoId = 1L
    private val inicio = LocalDate.of(2020, 3, 2) // segunda-feira
    private val fim = LocalDate.of(2020, 3, 4)

    private lateinit var obterResumoDia: ObterResumoDiaCompletoUseCase
    private lateinit var pontoRepository: PontoRepository
    private lateinit var justificativaDiaRepository: JustificativaDiaRepository
    private lateinit var useCase: ListarPendenciasPontoUseCase

    @Before
    fun setup() {
        obterResumoDia = mockk()
        pontoRepository = mockk()
        justificativaDiaRepository = mockk()
        val configuracaoRepository = mockk<ConfiguracaoEmpregoRepository>()
        coEvery { configuracaoRepository.buscarPorEmpregoId(any()) } returns null
        coEvery { pontoRepository.buscarPorEmpregoEData(any(), any()) } returns emptyList()
        coEvery { obterResumoDia(any(), any()) } answers { semRegistro(secondArg()) }

        val validar = ValidarIntegridadeDiaUseCase(
            obterResumoDia = obterResumoDia,
            configuracaoEmpregoRepository = configuracaoRepository,
            pontoRepository = pontoRepository,
            calcularPrevisaoPontosUseCase = CalcularPrevisaoPontosUseCase(),
            justificativaDiaRepository = justificativaDiaRepository,
            textos = resolvedorDeTeste()
        )
        useCase = ListarPendenciasPontoUseCase(
            validarIntegridadeDia = validar,
            configuracaoEmpregoRepository = configuracaoRepository,
            versaoJornadaRepository = mockk<VersaoJornadaRepository>(),
            horarioDiaSemanaRepository = mockk<HorarioDiaSemanaRepository>(),
            obterResumoDiaCompletoUseCase = obterResumoDia,
            justificativaDiaRepository = justificativaDiaRepository,
            pontoRepository = pontoRepository
        )
    }

    @Test
    fun `tres dias uteis sem registro com um justificado listam dois pendentes e um informativo`() = runTest {
        coEvery { pontoRepository.buscarPrimeiraData(empregoId) } returns inicio.minusDays(1)
        coEvery { justificativaDiaRepository.listarPorPeriodo(empregoId, inicio, fim) } returns listOf(
            JustificativaDia(empregoId, inicio.plusDays(1), "Atestado de comparecimento", LocalDateTime.now())
        )

        val resultado = useCase(empregoId, inicio, fim)

        assertEquals(listOf(fim, inicio), resultado.pendentes.map { it.data })
        assertEquals(listOf(inicio.plusDays(1)), resultado.informativos.map { it.data })
        assertEquals("Atestado de comparecimento", resultado.informativos.single().justificativa)
    }

    @Test
    fun `primeira batida no meio do periodo so lista os dias depois dela e consulta o emprego pedido`() = runTest {
        // Período seg 02/03 a sex 06/03; 1ª batida na qua 04/03: seg, ter e o próprio dia da batida ficam de fora.
        val fimLongo = inicio.plusDays(4)
        val primeira = inicio.plusDays(2)
        coEvery { pontoRepository.buscarPrimeiraData(empregoId) } returns primeira
        coEvery { justificativaDiaRepository.listarPorPeriodo(empregoId, inicio, fimLongo) } returns emptyList()

        val resultado = useCase(empregoId, inicio, fimLongo)

        assertEquals(listOf(fimLongo, fimLongo.minusDays(1)), resultado.pendentes.map { it.data })
        assertFalse(resultado.pendentes.any { !it.data.isAfter(primeira) })
        coVerify(exactly = 1) { pontoRepository.buscarPrimeiraData(empregoId) }
        coVerify(exactly = 0) { pontoRepository.buscarPrimeiraData(neq(empregoId)) }
    }

    @Test
    fun `mes inteiro antes da primeira batida nao lista nada`() = runTest {
        coEvery { pontoRepository.buscarPrimeiraData(empregoId) } returns fim.plusDays(1)
        coEvery { justificativaDiaRepository.listarPorPeriodo(any(), any(), any()) } returns emptyList()

        val resultado = useCase(empregoId, inicio, fim)

        assertFalse(resultado.temPendencias)
    }

    @Test
    fun `busca a primeira data uma unica vez e as justificativas em uma unica chamada`() = runTest {
        coEvery { pontoRepository.buscarPrimeiraData(empregoId) } returns inicio.minusDays(1)
        coEvery { justificativaDiaRepository.listarPorPeriodo(any(), any(), any()) } returns emptyList()

        useCase(empregoId, inicio, fim)

        coVerify(exactly = 1) { pontoRepository.buscarPrimeiraData(empregoId) }
        coVerify(exactly = 1) { justificativaDiaRepository.listarPorPeriodo(empregoId, inicio, fim) }
        coVerify(exactly = 0) { justificativaDiaRepository.buscar(any(), any()) }
    }

    private fun semRegistro(data: LocalDate) = ResumoDiaCompleto(
        data = data,
        resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480),
        horarioDiaSemana = HorarioDiaSemana(
            empregoId = empregoId,
            versaoJornadaId = 1L,
            diaSemana = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek),
            ativo = true,
            cargaHorariaMinutos = 480
        )
    )
}
