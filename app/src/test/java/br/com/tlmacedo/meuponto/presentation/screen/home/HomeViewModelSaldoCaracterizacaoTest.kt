package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Emprego
import io.mockk.coEvery
import io.mockk.coVerify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Caracteriza o cálculo do saldo do banco de horas exibido na Home. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelSaldoCaracterizacaoTest {

    private val emprego = Emprego(id = 5, nome = "Empresa")
    private val fixture = HomeViewModelFixture(empregoAtivo = emprego)
    private val hoje = LocalDate.now()

    @After
    fun tearDown() = fixture.encerrar()

    @Test
    fun `saldo do ciclo ate a data e ate ontem alimentam o estado`() {
        coEvery { fixture.calcularBancoHorasUseCase.calcularBancoHistoricoAteData(5, hoje) } returns 125
        coEvery { fixture.calcularBancoHorasUseCase.calcularBancoHistoricoAteData(5, hoje.minusDays(1)) } returns 100
        fixture.iniciar()

        assertEquals(125L, fixture.estado.bancoHoras.saldoTotalMinutos.toLong())
        assertEquals(100, fixture.estado.bancoHorasDiaAnteriorMinutos)
        assertFalse(fixture.estado.isBancoHorasCalculando)
    }

    @Test
    fun `erro no calculo limpa o saldo de ontem e encerra o indicador de calculo`() {
        coEvery { fixture.calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) } throws
            IllegalStateException("falha")
        fixture.iniciar()

        assertNull(fixture.estado.bancoHorasDiaAnteriorMinutos)
        assertFalse(fixture.estado.isBancoHorasCalculando)
    }

    @Test
    fun `RecarregarDados recalcula o saldo do banco de horas`() {
        fixture.iniciar()
        fixture.agir(HomeAction.RecarregarDados)
        coVerify(atLeast = 2) { fixture.calcularBancoHorasUseCase.calcularBancoHistoricoAteData(5, hoje) }
    }

    @Test
    fun `sem emprego ativo o indicador de calculo fica ligado e nada e calculado`() {
        val semEmprego = HomeViewModelFixture()
        try {
            semEmprego.iniciar()
            semEmprego.agir(HomeAction.RecarregarDados)
            assertTrue(semEmprego.estado.isBancoHorasCalculando)
            coVerify(exactly = 0) { semEmprego.calcularBancoHorasUseCase.calcularBancoHistoricoAteData(any(), any()) }
        } finally {
            semEmprego.encerrar()
        }
    }
}
