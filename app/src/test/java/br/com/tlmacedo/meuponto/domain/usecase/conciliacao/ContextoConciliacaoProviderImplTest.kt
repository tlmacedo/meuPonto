package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/**
 * Confere o provider de produção: saldoDiaMinutos, retidoMinutos, ajustes manuais do dia e banco igual
 * ao da Home (CHM-3F748AF8: a prévia mostrava o saldo só do ciclo, −65h02 × +04h53 na Home).
 */
class ContextoConciliacaoProviderImplTest {
    private val obterResumo = mockk<ObterResumoDiaCompletoUseCase>()
    private val calcularBanco = mockk<CalcularBancoHorasUseCase>()
    private val ajustes = mockk<AjusteSaldoRepository>()
    private val provider = ContextoConciliacaoProviderImpl(obterResumo, calcularBanco, ajustes)
    private val dia = LocalDate.of(2026, 10, 15)

    private fun ajuste(tipo: TipoAjusteSaldo, min: Int) =
        AjusteSaldo(empregoId = 7L, data = dia, minutos = min, tipo = tipo, justificativa = "t")

    private fun resumoCom(saldo: Int, retido: Int) = mockk<ResumoDiaCompleto>().also {
        every { it.saldoDiaMinutos } returns saldo
        every { it.retidoMinutos } returns retido
    }

    @Test fun resumoDoDia_mapeia_saldo_e_retido_do_resumo_completo() = runTest {
        coEvery { obterResumo(7L, dia) } returns resumoCom(108, 42)
        coEvery { ajustes.buscarPorData(7L, dia) } returns emptyList()

        val r = provider.resumoDoDia(7L, dia)

        assertEquals(ResumoConciliacaoDia(saldoDiaMinutos = 108, retidoMinutos = 42), r)
        coVerify(exactly = 1) { obterResumo(7L, dia) }
    }

    @Test fun ajustes_manuais_do_dia_somam_so_o_tipo_MANUAL() = runTest {
        coEvery { obterResumo(7L, dia) } returns resumoCom(108, 213)
        coEvery { ajustes.buscarPorData(7L, dia) } returns listOf(
            ajuste(TipoAjusteSaldo.MANUAL, 108),
            ajuste(TipoAjusteSaldo.MANUAL, -10),
            ajuste(TipoAjusteSaldo.CONCILIACAO_EXCEDENTE, 108)
        )

        assertEquals(98, provider.resumoDoDia(7L, dia).ajustesManuaisMinutos)
    }

    @Test fun bancoAtualMinutos_usa_o_mesmo_calculo_da_Home() = runTest {
        coEvery { calcularBanco.calcularBancoHistoricoAteData(7L, any()) } returns 293

        assertEquals(293, provider.bancoAtualMinutos(7L))
    }
}
