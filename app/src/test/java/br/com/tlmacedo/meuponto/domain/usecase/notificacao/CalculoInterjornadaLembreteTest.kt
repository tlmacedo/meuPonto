package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.domain.model.Ponto
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class CalculoInterjornadaLembreteTest {

    private val limite = LocalDateTime.of(2026, 10, 16, 8, 0)

    private fun ponto(
        id: Long,
        dataHora: LocalDateTime,
        data: LocalDate = dataHora.toLocalDate(),
        considerada: LocalTime = dataHora.toLocalTime()
    ) = Ponto(
        id = id,
        empregoId = 1L,
        dataHora = dataHora,
        horaConsiderada = considerada,
        data = data
    )

    private fun ciclo15deOutubro(saidaFinal: LocalDateTime) = listOf(
        ponto(1, LocalDateTime.of(2026, 10, 15, 8, 0)),
        ponto(2, LocalDateTime.of(2026, 10, 15, 12, 0)),
        ponto(3, LocalDateTime.of(2026, 10, 15, 13, 0)),
        ponto(4, saidaFinal, data = LocalDate.of(2026, 10, 15))
    )

    @Test
    fun `entrada permitida soma o intervalo minimo a ultima saida`() {
        val permitida = CalculoInterjornadaLembrete.entradaPermitida(
            LocalDateTime.of(2026, 10, 16, 0, 33), 660
        )
        assertThat(permitida).isEqualTo(LocalDateTime.of(2026, 10, 16, 11, 33))
    }

    @Test
    fun `entrada permitida respeita intervalo diferente de 660`() {
        val permitida = CalculoInterjornadaLembrete.entradaPermitida(
            LocalDateTime.of(2026, 10, 15, 20, 0), 600
        )
        assertThat(permitida).isEqualTo(LocalDateTime.of(2026, 10, 16, 6, 0))
    }

    @Test
    fun `saida depois da meia-noite com data do ciclo anterior e encontrada pela dataHora real`() {
        val pontos = ciclo15deOutubro(LocalDateTime.of(2026, 10, 16, 0, 33))
        assertThat(CalculoInterjornadaLembrete.ultimaSaidaAntesDe(pontos, limite))
            .isEqualTo(LocalDateTime.of(2026, 10, 16, 0, 33))
    }

    @Test
    fun `usa a hora considerada da saida e nao a hora real`() {
        val pontos = ciclo15deOutubro(LocalDateTime.of(2026, 10, 15, 19, 58))
            .dropLast(1) + ponto(
            4,
            LocalDateTime.of(2026, 10, 15, 19, 58),
            considerada = LocalTime.of(20, 0)
        )
        assertThat(CalculoInterjornadaLembrete.ultimaSaidaAntesDe(pontos, limite))
            .isEqualTo(LocalDateTime.of(2026, 10, 15, 20, 0))
    }

    @Test
    fun `ultimo ponto que e entrada sem saida nao conta`() {
        val pontos = ciclo15deOutubro(LocalDateTime.of(2026, 10, 15, 18, 0)).dropLast(1)
        assertThat(CalculoInterjornadaLembrete.ultimaSaidaAntesDe(pontos, limite)).isNull()
    }

    @Test
    fun `sem pontos anteriores devolve null`() {
        assertThat(CalculoInterjornadaLembrete.ultimaSaidaAntesDe(emptyList(), limite)).isNull()
    }

    @Test
    fun `ponto depois do limite e ignorado`() {
        val pontos = ciclo15deOutubro(LocalDateTime.of(2026, 10, 15, 18, 0)) +
            ponto(9, LocalDateTime.of(2026, 10, 16, 9, 0))
        assertThat(CalculoInterjornadaLembrete.ultimaSaidaAntesDe(pontos, limite))
            .isEqualTo(LocalDateTime.of(2026, 10, 15, 18, 0))
    }

    @Test
    fun `ponto excluido nao conta`() {
        val pontos = ciclo15deOutubro(LocalDateTime.of(2026, 10, 15, 18, 0)).dropLast(1) +
            ponto(4, LocalDateTime.of(2026, 10, 15, 18, 0)).copy(isDeleted = true)
        assertThat(CalculoInterjornadaLembrete.ultimaSaidaAntesDe(pontos, limite)).isNull()
    }
}
