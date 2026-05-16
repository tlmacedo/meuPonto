package br.com.tlmacedo.meuponto.domain.usecase.configuracao

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import io.mockk.any
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ObterToleranciasEfetivasUseCaseTest {

    private lateinit var versaoJornadaRepository: VersaoJornadaRepository
    private lateinit var horarioDiaSemanaRepository: HorarioDiaSemanaRepository
    private lateinit var useCase: ObterToleranciasEfetivasUseCase

    @Before
    fun setup() {
        versaoJornadaRepository = mockk(relaxed = true)
        horarioDiaSemanaRepository = mockk(relaxed = true)
        useCase = ObterToleranciasEfetivasUseCase(versaoJornadaRepository, horarioDiaSemanaRepository)
        coEvery { versaoJornadaRepository.buscarVigente(any()) } returns null
        coEvery { horarioDiaSemanaRepository.buscarPorEmpregoEDia(any(), any()) } returns null
    }

    private fun versao(intervaloMais: Int = 0) = VersaoJornada(
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 1, 1),
        toleranciaIntervaloMaisMinutos = intervaloMais
    )

    private fun horario(diaSemana: DiaSemana = DiaSemana.SEGUNDA) = HorarioDiaSemana(
        empregoId = 1L,
        diaSemana = diaSemana
    )

    // ── calcularToleranciasEfetivas (lógica pura) ──────────────────────────

    @Test
    fun `calcularToleranciasEfetivas deve usar toleranciaIntervaloMaisMinutos da versao`() {
        val versao = versao(intervaloMais = 15)
        val tolerancias = useCase.calcularToleranciasEfetivas(versao, null, DiaSemana.SEGUNDA)
        assertEquals(15, tolerancias.intervaloMaisMinutos)
    }

    @Test
    fun `calcularToleranciasEfetivas deve retornar zero quando sem versao`() {
        val tolerancias = useCase.calcularToleranciasEfetivas(null, null, DiaSemana.SEGUNDA)
        assertEquals(0, tolerancias.intervaloMaisMinutos)
    }

    @Test
    fun `calcularToleranciasEfetivas deve incluir fonte de configuracao do dia quando horarioDia e fornecido`() {
        val horario = horario(DiaSemana.TERCA)
        val tolerancias = useCase.calcularToleranciasEfetivas(null, horario, DiaSemana.TERCA)
        assertEquals(true, tolerancias.fonte.contains(DiaSemana.TERCA.descricao))
    }

    @Test
    fun `calcularToleranciasEfetivas deve indicar valores padrao quando sem configuracao`() {
        val tolerancias = useCase.calcularToleranciasEfetivas(null, null, DiaSemana.SEGUNDA)
        assertEquals("Valores padrão", tolerancias.fonte)
    }

    @Test
    fun `descricao deve incluir tolerancia de entrada padrao`() {
        val tolerancias = useCase.calcularToleranciasEfetivas(null, null, DiaSemana.SEGUNDA)
        val desc = tolerancias.descricao
        assertEquals(
            true,
            desc.contains("${ObterToleranciasEfetivasUseCase.ToleranciasEfetivas.TOLERANCIA_ENTRADA_PADRAO}min")
        )
    }

    @Test
    fun `padrao deve retornar ToleranciasEfetivas com zeros`() {
        val padrao = ObterToleranciasEfetivasUseCase.ToleranciasEfetivas.padrao()
        assertEquals(0, padrao.intervaloMaisMinutos)
    }

    // ── invoke com repositórios ────────────────────────────────────────────

    @Test
    fun `invoke por diaSemana deve usar versao vigente do repositorio`() = runTest {
        coEvery { versaoJornadaRepository.buscarVigente(1L) } returns versao(intervaloMais = 30)

        val tolerancias = useCase(1L, DiaSemana.SEGUNDA)
        assertEquals(30, tolerancias.intervaloMaisMinutos)
    }

    @Test
    fun `invoke por data deve resolver dia da semana corretamente`() = runTest {
        coEvery { versaoJornadaRepository.buscarVigente(1L) } returns versao(intervaloMais = 10)

        val data = LocalDate.of(2026, 5, 11) // Segunda-feira
        val tolerancias = useCase(1L, data)
        assertEquals(10, tolerancias.intervaloMaisMinutos)
    }
}
