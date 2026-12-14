package br.com.tlmacedo.meuponto.presentation.components.relogio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Marcador de registro em outro dia (C-59): textos da faixa, do botão, do cabeçalho e da data real. */
class OutroDiaTest {

    private val hoje = LocalDate.of(2026, 10, 12)

    @Test
    fun `hoje nao tem marcador`() {
        assertNull(marcadorOutroDia(hoje, hoje))
        assertEquals("Confirmar saída", rotuloConfirmar("Saída", null))
    }

    @Test
    fun `ontem e o dia anterior`() {
        val marcador = marcadorOutroDia(hoje.minusDays(1), hoje)!!
        assertEquals("Registro do dia anterior", marcador.titulo)
        assertEquals("Jornada de domingo, 11/10 · não é de hoje", marcador.detalhe)
        assertEquals("Confirmar saída de 11/10", rotuloConfirmar("Saída", marcador))
    }

    @Test
    fun `mais antigo e registro de outro dia`() {
        val marcador = marcadorOutroDia(hoje.minusDays(3), hoje)!!
        assertEquals("Registro de outro dia", marcador.titulo)
        assertEquals("Jornada de sexta, 09/10 · não é de hoje", marcador.detalhe)
    }

    @Test
    fun `outro ano aparece com o ano`() {
        val marcador = marcadorOutroDia(LocalDate.of(2025, 12, 31), hoje)!!
        assertEquals("Jornada de quarta, 31/12/2025 · não é de hoje", marcador.detalhe)
        assertEquals("Confirmar entrada de 31/12/2025", rotuloConfirmar("Entrada", marcador))
        assertEquals("quarta, 31 de dezembro de 2025", diaPorExtenso(LocalDate.of(2025, 12, 31), hoje))
    }

    @Test
    fun `cabecalho e data real por extenso`() {
        assertEquals("segunda, 12 de outubro", diaPorExtenso(hoje, hoje))
        assertEquals(
            "Data real: segunda, 12/10, 00:40",
            dataReal(LocalDateTime.of(2026, 10, 12, 0, 40), hoje)
        )
    }
}
