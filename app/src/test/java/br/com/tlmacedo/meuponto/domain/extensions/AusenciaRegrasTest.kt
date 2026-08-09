package br.com.tlmacedo.meuponto.domain.extensions

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * Testes de regressão das regras de ausência.
 *
 * Fase 2.1B:
 * a regra de negócio de ausência afeta resumo diário, saldo do dia,
 * banco de horas, status do dia e permissões de registro de ponto.
 */
class AusenciaRegrasTest {

    private val empregoId = 1L
    private val data = LocalDate.of(2026, 5, 5)
    private val jornada = 480

    @Test
    fun `folga sem subtipo deve zerar jornada e permitir ponto como extra`() {
        val ausencia = ausencia(TipoAusencia.Folga)

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_ZERO_PONTO_PERMITIDO,
            regra.comportamento
        )
        assertTrue(regra.jornadaZero)
        assertTrue(regra.trabalhoViraExtra)
        assertTrue(ausencia.permiteNovoRegistroPonto)
        assertEquals(0, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(0, ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 0))
        assertEquals(0, ausencia.calcularDebitoIntegralMinutos(jornada))
    }

    @Test
    fun `folga day off deve zerar jornada e bloquear ponto`() {
        val ausencia = ausencia(
            tipo = TipoAusencia.Folga,
            tipoFolga = TipoFolga.DAY_OFF
        )

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_ZERO_PONTO_BLOQUEADO,
            regra.comportamento
        )
        assertTrue(regra.jornadaZero)
        assertFalse(regra.trabalhoViraExtra)
        assertFalse(ausencia.permiteNovoRegistroPonto)
        assertEquals(0, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(0, ausencia.calcularDebitoIntegralMinutos(jornada))
    }

    @Test
    fun `folga compensacao deve manter jornada normal e debitar integralmente`() {
        val ausencia = ausencia(
            tipo = TipoAusencia.Folga,
            tipoFolga = TipoFolga.COMPENSACAO
        )

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_NORMAL_DEBITA_INTEGRAL,
            regra.comportamento
        )
        assertFalse(regra.jornadaZero)
        assertTrue(regra.debitaIntegral)
        assertFalse(ausencia.permiteNovoRegistroPonto)
        assertEquals(jornada, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(-jornada, ausencia.calcularDebitoIntegralMinutos(jornada))
    }

    @Test
    fun `day off direto deve zerar jornada e bloquear ponto`() {
        val ausencia = ausencia(TipoAusencia.DayOff)

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_ZERO_PONTO_BLOQUEADO,
            regra.comportamento
        )
        assertTrue(regra.jornadaZero)
        assertFalse(ausencia.permiteNovoRegistroPonto)
        assertEquals(0, ausencia.calcularJornadaConsideradaMinutos(jornada))
    }

    @Test
    fun `ferias deve zerar jornada bloquear ponto e nao exigir documento`() {
        val ausencia = ausencia(TipoAusencia.Ferias)

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_ZERO_PONTO_BLOQUEADO,
            regra.comportamento
        )
        assertTrue(regra.jornadaZero)
        assertFalse(ausencia.documentoObrigatorio)
        assertFalse(ausencia.permiteNovoRegistroPonto)
        assertEquals(0, ausencia.calcularJornadaConsideradaMinutos(jornada))
    }

    @Test
    fun `feriado oficial deve zerar jornada e permitir trabalho como extra`() {
        val ausencia = ausencia(TipoAusencia.Feriado.Oficial)

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_ZERO_PONTO_PERMITIDO,
            regra.comportamento
        )
        assertTrue(regra.jornadaZero)
        assertTrue(regra.trabalhoViraExtra)
        assertTrue(ausencia.permiteNovoRegistroPonto)
        assertEquals(0, ausencia.calcularJornadaConsideradaMinutos(jornada))
    }

    @Test
    fun `atestado deve manter jornada normal e abonar restante`() {
        val ausencia = ausencia(TipoAusencia.Atestado)

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_NORMAL_ABONA_RESTANTE,
            regra.comportamento
        )
        assertTrue(regra.abonaRestante)
        assertTrue(ausencia.documentoObrigatorio)
        assertFalse(ausencia.permiteNovoRegistroPonto)
        assertEquals(jornada, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(480, ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 0))
        assertEquals(240, ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 240))
        assertEquals(0, ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 480))
    }

    @Test
    fun `declaracao deve manter jornada normal permitir ponto e abonar parcialmente`() {
        val ausencia = declaracao(
            duracaoDeclaracaoMinutos = 120,
            duracaoAbonoMinutos = 120
        )

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_NORMAL_ABONO_PARCIAL,
            regra.comportamento
        )
        assertTrue(regra.abonaParcial)
        assertTrue(ausencia.documentoObrigatorio)
        assertTrue(ausencia.permiteNovoRegistroPonto)
        assertFalse(ausencia.entraComoTipoPrincipalDoDia)
        assertEquals(jornada, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(120, ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 0))
        assertEquals(120, ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 240))
    }

    @Test
    fun `declaracao deve limitar abono a duracao real declarada`() {
        val ausencia = declaracao(
            duracaoDeclaracaoMinutos = 60,
            duracaoAbonoMinutos = 120
        )

        assertEquals(
            "Abono não pode ser maior que a duração real da declaração.",
            60,
            ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 0)
        )
    }

    @Test
    fun `abono deve manter exatamente o mesmo comportamento da declaracao`() {
        val ausencia = Ausencia(
            empregoId = empregoId,
            tipo = TipoAusencia.Abono,
            dataInicio = data,
            dataFim = data,
            horaInicio = LocalTime.of(10, 0),
            duracaoDeclaracaoMinutos = 120,
            duracaoAbonoMinutos = 120
        )

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_NORMAL_ABONO_PARCIAL,
            regra.comportamento
        )
        assertTrue(regra.abonaParcial)
        assertTrue(ausencia.documentoObrigatorio)
        assertTrue(ausencia.permiteNovoRegistroPonto)
        assertFalse(ausencia.entraComoTipoPrincipalDoDia)
        assertEquals(jornada, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(120, ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 0))
        assertEquals(120, ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 240))
        assertEquals(
            "Abono deve manter o mesmo comportamento da declaração, limitado apenas à duração real informada.",
            120,
            ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 450)
        )
    }

    @Test
    fun `declaracao deve manter abono mesmo quando ultrapassa a jornada`() {
        val ausencia = declaracao(
            duracaoDeclaracaoMinutos = 120,
            duracaoAbonoMinutos = 120
        )

        assertEquals(
            "Declaração deve abonar o período configurado, limitado apenas à duração real declarada; o excedente da jornada vira saldo positivo.",
            120,
            ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 450)
        )
    }

    @Test
    fun `declaracao sem duracao informada deve abonar zero`() {
        val ausencia = Ausencia(
            empregoId = empregoId,
            tipo = TipoAusencia.Declaracao,
            dataInicio = data,
            dataFim = data,
            horaInicio = LocalTime.of(10, 0),
            duracaoDeclaracaoMinutos = null,
            duracaoAbonoMinutos = null
        )

        assertEquals(0, ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 0))
    }

    @Test
    fun `falta justificada deve zerar jornada bloquear ponto e exigir documento`() {
        val ausencia = ausencia(TipoAusencia.Falta.Justificada)

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_ZERO_PONTO_BLOQUEADO,
            regra.comportamento
        )
        assertTrue(regra.jornadaZero)
        assertTrue(ausencia.documentoObrigatorio)
        assertFalse(ausencia.permiteNovoRegistroPonto)
        assertEquals(0, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(0, ausencia.calcularDebitoIntegralMinutos(jornada))
    }

    @Test
    fun `falta injustificada deve manter jornada normal e debitar integralmente`() {
        val ausencia = ausencia(TipoAusencia.Falta.Injustificada)

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_NORMAL_DEBITA_INTEGRAL,
            regra.comportamento
        )
        assertTrue(regra.debitaIntegral)
        assertFalse(ausencia.documentoObrigatorio)
        assertFalse(ausencia.permiteNovoRegistroPonto)
        assertEquals(jornada, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(-jornada, ausencia.calcularDebitoIntegralMinutos(jornada))
    }

    @Test
    fun `compensacao banco deve manter jornada normal e debitar integralmente`() {
        val ausencia = ausencia(TipoAusencia.CompensacaoBanco)

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_NORMAL_DEBITA_INTEGRAL,
            regra.comportamento
        )
        assertTrue(regra.debitaIntegral)
        assertFalse(ausencia.permiteNovoRegistroPonto)
        assertEquals(jornada, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(-jornada, ausencia.calcularDebitoIntegralMinutos(jornada))
    }

    @Test
    fun `treinamento deve manter jornada normal permitir ponto e neutralizar banco`() {
        val ausencia = ausencia(TipoAusencia.Treinamento)

        val regra = ausencia.regraNegocio

        assertEquals(
            ComportamentoAusencia.JORNADA_NORMAL_NEUTRALIZA_BANCO,
            regra.comportamento
        )
        assertFalse(regra.jornadaZero)
        assertTrue(regra.neutralizaBanco)
        assertTrue(ausencia.permiteNovoRegistroPonto)
        assertEquals(jornada, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(0, ausencia.calcularDebitoIntegralMinutos(jornada))
    }

    @Test
    fun `ferias sobrepostas a feriado devem manter jornada zerada sem gerar debito`() {
        val ausencia = ausencia(TipoAusencia.Ferias)

        val regra = ausencia.regraNegocio

        assertEquals(ComportamentoAusencia.JORNADA_ZERO_PONTO_BLOQUEADO, regra.comportamento)
        assertTrue(regra.jornadaZero)
        assertEquals(0, ausencia.calcularJornadaConsideradaMinutos(jornada))
        assertEquals(0, ausencia.calcularDebitoIntegralMinutos(jornada))
    }

    @Test
    fun `atestado em dia que ja tem ponto deve abonar restante da jornada`() {
        val ausencia = ausencia(TipoAusencia.Atestado)

        val regra = ausencia.regraNegocio

        assertEquals(ComportamentoAusencia.JORNADA_NORMAL_ABONA_RESTANTE, regra.comportamento)
        assertTrue(regra.abonaRestante)
        assertEquals(360, ausencia.calcularTempoAbonadoMinutos(jornada, minutosTrabalhados = 120))
    }

    @Test
    fun `falta injustificada em dia com jornada zerada nao deve gerar debito`() {
        val ausencia = ausencia(TipoAusencia.Falta.Injustificada)

        val regra = ausencia.regraNegocio

        assertEquals(ComportamentoAusencia.JORNADA_NORMAL_DEBITA_INTEGRAL, regra.comportamento)
        assertTrue(regra.debitaIntegral)
        assertEquals(0, ausencia.calcularDebitoIntegralMinutos(jornadaDoDiaMinutos = 0))
    }

    private fun ausencia(
        tipo: TipoAusencia,
        tipoFolga: TipoFolga? = null
    ): Ausencia {
        return Ausencia(
            empregoId = empregoId,
            tipo = tipo,
            tipoFolga = tipoFolga,
            dataInicio = data,
            dataFim = data
        )
    }

    private fun declaracao(
        duracaoDeclaracaoMinutos: Int,
        duracaoAbonoMinutos: Int
    ): Ausencia {
        return Ausencia.criarDeclaracao(
            empregoId = empregoId,
            data = data,
            horaInicio = LocalTime.of(10, 0),
            duracaoDeclaracaoMinutos = duracaoDeclaracaoMinutos,
            duracaoAbonoMinutos = duracaoAbonoMinutos,
            motivo = "Declaração"
        )
    }
}
