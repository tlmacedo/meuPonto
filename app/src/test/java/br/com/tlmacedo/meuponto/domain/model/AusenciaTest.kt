package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class AusenciaTest {

    private val dataBase = LocalDate.of(2024, 6, 10)

    // ========================================================================
    // quantidadeDias
    // ========================================================================

    @Test
    fun `quantidadeDias deve retornar 1 para dia unico`() {
        val ausencia = criarAusencia(dataInicio = dataBase, dataFim = dataBase)
        assertEquals(1, ausencia.quantidadeDias)
    }

    @Test
    fun `quantidadeDias deve retornar correto para periodo de 5 dias`() {
        val ausencia = criarAusencia(dataInicio = dataBase, dataFim = dataBase.plusDays(4))
        assertEquals(5, ausencia.quantidadeDias)
    }

    // ========================================================================
    // isDiaUnico / isPeriodo
    // ========================================================================

    @Test
    fun `isDiaUnico deve ser true quando inicio igual ao fim`() {
        val ausencia = criarAusencia(dataInicio = dataBase, dataFim = dataBase)
        assertTrue(ausencia.isDiaUnico)
        assertFalse(ausencia.isPeriodo)
    }

    @Test
    fun `isPeriodo deve ser true quando inicio diferente do fim`() {
        val ausencia = criarAusencia(dataInicio = dataBase, dataFim = dataBase.plusDays(5))
        assertTrue(ausencia.isPeriodo)
        assertFalse(ausencia.isDiaUnico)
    }

    // ========================================================================
    // isAtivaNaData
    // ========================================================================

    @Test
    fun `isAtivaNaData deve retornar true para data dentro do periodo`() {
        val ausencia = criarAusencia(
            dataInicio = dataBase,
            dataFim = dataBase.plusDays(10),
            ativo = true
        )
        assertTrue(ausencia.isAtivaNaData(dataBase.plusDays(5)))
    }

    @Test
    fun `isAtivaNaData deve retornar false para ausencia inativa`() {
        val ausencia = criarAusencia(
            dataInicio = dataBase,
            dataFim = dataBase.plusDays(10),
            ativo = false
        )
        assertFalse(ausencia.isAtivaNaData(dataBase.plusDays(5)))
    }

    @Test
    fun `isAtivaNaData deve retornar true para data exatamente no inicio`() {
        val ausencia = criarAusencia(dataInicio = dataBase, dataFim = dataBase.plusDays(5), ativo = true)
        assertTrue(ausencia.isAtivaNaData(dataBase))
    }

    @Test
    fun `isAtivaNaData deve retornar true para data exatamente no fim`() {
        val ausencia = criarAusencia(dataInicio = dataBase, dataFim = dataBase.plusDays(5), ativo = true)
        assertTrue(ausencia.isAtivaNaData(dataBase.plusDays(5)))
    }

    @Test
    fun `isAtivaNaData deve retornar false para data antes do inicio`() {
        val ausencia = criarAusencia(dataInicio = dataBase, dataFim = dataBase.plusDays(5), ativo = true)
        assertFalse(ausencia.isAtivaNaData(dataBase.minusDays(1)))
    }

    @Test
    fun `isAtivaNaData deve retornar false para data apos o fim`() {
        val ausencia = criarAusencia(dataInicio = dataBase, dataFim = dataBase.plusDays(5), ativo = true)
        assertFalse(ausencia.isAtivaNaData(dataBase.plusDays(6)))
    }

    // ========================================================================
    // contemData
    // ========================================================================

    @Test
    fun `contemData deve retornar true independente de ativo`() {
        val ausenciaInativa = criarAusencia(dataInicio = dataBase, dataFim = dataBase.plusDays(3), ativo = false)
        assertTrue(ausenciaInativa.contemData(dataBase.plusDays(1)))
    }

    @Test
    fun `contemData deve retornar false para data fora do periodo`() {
        val ausencia = criarAusencia(dataInicio = dataBase, dataFim = dataBase.plusDays(3))
        assertFalse(ausencia.contemData(dataBase.plusDays(10)))
    }

    // ========================================================================
    // sobrepoeComPeriodo
    // ========================================================================

    @Test
    fun `sobrepoeComPeriodo deve retornar true quando periodos se sobrepuserem`() {
        val ausencia = criarAusencia(
            dataInicio = LocalDate.of(2024, 6, 10),
            dataFim = LocalDate.of(2024, 6, 20)
        )
        assertTrue(ausencia.sobrepoeComPeriodo(
            inicio = LocalDate.of(2024, 6, 15),
            fim = LocalDate.of(2024, 6, 25)
        ))
    }

    @Test
    fun `sobrepoeComPeriodo deve retornar false quando periodos nao se sobpuserem`() {
        val ausencia = criarAusencia(
            dataInicio = LocalDate.of(2024, 6, 10),
            dataFim = LocalDate.of(2024, 6, 14)
        )
        assertFalse(ausencia.sobrepoeComPeriodo(
            inicio = LocalDate.of(2024, 6, 15),
            fim = LocalDate.of(2024, 6, 20)
        ))
    }

    @Test
    fun `sobrepoeComPeriodo deve retornar true para periodos adjacentes no mesmo dia`() {
        val ausencia = criarAusencia(
            dataInicio = LocalDate.of(2024, 6, 10),
            dataFim = LocalDate.of(2024, 6, 15)
        )
        assertTrue(ausencia.sobrepoeComPeriodo(
            inicio = LocalDate.of(2024, 6, 15),
            fim = LocalDate.of(2024, 6, 20)
        ))
    }

    // ========================================================================
    // zeraJornadaEfetiva
    // ========================================================================

    @Test
    fun `zeraJornadaEfetiva deve ser true para Ferias`() {
        val ausencia = criarAusencia(tipo = TipoAusencia.Ferias)
        assertTrue(ausencia.zeraJornadaEfetiva)
    }

    @Test
    fun `zeraJornadaEfetiva deve ser false para Atestado pois abono e condicional`() {
        val ausencia = criarAusencia(tipo = TipoAusencia.Atestado)
        assertFalse(ausencia.zeraJornadaEfetiva)
    }

    @Test
    fun `zeraJornadaEfetiva deve depender do tipoFolga para Folga`() {
        val folgaCompensacao = criarAusencia(tipo = TipoAusencia.Folga, tipoFolga = TipoFolga.COMPENSACAO)
        val folgaDayOff = criarAusencia(tipo = TipoAusencia.Folga, tipoFolga = TipoFolga.DAY_OFF)

        assertFalse(folgaCompensacao.zeraJornadaEfetiva)
        assertTrue(folgaDayOff.zeraJornadaEfetiva)
    }

    // ========================================================================
    // horaFimDeclaracao
    // ========================================================================

    @Test
    fun `horaFimDeclaracao deve calcular hora de fim corretamente`() {
        val ausencia = criarAusencia(tipo = TipoAusencia.Declaracao).copy(
            horaInicio = LocalTime.of(10, 0),
            duracaoDeclaracaoMinutos = 90
        )
        assertEquals(LocalTime.of(11, 30), ausencia.horaFimDeclaracao)
    }

    @Test
    fun `horaFimDeclaracao deve retornar null quando horaInicio for nulo`() {
        val ausencia = criarAusencia(tipo = TipoAusencia.Declaracao).copy(
            horaInicio = null,
            duracaoDeclaracaoMinutos = 60
        )
        assertNull(ausencia.horaFimDeclaracao)
    }

    // ========================================================================
    // Factory methods
    // ========================================================================

    @Test
    fun `criarFerias deve criar ausencia com tipo correto e periodo aquisitivo`() {
        val pa_inicio = LocalDate.of(2023, 1, 1)
        val pa_fim = LocalDate.of(2023, 12, 31)
        val ausencia = Ausencia.criarFerias(
            empregoId = 1L,
            dataInicio = dataBase,
            dataFim = dataBase.plusDays(29),
            dataInicioPeriodoAquisitivo = pa_inicio,
            dataFimPeriodoAquisitivo = pa_fim
        )

        assertEquals(TipoAusencia.Ferias, ausencia.tipo)
        assertEquals(pa_inicio, ausencia.dataInicioPeriodoAquisitivo)
        assertEquals(pa_fim, ausencia.dataFimPeriodoAquisitivo)
        assertEquals(30, ausencia.quantidadeDias)
    }

    @Test
    fun `criarAtestado deve criar ausencia com tipo correto`() {
        val ausencia = Ausencia.criarAtestado(
            empregoId = 1L,
            dataInicio = dataBase,
            motivo = "Consulta médica"
        )

        assertEquals(TipoAusencia.Atestado, ausencia.tipo)
        assertEquals("Consulta médica", ausencia.observacao)
        assertTrue(ausencia.isDiaUnico)
    }

    private fun criarAusencia(
        id: Long = 1L,
        empregoId: Long = 1L,
        tipo: TipoAusencia = TipoAusencia.Ferias,
        tipoFolga: TipoFolga? = null,
        dataInicio: LocalDate = dataBase,
        dataFim: LocalDate = dataBase,
        ativo: Boolean = true
    ): Ausencia = Ausencia(
        id = id,
        empregoId = empregoId,
        tipo = tipo,
        tipoFolga = tipoFolga,
        dataInicio = dataInicio,
        dataFim = dataFim,
        ativo = ativo
    )
}
