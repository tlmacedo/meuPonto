package br.com.tlmacedo.meuponto.util.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MinutosFormattersTest {

    @Test
    fun `formatarComoHoraMinuto deve limitar negativos em zero`() {
        assertEquals("00h 00min", (-15).formatarComoHoraMinuto())
        assertEquals("00h 00min", 0.formatarComoHoraMinuto())
        assertEquals("02h 05min", 125.formatarComoHoraMinuto())
    }

    @Test
    fun `formatarComoSaldoHoraMinuto deve incluir sinal apenas para saldos nao zero`() {
        assertEquals("+00h 45min", 45.formatarComoSaldoHoraMinuto())
        assertEquals("-00h 45min", (-45).formatarComoSaldoHoraMinuto())
        assertEquals("00h 00min", 0.formatarComoSaldoHoraMinuto())
    }

    @Test
    fun `formatarComoSaldoCompacto deve usar sinal positivo para zero`() {
        assertEquals("+00:00", 0.formatarComoSaldoCompacto())
        assertEquals("+01:15", 75.formatarComoSaldoCompacto())
        assertEquals("-01:15", (-75).formatarComoSaldoCompacto())
    }

    @Test
    fun `formatarComoDuracaoCurta deve omitir minutos quando duracao fecha em horas`() {
        assertEquals("30min", 30.formatarComoDuracaoCurta())
        assertEquals("1h", 60.formatarComoDuracaoCurta())
        assertEquals("1h 30min", 90.formatarComoDuracaoCurta())
        assertEquals("0min", (-30).formatarComoDuracaoCurta())
    }

    @Test
    fun `formatar periodos de ferias deve tratar gozo e aquisitivo`() {
        val inicio = LocalDate.of(2026, 1, 5)
        val fim = LocalDate.of(2026, 1, 20)

        assertEquals("05/01/2026 (seg.) ~ 20/01/2026 (ter.)", formatarGozoFerias(inicio, fim))
        assertEquals("05/01/2026 ~ 20/01/2026", formatarAquisitivoFerias(inicio, fim))
        assertNull(formatarAquisitivoFerias(null, fim))
        assertNull(formatarAquisitivoFerias(inicio, null))
    }
}
