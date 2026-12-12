package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoPeriodoUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

/** Confere o mapeamento do provider de produção: saldoDiaMinutos, retidoMinutos e banco do ciclo atual. */
class ContextoConciliacaoProviderImplTest {
    private val obterResumo = mockk<ObterResumoDiaCompletoUseCase>()
    private val calcularSaldo = mockk<CalcularSaldoPeriodoUseCase>()
    private val provider = ContextoConciliacaoProviderImpl(obterResumo, calcularSaldo)
    private val dia = LocalDate.of(2026, 10, 15)

    @Test fun resumoDoDia_mapeia_saldo_e_retido_do_resumo_completo() = runTest {
        val resumo = mockk<ResumoDiaCompleto>()
        every { resumo.saldoDiaMinutos } returns 108
        every { resumo.retidoMinutos } returns 42
        coEvery { obterResumo(7L, dia) } returns resumo

        val r = provider.resumoDoDia(7L, dia)

        assertEquals(ResumoConciliacaoDia(saldoDiaMinutos = 108, retidoMinutos = 42), r)
        coVerify(exactly = 1) { obterResumo(7L, dia) }
    }

    @Test fun bancoAtualMinutos_usa_o_saldo_do_ciclo_atual_do_emprego() = runTest {
        coEvery { calcularSaldo.calcularSaldoCicloBancoAtual(7L) } returns BancoHoras(saldoTotal = Duration.ofMinutes(-135))

        assertEquals(-135, provider.bancoAtualMinutos(7L))
    }
}
