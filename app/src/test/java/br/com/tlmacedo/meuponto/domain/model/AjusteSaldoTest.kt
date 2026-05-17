package br.com.tlmacedo.meuponto.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AjusteSaldoTest {

    private val dataBase = LocalDate.of(2024, 6, 10)

    @Test
    fun `isPositivo deve ser true quando minutos for maior que zero`() {
        val ajuste = criarAjuste(minutos = 60)
        assertTrue(ajuste.isPositivo)
        assertFalse(ajuste.isNegativo)
        assertFalse(ajuste.isNeutro)
    }

    @Test
    fun `isNegativo deve ser true quando minutos for menor que zero`() {
        val ajuste = criarAjuste(minutos = -30)
        assertFalse(ajuste.isPositivo)
        assertTrue(ajuste.isNegativo)
        assertFalse(ajuste.isNeutro)
    }

    @Test
    fun `isNeutro deve ser true quando minutos for zero`() {
        val ajuste = criarAjuste(minutos = 0)
        assertFalse(ajuste.isPositivo)
        assertFalse(ajuste.isNegativo)
        assertTrue(ajuste.isNeutro)
    }

    @Test
    fun `horas deve calcular corretamente`() {
        val ajuste = criarAjuste(minutos = 90) // 1h30
        assertEquals(1, ajuste.horas)
        assertEquals(30, ajuste.minutosRestantes)
    }

    @Test
    fun `horas deve calcular corretamente para ajuste negativo`() {
        val ajuste = criarAjuste(minutos = -150) // -2h30
        assertEquals(2, ajuste.horas)
        assertEquals(30, ajuste.minutosRestantes)
    }

    @Test
    fun `minutosFormatados deve ter sinal positivo quando positivo`() {
        val ajuste = criarAjuste(minutos = 90) // 1h30
        assertEquals("+01:30", ajuste.minutosFormatados)
    }

    @Test
    fun `minutosFormatados deve ter sinal negativo quando negativo`() {
        val ajuste = criarAjuste(minutos = -45)
        assertEquals("-00:45", ajuste.minutosFormatados)
    }

    @Test
    fun `minutosFormatadosExtenso deve formatar somente horas quando minutos restantes zero`() {
        val ajuste = criarAjuste(minutos = 120) // 2h
        assertEquals("+2h", ajuste.minutosFormatadosExtenso)
    }

    @Test
    fun `minutosFormatadosExtenso deve formatar somente minutos quando menor que 1h`() {
        val ajuste = criarAjuste(minutos = 45)
        assertEquals("+45min", ajuste.minutosFormatadosExtenso)
    }

    @Test
    fun `minutosFormatadosExtenso deve formatar horas e minutos corretamente`() {
        val ajuste = criarAjuste(minutos = 90)
        assertEquals("+1h 30min", ajuste.minutosFormatadosExtenso)
    }

    @Test
    fun `criarSaldoInicial deve criar ajuste com tipo correto`() {
        val ajuste = AjusteSaldo.criarSaldoInicial(empregoId = 1L, minutos = 240)
        assertEquals(TipoAjusteSaldo.SALDO_INICIAL, ajuste.tipo)
        assertEquals(240, ajuste.minutos)
    }

    @Test
    fun `criarManual deve criar ajuste com tipo MANUAL`() {
        val ajuste = AjusteSaldo.criarManual(
            empregoId = 1L,
            data = dataBase,
            minutos = 60,
            justificativa = "Reunião extra"
        )
        assertEquals(TipoAjusteSaldo.MANUAL, ajuste.tipo)
        assertEquals(dataBase, ajuste.data)
    }

    @Test
    fun `atualizar deve retornar copia com novos valores`() {
        val original = criarAjuste(minutos = 60)
        val atualizado = original.atualizar(minutos = 120, justificativa = "Atualizado")

        assertEquals(120, atualizado.minutos)
        assertEquals("Atualizado", atualizado.justificativa)
        assertEquals(original.empregoId, atualizado.empregoId)
        assertEquals(original.data, atualizado.data)
    }

    private fun criarAjuste(minutos: Int): AjusteSaldo = AjusteSaldo(
        empregoId = 1L,
        data = dataBase,
        minutos = minutos,
        justificativa = "Teste"
    )
}
