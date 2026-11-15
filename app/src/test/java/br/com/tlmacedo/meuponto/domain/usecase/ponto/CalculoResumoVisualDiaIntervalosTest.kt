package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.mapper.toIntervalosPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * CHM-20261114-6DC1A4B5: o total "Trabalhado" visual precisa usar a mesma fonte
 * dos cards (IntervaloPonto), e não a hora considerada gravada, que pode estar
 * desatualizada (ponto 1192 ficou 13:38 em vez de 13:27).
 */
class CalculoResumoVisualDiaIntervalosTest {

    private val competencia = LocalDate.of(2026, 10, 15)

    private fun ponto(id: Long, dataHora: LocalDateTime) = Ponto(
        id = id, empregoId = 1L, dataHora = dataHora,
        horaConsiderada = dataHora.toLocalTime(), data = competencia
    )

    // Dia 15/10 real, com a tolerância NÃO gravada em 1192.
    private val pontosDia = listOf(
        ponto(1190, LocalDateTime.of(2026, 10, 15, 8, 23)),
        ponto(1191, LocalDateTime.of(2026, 10, 15, 12, 27)),
        ponto(1192, LocalDateTime.of(2026, 10, 15, 13, 38)),
        ponto(1193, LocalDateTime.of(2026, 10, 16, 0, 33))
    )

    private fun intervalos(pontos: List<Ponto>) = pontos.toIntervalosPonto(
        intervaloMinimoMinutos = 60,
        toleranciaVoltaIntervaloMinutos = 20,
        saidaIntervaloIdeal = LocalTime.of(12, 0),
        toleranciaAplicadaPrimeiroIntervalo = true
    )

    @Test
    fun `dia fechado soma os turnos derivados e nao a hora gravada`() {
        val total = CalculoResumoVisualDiaUseCase.horasTrabalhadasPorIntervalosMinutos(
            intervalos = intervalos(pontosDia),
            dataReferencia = competencia,
            agora = LocalTime.of(19, 55),
            hoje = LocalDate.of(2026, 11, 14)
        )

        // 4h04 + 11h06 = 15h10 (e não 14h59).
        assertEquals(15 * 60 + 10, total)
    }

    @Test
    fun `turno aberto de hoje projeta ate agora a partir da entrada considerada`() {
        val hoje = LocalDate.of(2026, 11, 14)
        val aberto = listOf(
            Ponto(
                id = 1L, empregoId = 1L,
                dataHora = LocalDateTime.of(hoje, LocalTime.of(8, 0)),
                horaConsiderada = LocalTime.of(8, 0), data = hoje
            )
        )

        val total = CalculoResumoVisualDiaUseCase.horasTrabalhadasPorIntervalosMinutos(
            intervalos = intervalos(aberto),
            dataReferencia = hoje,
            agora = LocalTime.of(10, 30),
            hoje = hoje
        )

        assertEquals(150, total)
    }
}
