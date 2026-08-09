package br.com.tlmacedo.meuponto.domain.extensions

import br.com.tlmacedo.meuponto.domain.model.TipoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TipoAusenciaExtensionsTest {

    // ── Classificação de tipos ─────────────────────────────────────────────

    @Test
    fun `isFerias deve ser true apenas para Ferias`() {
        assertTrue(TipoAusencia.Ferias.isFerias)
        assertFalse(TipoAusencia.Folga.isFerias)
        assertFalse(TipoAusencia.Atestado.isFerias)
        assertFalse(TipoAusencia.Feriado.Oficial.isFerias)
    }

    @Test
    fun `isFeriado deve ser true para todos os subtipos de Feriado`() {
        assertTrue(TipoAusencia.Feriado.Oficial.isFeriado)
        assertTrue(TipoAusencia.Feriado.DiaPonte.isFeriado)
        assertTrue(TipoAusencia.Feriado.Facultativo.isFeriado)
        assertFalse(TipoAusencia.Ferias.isFeriado)
        assertFalse(TipoAusencia.Folga.isFeriado)
    }

    @Test
    fun `isFeriadoOficial deve ser true apenas para Feriado_Oficial`() {
        assertTrue(TipoAusencia.Feriado.Oficial.isFeriadoOficial)
        assertFalse(TipoAusencia.Feriado.DiaPonte.isFeriadoOficial)
        assertFalse(TipoAusencia.Feriado.Facultativo.isFeriadoOficial)
    }

    @Test
    fun `isDiaPonte deve ser true apenas para Feriado_DiaPonte`() {
        assertTrue(TipoAusencia.Feriado.DiaPonte.isDiaPonte)
        assertFalse(TipoAusencia.Feriado.Oficial.isDiaPonte)
    }

    @Test
    fun `isFacultativo deve ser true apenas para Feriado_Facultativo`() {
        assertTrue(TipoAusencia.Feriado.Facultativo.isFacultativo)
        assertFalse(TipoAusencia.Feriado.Oficial.isFacultativo)
    }

    @Test
    fun `isAtestado deve ser true apenas para Atestado`() {
        assertTrue(TipoAusencia.Atestado.isAtestado)
        assertFalse(TipoAusencia.Declaracao.isAtestado)
        assertFalse(TipoAusencia.Ferias.isAtestado)
    }

    @Test
    fun `isDeclaracao deve ser true apenas para Declaracao`() {
        assertTrue(TipoAusencia.Declaracao.isDeclaracao)
        assertFalse(TipoAusencia.Abono.isDeclaracao)
        assertFalse(TipoAusencia.Atestado.isDeclaracao)
    }

    @Test
    fun `isAbono deve ser true apenas para Abono`() {
        assertTrue(TipoAusencia.Abono.isAbono)
        assertFalse(TipoAusencia.Declaracao.isAbono)
        assertFalse(TipoAusencia.Atestado.isAbono)
    }

    @Test
    fun `isDayOff deve ser true apenas para DayOff`() {
        assertTrue(TipoAusencia.DayOff.isDayOff)
        assertFalse(TipoAusencia.Folga.isDayOff)
    }

    @Test
    fun `isDiminuirBanco deve ser true apenas para CompensacaoBanco`() {
        assertTrue(TipoAusencia.CompensacaoBanco.isDiminuirBanco)
        assertFalse(TipoAusencia.DayOff.isDiminuirBanco)
    }

    @Test
    fun `isFaltaJustificada deve ser true apenas para Falta_Justificada`() {
        assertTrue(TipoAusencia.Falta.Justificada.isFaltaJustificada)
        assertFalse(TipoAusencia.Falta.Injustificada.isFaltaJustificada)
    }

    @Test
    fun `isFaltaInjustificada deve ser true apenas para Falta_Injustificada`() {
        assertTrue(TipoAusencia.Falta.Injustificada.isFaltaInjustificada)
        assertFalse(TipoAusencia.Falta.Justificada.isFaltaInjustificada)
    }

    // ── Extensões nullable ─────────────────────────────────────────────────

    @Test
    fun `isNormalOrTrue deve ser true quando tipo e null`() {
        val tipo: TipoAusencia? = null
        assertTrue(tipo.isNormalOrTrue)
    }

    @Test
    fun `isFolgaOrFalse deve ser false quando tipo e null`() {
        val tipo: TipoAusencia? = null
        assertFalse(tipo.isFolgaOrFalse)
    }

    @Test
    fun `isFeriasOrFalse deve ser false quando tipo e null`() {
        val tipo: TipoAusencia? = null
        assertFalse(tipo.isFeriasOrFalse)
    }

    // ── Regras derivadas ───────────────────────────────────────────────────

    @Test
    fun `isAbonado deve ser true para Ferias`() {
        assertTrue(TipoAusencia.Ferias.isAbonado)
    }

    @Test
    fun `isAbonado deve ser true para Feriado`() {
        assertTrue(TipoAusencia.Feriado.Oficial.isAbonado)
        assertTrue(TipoAusencia.Feriado.Facultativo.isAbonado)
        assertTrue(TipoAusencia.Feriado.DiaPonte.isAbonado)
    }

    @Test
    fun `isAbonado deve ser true para Atestado e DayOff`() {
        assertTrue(TipoAusencia.Atestado.isAbonado)
        assertTrue(TipoAusencia.DayOff.isAbonado)
        assertTrue(TipoAusencia.Falta.Justificada.isAbonado)
    }

    @Test
    fun `isAbonado deve ser false para Falta_Injustificada`() {
        assertFalse(TipoAusencia.Falta.Injustificada.isAbonado)
    }

    @Test
    fun `isDebito deve ser true para Falta_Injustificada e CompensacaoBanco`() {
        assertTrue(TipoAusencia.Falta.Injustificada.isDebito)
        assertTrue(TipoAusencia.CompensacaoBanco.isDebito)
    }

    @Test
    fun `isDebito deve ser false para tipos abonados`() {
        assertFalse(TipoAusencia.Ferias.isDebito)
        assertFalse(TipoAusencia.Feriado.Oficial.isDebito)
        assertFalse(TipoAusencia.Atestado.isDebito)
    }

    @Test
    fun `isParcial deve ser true para Declaracao e Abono`() {
        assertTrue(TipoAusencia.Declaracao.isParcial)
        assertTrue(TipoAusencia.Abono.isParcial)
        assertFalse(TipoAusencia.Ferias.isParcial)
        assertFalse(TipoAusencia.Atestado.isParcial)
    }

    @Test
    fun `isIntegral deve ser o oposto de isParcial`() {
        assertFalse(TipoAusencia.Declaracao.isIntegral)
        assertTrue(TipoAusencia.Ferias.isIntegral)
        assertTrue(TipoAusencia.Atestado.isIntegral)
    }

    @Test
    fun `bloqueiaPonto deve ser true para Ferias e DayOff`() {
        assertTrue(TipoAusencia.Ferias.bloqueiaPonto)
        assertTrue(TipoAusencia.DayOff.bloqueiaPonto)
    }

    // ── Prioridade ─────────────────────────────────────────────────────────

    @Test
    fun `Falta_Injustificada deve ter maior prioridade que Ferias`() {
        assertTrue(TipoAusencia.Falta.Injustificada.prioridade > TipoAusencia.Ferias.prioridade)
    }

    @Test
    fun `Atestado deve ter maior prioridade que DayOff`() {
        assertTrue(TipoAusencia.Atestado.prioridade > TipoAusencia.DayOff.prioridade)
    }

    @Test
    fun `Feriado_Oficial deve ter maior prioridade que DiaPonte`() {
        assertTrue(TipoAusencia.Feriado.Oficial.prioridade > TipoAusencia.Feriado.DiaPonte.prioridade)
    }

    @Test
    fun `todos os tipos devem ter prioridade unica`() {
        val tipos = listOf(
            TipoAusencia.Falta.Injustificada,
            TipoAusencia.Falta.Justificada,
            TipoAusencia.Atestado,
            TipoAusencia.Declaracao,
            TipoAusencia.Abono,
            TipoAusencia.DayOff,
            TipoAusencia.CompensacaoBanco,
            TipoAusencia.Treinamento,
            TipoAusencia.Ferias,
            TipoAusencia.Feriado.Oficial,
            TipoAusencia.Feriado.DiaPonte,
            TipoAusencia.Feriado.Facultativo,
            TipoAusencia.Folga
        )
        val prioridades = tipos.map { it.prioridade }
        assertEquals(prioridades.size, prioridades.toSet().size)
    }

    // ── Conversão para TipoJornadaDia ──────────────────────────────────────

    @Test
    fun `toTipoJornadaDia deve mapear Ferias para FERIAS`() {
        assertEquals(TipoJornadaDia.FERIAS, TipoAusencia.Ferias.toTipoJornadaDia())
    }

    @Test
    fun `toTipoJornadaDia deve mapear Feriado_Oficial e DiaPonte para FERIADO`() {
        assertEquals(TipoJornadaDia.FERIADO, TipoAusencia.Feriado.Oficial.toTipoJornadaDia())
        assertEquals(TipoJornadaDia.FERIADO, TipoAusencia.Feriado.DiaPonte.toTipoJornadaDia())
    }

    @Test
    fun `toTipoJornadaDia deve mapear Feriado_Facultativo para PONTO_FACULTATIVO`() {
        assertEquals(TipoJornadaDia.PONTO_FACULTATIVO, TipoAusencia.Feriado.Facultativo.toTipoJornadaDia())
    }

    @Test
    fun `toTipoJornadaDia deve mapear Atestado para LICENCA`() {
        assertEquals(TipoJornadaDia.LICENCA, TipoAusencia.Atestado.toTipoJornadaDia())
    }

    @Test
    fun `toTipoJornadaDia deve mapear Folga para FOLGA`() {
        assertEquals(TipoJornadaDia.FOLGA, TipoAusencia.Folga.toTipoJornadaDia())
    }

    @Test
    fun `toTipoJornadaDia deve mapear Falta_Injustificada CompensacaoBanco e Treinamento para NORMAL`() {
        assertEquals(TipoJornadaDia.NORMAL, TipoAusencia.Falta.Injustificada.toTipoJornadaDia())
        assertEquals(TipoJornadaDia.NORMAL, TipoAusencia.CompensacaoBanco.toTipoJornadaDia())
        assertEquals(TipoJornadaDia.NORMAL, TipoAusencia.Treinamento.toTipoJornadaDia())
    }

    @Test
    fun `toTipoJornadaDia deve mapear DayOff e Falta_Justificada para COMPENSACAO`() {
        assertEquals(TipoJornadaDia.COMPENSACAO, TipoAusencia.DayOff.toTipoJornadaDia())
        assertEquals(TipoJornadaDia.COMPENSACAO, TipoAusencia.Falta.Justificada.toTipoJornadaDia())
        assertEquals(TipoJornadaDia.COMPENSACAO, TipoAusencia.Declaracao.toTipoJornadaDia())
        assertEquals(TipoJornadaDia.COMPENSACAO, TipoAusencia.Abono.toTipoJornadaDia())
    }
}
