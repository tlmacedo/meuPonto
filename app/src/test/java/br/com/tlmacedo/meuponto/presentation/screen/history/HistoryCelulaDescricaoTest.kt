package br.com.tlmacedo.meuponto.presentation.screen.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Descrição curta da célula: nome do feriado abreviado e "xx/yy dias" das férias. */
class HistoryCelulaDescricaoTest {

    @Test fun `nossa senhora vira Nsra`() = assertEquals("Nsra Aparec.", nomeCurtoDoFeriado("Nossa Senhora Aparecida"))
    @Test fun `nome curto fica como esta`() = assertEquals("Tiradentes", nomeCurtoDoFeriado("Tiradentes"))
    @Test fun `tira Dia de`() = assertEquals("Finados", nomeCurtoDoFeriado("Dia de Finados"))
    @Test fun `tira Dia do e Dia da`() {
        assertEquals("Trabalhador", nomeCurtoDoFeriado("Dia do Trabalhador"))
        assertEquals("Consc. Negra", nomeCurtoDoFeriado("Dia da Consciência Negra"))
    }
    @Test fun `independencia abrevia`() = assertEquals("Indep. do Brasil", nomeCurtoDoFeriado("Independência do Brasil"))
    @Test fun `proclamacao abrevia`() = assertEquals("Procl. da Rep.", nomeCurtoDoFeriado("Proclamação da República"))
    @Test fun `santo e santa abreviam`() {
        assertEquals("S. Antônio", nomeCurtoDoFeriado("Santo Antônio"))
        assertEquals("Sta. Luzia", nomeCurtoDoFeriado("Santa Luzia"))
    }
    @Test fun `nunca devolve vazio`() {
        assertEquals("Feriado", nomeCurtoDoFeriado(null))
        assertEquals("Feriado", nomeCurtoDoFeriado("   "))
        assertEquals("Dia de", nomeCurtoDoFeriado("Dia de"))
    }

    private val inicio = LocalDate.of(2026, 10, 19)
    private val fim = LocalDate.of(2026, 11, 7) // 20 dias

    @Test fun `dia do meio`() = assertEquals("3/20 dias", descricaoDiasDeFerias(LocalDate.of(2026, 10, 21), inicio, fim))
    @Test fun `primeiro dia`() = assertEquals("1/20 dias", descricaoDiasDeFerias(inicio, inicio, fim))
    @Test fun `ultimo dia`() = assertEquals("20/20 dias", descricaoDiasDeFerias(fim, inicio, fim))
    @Test fun `periodo de um dia`() = assertEquals("1/1 dia", descricaoDiasDeFerias(inicio, inicio, inicio))
    @Test fun `fora do periodo`() = assertNull(descricaoDiasDeFerias(fim.plusDays(1), inicio, fim))
    @Test fun `fala dos dias de ferias`() = assertEquals("dia 3 de 20 de férias", falaDiasDeFerias(LocalDate.of(2026, 10, 21), inicio, fim))

    @Test fun `Dia do Trabalho vira Trabalho`() = assertEquals("Trabalho", nomeCurtoDoFeriado("Dia do Trabalho"))
    @Test fun `Confraternizacao Universal abrevia`() = assertEquals("Confrat. Univ.", nomeCurtoDoFeriado("Confraternização Universal"))
    @Test fun `normaliza a caixa`() = assertEquals("Consc. Negra", nomeCurtoDoFeriado("Consciência negra"))
    @Test fun `fala de um dia so`() = assertEquals("dia 1 de 1 de férias", falaDiasDeFerias(inicio, inicio, inicio))
}
