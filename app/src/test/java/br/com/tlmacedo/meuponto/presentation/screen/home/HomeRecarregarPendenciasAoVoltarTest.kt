package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase.ResultadoPendencias
import io.mockk.coEvery
import io.mockk.coVerify
import kotlinx.coroutines.delay
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** A retomada da Home (mesma ação da configuração) recarrega as pendências gerais do emprego ativo. */
class HomeRecarregarPendenciasAoVoltarTest {

    private val hoje = LocalDate.now()
    private var fixture = HomeViewModelFixture(
        empregoAtivo = Emprego(id = 5, nome = "Empresa"),
        configuracao = ConfiguracaoEmprego(empregoId = 5)
    )

    private fun falta(dias: Long) = PendenciaDia(
        data = hoje.minusDays(dias),
        inconsistencias = listOf(InconsistenciaDetectada(Inconsistencia.FALTA_SEM_JUSTIFICATIVA)),
        quantidadePontos = 0
    )

    private fun resultado(vararg pendentes: PendenciaDia) = ResultadoPendencias(
        bloqueados = emptyList(),
        pendentes = pendentes.toList(),
        informativos = emptyList(),
        emAndamento = emptyList(),
        normais = emptyList()
    )

    @After
    fun tearDown() = fixture.encerrar()

    @Test
    fun `ao voltar para a Home a contagem de dias sem registro e atualizada`() {
        fixture.iniciar {
            coEvery { listarPendenciasPontoUseCase(5, any(), any()) } returns resultado(falta(1), falta(2))
        }
        assertEquals(2, fixture.estado.diasSemRegistro.size)

        coEvery { fixture.listarPendenciasPontoUseCase(5, any(), any()) } returns resultado()
        fixture.agir(HomeAction.RecarregarConfiguracaoEmprego)

        assertEquals(0, fixture.estado.diasSemRegistro.size)
    }

    @Test
    fun `sem emprego ativo nao recarrega pendencias`() {
        fixture = HomeViewModelFixture()
        fixture.iniciar()

        fixture.agir(HomeAction.RecarregarConfiguracaoEmprego)

        coVerify(exactly = 0) { fixture.listarPendenciasPontoUseCase(any(), any(), any()) }
    }

    @Test
    fun `duas recargas seguidas gravam apenas a ultima e a primeira lenta e cancelada`() {
        fixture.iniciar {
            coEvery { listarPendenciasPontoUseCase(5, any(), any()) } returns resultado(falta(1))
        }
        assertEquals(1, fixture.estado.diasSemRegistro.size)

        var chamadas = 0
        coEvery { fixture.listarPendenciasPontoUseCase(5, any(), any()) } coAnswers {
            if (++chamadas == 1) {
                delay(1_000)
                resultado(falta(1))
            } else {
                delay(100)
                resultado(falta(2), falta(3))
            }
        }

        fixture.agir(HomeAction.RecarregarConfiguracaoEmprego)
        fixture.agir(HomeAction.RecarregarConfiguracaoEmprego)
        fixture.testDispatcher.scheduler.advanceTimeBy(2_000)
        fixture.rodar()

        assertEquals(2, chamadas)
        assertEquals(listOf(falta(2).data, falta(3).data), fixture.estado.pendenciasGerais.map { it.data })
    }

    @Test
    fun `recarga cancelada nao limpa a lista atual`() {
        fixture.iniciar {
            coEvery { listarPendenciasPontoUseCase(5, any(), any()) } returns resultado(falta(1), falta(2))
        }
        coEvery { fixture.listarPendenciasPontoUseCase(5, any(), any()) } coAnswers {
            delay(1_000)
            resultado(falta(4))
        }

        fixture.agir(HomeAction.RecarregarConfiguracaoEmprego)
        fixture.agir(HomeAction.RecarregarConfiguracaoEmprego) // cancela a primeira em andamento

        assertEquals(2, fixture.estado.pendenciasGerais.size)
    }

    @Test
    fun `falha na recarga mantem a lista atual`() {
        fixture.iniciar {
            coEvery { listarPendenciasPontoUseCase(5, any(), any()) } returns resultado(falta(1), falta(2))
        }
        coEvery { fixture.listarPendenciasPontoUseCase(5, any(), any()) } throws IllegalStateException("falha")

        fixture.agir(HomeAction.RecarregarConfiguracaoEmprego)

        assertEquals(2, fixture.estado.pendenciasGerais.size)
    }
}
