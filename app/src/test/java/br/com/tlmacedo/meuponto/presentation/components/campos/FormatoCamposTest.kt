package br.com.tlmacedo.meuponto.presentation.components.campos

import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

class FormatoCamposTest {
    private val ptBr = Locale.forLanguageTag("pt-BR")
    private val enUs = Locale.US

    /** Simula digitar dígito a dígito num campo de moeda, como o componente faz. */
    private fun digitar(locale: Locale, digitos: String): Long? {
        var centavos: Long? = null
        for (d in digitos) {
            val exibido = centavos?.let { MascaraCampo.formatarMoeda(it, locale) }.orEmpty()
            centavos = MascaraCampo.valorMoedaDigitado(exibido, exibido + d)
        }
        return centavos
    }

    private fun apagarTudo(locale: Locale, inicial: Long): Long? {
        var centavos: Long? = inicial
        while (centavos != null) {
            val exibido = MascaraCampo.formatarMoeda(centavos, locale)
            centavos = MascaraCampo.valorMoedaDigitado(exibido, exibido.dropLast(1))
        }
        return centavos
    }

    @Test
    fun `moeda pt-BR digitando 425000`() {
        val c = digitar(ptBr, "425000")
        assertEquals(425000L, c)
        assertEquals("R$ 4.250,00", MascaraCampo.formatarMoeda(c!!, ptBr))
    }

    @Test
    fun `moeda en-US digitando 425000`() {
        val c = digitar(enUs, "425000")
        assertEquals(425000L, c)
        assertEquals("\$4,250.00", MascaraCampo.formatarMoeda(c!!, enUs))
    }

    @Test
    fun `apagar ate vazio volta a nulo nos dois idiomas`() {
        assertNull(apagarTudo(ptBr, 425000))
        assertNull(apagarTudo(enUs, 425000))
    }

    @Test
    fun `percentual segue o idioma`() {
        assertEquals("15,50", MascaraCampo.formatarPercentual(1550, Locale.forLanguageTag("pt-BR")))
        assertEquals("15.50", MascaraCampo.formatarPercentual(1550, Locale.forLanguageTag("en-US")))
        assertEquals("15,50", MascaraCampo.formatarPercentual(1550))
    }

    @Test
    fun `idioma sem suporte usa pt-BR e a funcao antiga continua igual`() {
        assertEquals("R$ 1,50", MascaraCampo.formatarMoeda(150, Locale.FRANCE))
        assertEquals("R$ 1,50", MascaraCampo.formatarMoeda(150))
    }

    @Test
    fun `data pt-BR usa barra e en-US usa hifen`() {
        val d = LocalDate.of(2026, 3, 1)
        assertEquals("01/03/2026", FormatoCampos.formatarData(d, ptBr))
        assertEquals("03-01-2026", FormatoCampos.formatarData(d, enUs))
        assertEquals("01/03/2026", FormatoCampos.formatarData(d, Locale.GERMANY))
    }

    @Test
    fun `hora e duracao por idioma`() {
        assertEquals("08:00", FormatoCampos.formatarHora(LocalTime.of(8, 0), ptBr))
        assertEquals("8:00 AM", FormatoCampos.formatarHora(LocalTime.of(8, 0), enUs))
        assertEquals("8h 12min", FormatoCampos.formatarDuracao(492))
        assertEquals("8h", FormatoCampos.formatarDuracao(480))
        assertEquals("45min", FormatoCampos.formatarDuracao(45))
    }

    @Test
    fun `periodo formatado com travessao`() {
        assertEquals(
            "09/03/2026 – 20/03/2026",
            FormatoCampos.formatarPeriodo(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 20), ptBr),
        )
    }

    @Test
    fun `semana comeca no domingo e numera por WeekFields nos dois idiomas`() {
        assertEquals(DayOfWeek.SUNDAY, FormatoCampos.primeiroDiaDaSemana(ptBr))
        assertEquals(DayOfWeek.SUNDAY, FormatoCampos.primeiroDiaDaSemana(enUs))
        // 01/03/2026 é domingo; semana 1 contém 1º de janeiro (quinta).
        assertEquals("W10", FormatoCampos.rotuloDaSemana(LocalDate.of(2026, 3, 1), ptBr))
        assertEquals("W10", FormatoCampos.rotuloDaSemana(LocalDate.of(2026, 3, 1), enUs))
        assertEquals("W01", FormatoCampos.rotuloDaSemana(LocalDate.of(2026, 1, 1), ptBr))
    }

    @Test
    fun `grade de marco de 2026 tem 5 semanas de domingo a sabado`() {
        val g = gradeDoMes(YearMonth.of(2026, 3), ptBr)
        assertEquals(5, g.size)
        assertEquals(LocalDate.of(2026, 3, 1), g.first().dias.first().data)
        assertTrue(g.first().dias.first().doMes)
        assertEquals(listOf("W10", "W11", "W12", "W13", "W14"), g.map { it.rotulo })
        assertEquals(LocalDate.of(2026, 4, 4), g.last().dias.last().data)
        assertFalse(g.last().dias.last().doMes)
        assertTrue(g.all { it.dias.size == 7 })
    }

    @Test
    fun `grade de fevereiro de 2026 comeca no domingo anterior`() {
        val g = gradeDoMes(YearMonth.of(2026, 2), ptBr)
        assertEquals(4, g.size)
        assertEquals(LocalDate.of(2026, 2, 1), g.first().dias.first().data)
        val abril = gradeDoMes(YearMonth.of(2026, 4), enUs)
        assertEquals(LocalDate.of(2026, 3, 29), abril.first().dias.first().data)
        assertFalse(abril.first().dias.first().doMes)
    }

    @Test
    fun `periodo marca inicio depois fim`() {
        val s = SelecaoPeriodo().tocar(LocalDate.of(2026, 3, 9))
        assertEquals(LocalDate.of(2026, 3, 9), s.inicio)
        assertNull(s.fim)
        assertNull(s.totalDias)
        val c = s.tocar(LocalDate.of(2026, 3, 20))
        assertEquals(LocalDate.of(2026, 3, 20), c.fim)
        assertEquals(12, c.totalDias)
        assertTrue(c.contem(LocalDate.of(2026, 3, 15)))
        assertFalse(c.contem(LocalDate.of(2026, 3, 21)))
    }

    @Test
    fun `periodo troca quando o fim e antes do inicio`() {
        val s = SelecaoPeriodo(LocalDate.of(2026, 3, 20)).tocar(LocalDate.of(2026, 3, 9))
        assertEquals(LocalDate.of(2026, 3, 9), s.inicio)
        assertEquals(LocalDate.of(2026, 3, 20), s.fim)
    }

    @Test
    fun `terceiro toque recomeca e mesmo dia conta um dia`() {
        val completo = SelecaoPeriodo(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 20))
        val novo = completo.tocar(LocalDate.of(2026, 3, 25))
        assertEquals(LocalDate.of(2026, 3, 25), novo.inicio)
        assertNull(novo.fim)
        assertEquals(1, novo.tocar(LocalDate.of(2026, 3, 25)).totalDias)
    }
}
