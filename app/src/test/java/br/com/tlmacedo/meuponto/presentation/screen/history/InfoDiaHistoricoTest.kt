// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/InfoDiaHistoricoTest.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * O calendário do Histórico deve mostrar as mesmas horas e o mesmo saldo da lista.
 * Regressão: dia 14/09 com entrada 08:02 e saída 13:21 aparecia com 0h no calendário
 * porque o ResumoDia legado só reconhece 4 marcações e ignora dias com 2 pontos.
 */
class InfoDiaHistoricoTest {

    private val dia = LocalDate.of(2026, 9, 14)
    private val carga = 492 // 8h12

    private fun ponto(hora: LocalTime) = Ponto(
        empregoId = 1L,
        dataHora = LocalDateTime.of(dia, hora),
        horaConsiderada = hora
    )

    private fun infoDiaComDoisPontos(): InfoDiaHistorico {
        val entrada = LocalTime.of(8, 2)
        val saida = LocalTime.of(13, 21)
        val trabalhado = 5 * 60 + 19
        val completo = ResumoDiaCompleto(
            data = dia,
            // O legado mapeia por posição: o 2º ponto vira "saída para o almoço" e a saída fica nula.
            resumoDia = ResumoDia(
                data = dia,
                entrada = entrada,
                saidaAlmoco = saida,
                jornadaPrevistaMinutos = carga
            ),
            pontos = listOf(ponto(entrada), ponto(saida)),
            jornadaConsideradaMinutosCalculada = carga,
            saldoDiaMinutosCalculado = trabalhado - carga
        )
        return InfoDiaHistorico(resumoCompleto = completo)
    }

    @Test
    fun `calendario mostra as horas do dia com dois pontos como a lista`() {
        val info = infoDiaComDoisPontos()

        assertEquals(319, info.horasTrabalhadasMinutos)
        assertEquals("5h19", info.horasTrabalhadasFormatadas)
    }

    @Test
    fun `calendario mostra o saldo do dia da mesma fonte da lista`() {
        val info = infoDiaComDoisPontos()

        assertEquals(-173, info.saldoDiaMinutos)
        assertEquals("-2h53", info.saldoDiaFormatado)
    }

    @Test
    fun `status do dia segue o saldo real e nao o resumo legado`() {
        assertEquals(StatusDiaResumo.NEGATIVO, infoDiaComDoisPontos().statusDia)
    }
}
