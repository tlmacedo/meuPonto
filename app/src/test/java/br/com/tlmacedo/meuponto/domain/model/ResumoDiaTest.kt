package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ResumoDiaTest {

    private val data = LocalDate.of(2024, 6, 10)

    @Test
    fun `dia normal sem ponto tem saldo zero`() {
        val resumo = ResumoDia(data = data, jornadaPrevistaMinutos = 480)

        assertEquals(0, resumo.saldoDiaMinutos)
        assertEquals(StatusDiaResumo.SEM_REGISTRO, resumo.status)
    }

    @Test
    fun `dia normal com ponto parcial continua negativo`() {
        val resumo = ResumoDia(
            data = data,
            entrada = LocalTime.of(8, 0),
            jornadaPrevistaMinutos = 480
        )

        assertEquals(-480, resumo.saldoDiaMinutos)
    }

    @Test
    fun `falta injustificada sem ponto debita a jornada`() {
        val resumo = ResumoDia(
            data = data, jornadaPrevistaMinutos = 480, tipoAusencia = TipoAusencia.Falta.Injustificada
        )

        assertEquals(-480, resumo.saldoDiaMinutos)
    }

    @Test
    fun `compensacao de banco sem ponto debita a jornada limitada ao saldo anterior`() {
        val resumo = ResumoDia(
            data = data,
            jornadaPrevistaMinutos = 480,
            tipoAusencia = TipoAusencia.CompensacaoBanco,
            saldoBancoMinutosAnterior = 600
        )

        assertEquals(-480, resumo.saldoDiaMinutos)
    }

    @Test
    fun `compensacao de banco sem ponto e sem saldo anterior nao debita`() {
        val resumo = ResumoDia(
            data = data, jornadaPrevistaMinutos = 480, tipoAusencia = TipoAusencia.CompensacaoBanco
        )

        assertEquals(0, resumo.saldoDiaMinutos)
    }

    @Test
    fun `feriado ferias e atestado sem ponto tem saldo zero`() {
        listOf(
            TipoAusencia.Feriado.Oficial,
            TipoAusencia.Ferias,
            TipoAusencia.Atestado
        ).forEach { tipo ->
            val resumo = ResumoDia(data = data, jornadaPrevistaMinutos = 480, tipoAusencia = tipo)

            assertEquals("saldo de $tipo", 0, resumo.saldoDiaMinutos)
        }
    }

    @Test
    fun `dia normal sem ponto e sem jornada prevista tem saldo zero`() {
        val resumo = ResumoDia(data = data, jornadaPrevistaMinutos = 0)

        assertEquals(0, resumo.saldoDiaMinutos)
    }
}
