package br.com.tlmacedo.meuponto.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class IntervaloCalculadoTest {

    @Test
    fun `calcular deve aplicar tolerancia quando retorno excede previsto dentro do limite`() {
        val intervalo = IntervaloCalculado.calcular(
            saida = LocalTime.of(12, 0),
            retorno = LocalTime.of(13, 5),
            minutosPrevistos = 60,
            toleranciaMinutos = 5
        )

        assertEquals(65, intervalo.minutosReais)
        assertEquals(60, intervalo.minutosParaCalculo)
        assertEquals(LocalTime.of(13, 0), intervalo.retornoConsiderado)
        assertTrue(intervalo.toleranciaAplicada)
        assertFalse(intervalo.excedeuTolerancia)
        assertEquals(0, intervalo.saldoMinutos)
    }

    @Test
    fun `calcular deve marcar excesso quando retorno passa da tolerancia`() {
        val intervalo = IntervaloCalculado.calcular(
            saida = LocalTime.of(12, 0),
            retorno = LocalTime.of(13, 6),
            minutosPrevistos = 60,
            toleranciaMinutos = 5
        )

        assertEquals(66, intervalo.minutosReais)
        assertEquals(66, intervalo.minutosParaCalculo)
        assertFalse(intervalo.toleranciaAplicada)
        assertTrue(intervalo.excedeuTolerancia)
        assertFalse(intervalo.estaDentroDoPrevisto)
        assertEquals(6, intervalo.saldoMinutos)
    }

    @Test
    fun `calcular deve marcar intervalo insuficiente quando retorno antes do previsto`() {
        val intervalo = IntervaloCalculado.calcular(
            saida = LocalTime.of(12, 0),
            retorno = LocalTime.of(12, 45),
            minutosPrevistos = 60,
            toleranciaMinutos = 5
        )

        assertTrue(intervalo.intervaloInsuficiente)
        assertFalse(intervalo.estaDentroDoPrevisto)
        assertEquals(-15, intervalo.saldoMinutos)
        assertEquals("00:45", intervalo.duracaoFormatada)
    }

    @Test
    fun `calcular deve proteger contra retorno anterior a saida`() {
        val intervalo = IntervaloCalculado.calcular(
            saida = LocalTime.of(13, 0),
            retorno = LocalTime.of(12, 0),
            minutosPrevistos = 60,
            toleranciaMinutos = 5
        )

        assertEquals(0, intervalo.minutosReais)
        assertEquals(0, intervalo.minutosParaCalculo)
        assertEquals(LocalTime.of(13, 0), intervalo.retornoConsiderado)
        assertTrue(intervalo.intervaloInsuficiente)
    }
}
