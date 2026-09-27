// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/MontarDiasHistoricoUseCaseTest.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Caracteriza `MontarDiasHistoricoUseCase.invoke`, extraído sem alteração de lógica do
 * antigo `HistoryViewModel.processarDadosPeriodos`.
 *
 * Como `configuracaoEmprego = null` e não há versão de jornada cadastrada
 * (`versaoJornadaRepository.buscarPorEmprego` retorna vazio), o caminho do
 * `resumoCompleto` dentro do use case cai no branch `else` de
 * `obterResumoDiaCompletoUseCase.invokeComDados(...)`. Como essa dependência é
 * mockada, o teste estuba `invokeComDados` para devolver um [ResumoDiaCompleto]
 * real, construído a partir dos mesmos feriados/ausências que o use case
 * calculou e repassou como argumento — evitando que as asserções fiquem
 * trivialmente verdadeiras/falsas independente do que foi passado.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MontarDiasHistoricoUseCaseTest {

    private val testDispatcher = StandardTestDispatcher()
    private val versaoJornadaRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository>(relaxed = true)
    private val horarioDiaSemanaRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository>(relaxed = true)
    private val obterResumoDiaCompletoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase>(relaxed = true)
    private val validarIntegridadeDiaUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.pendencias.ValidarIntegridadeDiaUseCase>(relaxed = true)

    private lateinit var useCase: MontarDiasHistoricoUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { versaoJornadaRepository.buscarPorEmprego(any()) } returns emptyList()
        useCase = MontarDiasHistoricoUseCase(
            versaoJornadaRepository,
            horarioDiaSemanaRepository,
            obterResumoDiaCompletoUseCase,
            validarIntegridadeDiaUseCase
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `dia com feriado ativo aparece marcado no resultado`() = runTest {
        val emprego = mockk<br.com.tlmacedo.meuponto.domain.model.Emprego>(relaxed = true) {
            every { id } returns 1L
        }
        val dia = LocalDate.of(2026, 11, 15)
        val feriado = mockk<br.com.tlmacedo.meuponto.domain.model.feriado.Feriado>(relaxed = true) {
            every { ativo } returns true
            every { getDataParaAno(2026) } returns dia
        }

        // Estuba o branch "sem contexto de jornada" (invokeComDados) para devolver
        // um ResumoDiaCompleto real com o feriado recebido, exatamente como a
        // implementação real de ObterResumoDiaCompletoUseCase faria.
        every {
            obterResumoDiaCompletoUseCase.invokeComDados(
                data = any(),
                pontos = any(),
                ausencias = any(),
                feriados = any(),
                horarioDia = any(),
                cargaHorariaBasePadrao = any(),
                acrescimoPontes = any(),
                toleranciaIntervaloGlobal = any()
            )
        } answers {
            val dataChamada = firstArg<LocalDate>()
            @Suppress("UNCHECKED_CAST")
            val feriadosChamada =
                invocation.args[4] as List<br.com.tlmacedo.meuponto.domain.model.feriado.Feriado>
            ResumoDiaCompleto(
                data = dataChamada,
                resumoDia = ResumoDia(data = dataChamada),
                feriadosDoDia = feriadosChamada
            )
        }

        val resultado = useCase(
            empregoId = 1L,
            emprego = emprego,
            configuracaoEmprego = null,
            dataInicio = dia,
            dataFim = dia,
            periodosSelecionados = listOf(PeriodoHistorico(dia, dia)),
            pontos = emptyList(),
            ausencias = emptyList(),
            feriados = listOf(feriado),
            ajustes = emptyList(),
            saldoInicialPeriodo = 0
        )

        assertEquals(1, resultado.diasHistorico.size)
        assertTrue(resultado.diasHistorico.first().temFeriado)
    }

    @Test
    fun `dia com ausencia ativa aparece na lista de ausencias do resultado`() = runTest {
        val emprego = mockk<br.com.tlmacedo.meuponto.domain.model.Emprego>(relaxed = true) {
            every { id } returns 1L
        }
        val dia = LocalDate.of(2026, 11, 15)
        val ausencia = mockk<br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia>(relaxed = true) {
            every { ativo } returns true
            every { dataInicio } returns dia
            every { dataFim } returns dia
        }

        every {
            obterResumoDiaCompletoUseCase.invokeComDados(
                data = any(),
                pontos = any(),
                ausencias = any(),
                feriados = any(),
                horarioDia = any(),
                cargaHorariaBasePadrao = any(),
                acrescimoPontes = any(),
                toleranciaIntervaloGlobal = any()
            )
        } answers {
            val dataChamada = firstArg<LocalDate>()
            @Suppress("UNCHECKED_CAST")
            val ausenciasChamada =
                invocation.args[2] as List<br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia>
            ResumoDiaCompleto(
                data = dataChamada,
                resumoDia = ResumoDia(data = dataChamada),
                ausencias = ausenciasChamada
            )
        }

        val resultado = useCase(
            empregoId = 1L,
            emprego = emprego,
            configuracaoEmprego = null,
            dataInicio = dia,
            dataFim = dia,
            periodosSelecionados = listOf(PeriodoHistorico(dia, dia)),
            pontos = emptyList(),
            ausencias = listOf(ausencia),
            feriados = emptyList(),
            ajustes = emptyList(),
            saldoInicialPeriodo = 0
        )

        assertEquals(1, resultado.todasAusencias.size)
        assertTrue(resultado.diasHistorico.first().ausencias.isNotEmpty())
    }
}
