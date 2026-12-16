package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/** Textos das ligações da linha do tempo (PR 5 do redesenho da Home). */
class LinhaDoTempoTextosTest {

    private val dia = LocalDate.of(2026, 10, 12)

    private fun ponto(id: Long, hora: Int, minuto: Int): Ponto {
        val dh = LocalDateTime.of(dia, java.time.LocalTime.of(hora, minuto))
        return Ponto(id = id, empregoId = 1L, dataHora = dh, horaConsiderada = dh.toLocalTime(), data = dia)
    }

    private fun intervalo(
        real: Int?, considerado: Int?, tipo: TipoPausa? = null
    ) = IntervaloPonto(
        entrada = ponto(3, 13, 4),
        saida = ponto(4, 17, 31),
        pausaAntesMinutosReal = real,
        pausaAntesMinutosConsiderada = considerado,
        tipoPausa = tipo
    )

    @Test
    fun `sem pausa antes nao ha texto de intervalo`() {
        assertNull(textoDoIntervalo(intervalo(null, null)))
        assertNull(textoDoIntervalo(intervalo(0, 0)))
    }

    @Test
    fun `pausa sem tolerancia mostra so o valor considerado`() {
        val t = textoDoIntervalo(intervalo(59, 59, TipoPausa.SAIDA_RAPIDA))!!
        assertEquals("Saída rápida", t.titulo)
        assertEquals("00h 59min", t.considerado)
        assertNull(t.real)
        assertFalse(t.comTolerancia)
    }

    @Test
    fun `tolerancia aplicada mostra o real riscado e o considerado`() {
        val t = textoDoIntervalo(intervalo(72, 60, TipoPausa.ALMOCO))!!
        assertEquals("Almoço", t.titulo)
        assertEquals("01h 12min", t.real)
        assertEquals("01h 00min", t.considerado)
        assertTrue(t.comTolerancia)
    }

    @Test
    fun `tipo de pausa ausente assume almoco como a tela antiga`() {
        assertEquals("Almoço", textoDoIntervalo(intervalo(60, 60, null))!!.titulo)
    }

    @Test
    fun `todo tipo de pausa tem titulo`() {
        TipoPausa.entries.forEach { assertTrue(tituloDaPausa(it).isNotBlank()) }
    }

    @Test
    fun `textos de turno e de intervalo em andamento`() {
        assertEquals("04h 03min trabalhados", textoTurnoFechado("04h 03min"))
        assertEquals("03:24:11 em andamento", textoTurnoEmAndamento(Duration.ofSeconds(3 * 3600 + 24 * 60 + 11)))
        assertEquals("00:12:05 em intervalo", textoIntervaloEmAndamento(Duration.ofSeconds(12 * 60 + 5)))
    }

    @Test
    fun `texto anotado risca o real so quando a tolerancia mudou o valor`() {
        val ajustado = textoAnotadoDoIntervalo(textoDoIntervalo(intervalo(72, 60, TipoPausa.ALMOCO))!!)
        assertEquals("Almoço · 01h 12min → 01h 00min · tolerância", ajustado.text)
        assertEquals(1, ajustado.spanStyles.size)
        assertEquals("01h 12min", ajustado.text.substring(ajustado.spanStyles[0].start, ajustado.spanStyles[0].end))

        val simples = textoAnotadoDoIntervalo(textoDoIntervalo(intervalo(59, 59, TipoPausa.SAIDA_RAPIDA))!!)
        assertEquals("Saída rápida · 00h 59min", simples.text)
        assertTrue(simples.spanStyles.isEmpty())
    }
}
