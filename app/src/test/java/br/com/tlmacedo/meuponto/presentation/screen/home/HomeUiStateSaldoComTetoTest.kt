package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** CHM-20261130-3F748AF8 (C-07): o card da Home usa o trabalhado já limitado pelo teto diário. */
class HomeUiStateSaldoComTetoTest {

    /** Dia fixo tratado como "hoje" pelo HomeUiState (que lê LocalDate.now() direto). */
    private val hojeFixo = LocalDate.of(2026, 10, 15)

    @Before
    fun fixarRelogio() {
        // Sem depender do relógio real: LocalDate.now() devolve sempre [hojeFixo].
        mockkStatic(LocalDate::class)
        every { LocalDate.now() } returns hojeFixo
    }

    @After
    fun liberarRelogio() {
        unmockkStatic(LocalDate::class)
    }

    private fun ponto(data: LocalDate, dataHora: LocalDateTime) = Ponto(
        empregoId = 1L, data = data, dataHora = dataHora, horaConsiderada = dataHora.toLocalTime()
    )

    private fun resumo(data: LocalDate, pontos: List<Ponto>) = ResumoDiaCompleto(
        data = data,
        resumoDia = ResumoDia(
            data = data, jornadaPrevistaMinutos = 492, intervaloPrevistoMinutos = 60,
            toleranciaIntervaloMinutos = 0
        ),
        pontos = pontos,
        jornadaConsideradaMinutosCalculada = 492,
        horasTrabalhadasParaSaldoMinutosCalculado = 600,
        limiteParaSaldoMinutos = 600
    )

    @Test
    fun `homeuistate_card_usa_valor_capado`() {
        val d = LocalDate.of(2026, 10, 15)
        val pontos = listOf(
            ponto(d, d.atTime(8, 23)), ponto(d, d.atTime(12, 27)),
            ponto(d, d.atTime(13, 27)), ponto(d, d.plusDays(1).atTime(0, 33))
        )
        val r = resumo(d, pontos)
        assertEquals(910, r.horasTrabalhadasMinutos)
        val state = HomeUiState(dataSelecionada = d, resumoDiaCompleto = r)
        assertEquals(108, state.saldoDiaVisualMinutos)
    }

    @Test
    fun `homeuistate_turno_aberto_hoje_aplica_o_limite`() {
        val hoje = hojeFixo
        val pontos = listOf(
            ponto(hoje, hoje.atTime(8, 0)), ponto(hoje, hoje.atTime(12, 0)),
            ponto(hoje, hoje.atTime(13, 0))
        )
        // 08-12 (240) + 13:00 até 23:30 (630) = 870 visual; com teto 600 o saldo é 600 - 492.
        val state = HomeUiState(
            dataSelecionada = hoje, resumoDiaCompleto = resumo(hoje, pontos),
            horaAtual = LocalTime.of(23, 30)
        )
        assertEquals(108, state.saldoDiaVisualMinutos)
    }
}
