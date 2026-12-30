package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.jornada.TextoJornada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VersaoJornadaTest {

    @Test
    fun `contemData deve respeitar inicio e fim inclusive`() {
        val versao = criarVersao(
            dataInicio = LocalDate.of(2026, 1, 10),
            dataFim = LocalDate.of(2026, 2, 10)
        )

        assertFalse(versao.contemData(LocalDate.of(2026, 1, 9)))
        assertTrue(versao.contemData(LocalDate.of(2026, 1, 10)))
        assertTrue(versao.contemData(LocalDate.of(2026, 2, 10)))
        assertFalse(versao.contemData(LocalDate.of(2026, 2, 11)))
    }

    @Test
    fun `textoPeriodo deve diferenciar versao encerrada e aberta`() {
        // A frase em português ("… até …", "… em diante") é conferida em TextosJornadaFidelidadeTest.
        assertEquals(
            TextoJornada.PERIODO_COM_FIM.texto("10/01/2026", "10/02/2026"),
            criarVersao(
                dataInicio = LocalDate.of(2026, 1, 10),
                dataFim = LocalDate.of(2026, 2, 10)
            ).textoPeriodo
        )

        assertEquals(
            TextoJornada.PERIODO_EM_DIANTE.texto("10/01/2026"),
            criarVersao(dataInicio = LocalDate.of(2026, 1, 10)).textoPeriodo
        )
    }

    @Test
    fun `textoTitulo leva o numero e, quando ha, a descricao`() {
        assertEquals(TextoJornada.TITULO.texto(1), criarVersao().copy(numeroVersao = 1, descricao = null).textoTitulo)
        assertEquals(
            TextoJornada.TITULO_COM_DESCRICAO.texto(2, "Configuração inicial"),
            criarVersao().copy(numeroVersao = 2, descricao = "Configuração inicial").textoTitulo
        )
    }

    @Test
    fun `temBancoHoras deve exigir flag habilitada e algum periodo configurado`() {
        assertFalse(criarVersao(bancoHorasHabilitado = false, periodoBancoDias = 30).temBancoHoras)
        assertFalse(criarVersao(bancoHorasHabilitado = true).temBancoHoras)
        assertTrue(criarVersao(bancoHorasHabilitado = true, periodoBancoDias = 30).temBancoHoras)
    }

    @Test
    fun `calcular datas de ciclo deve retornar nulo quando banco nao configurado`() {
        val versao = criarVersao(
            bancoHorasHabilitado = true,
            dataInicioCicloBancoAtual = LocalDate.of(2026, 1, 1)
        )

        assertNull(versao.calcularDataFimCicloAtual())
        assertNull(versao.calcularDataInicioProximoCiclo())
        assertFalse(versao.dataEstaNoCicloAtual(LocalDate.of(2026, 1, 1)))
    }

    @Test
    fun `calcular datas de ciclo mensal deve incluir ultimo dia antes do proximo ciclo`() {
        val versao = criarVersao(
            bancoHorasHabilitado = true,
            periodoBancoMeses = 1,
            dataInicioCicloBancoAtual = LocalDate.of(2026, 1, 16)
        )

        assertEquals(LocalDate.of(2026, 2, 15), versao.calcularDataFimCicloAtual())
        assertEquals(LocalDate.of(2026, 2, 16), versao.calcularDataInicioProximoCiclo())
        assertTrue(versao.dataEstaNoCicloAtual(LocalDate.of(2026, 1, 16)))
        assertTrue(versao.dataEstaNoCicloAtual(LocalDate.of(2026, 2, 15)))
        assertFalse(versao.dataEstaNoCicloAtual(LocalDate.of(2026, 2, 16)))
    }

    @Test
    fun `calcularPeriodoRH deve limitar dia de fechamento e atravessar meses`() {
        val versao = criarVersao(diaInicioFechamentoRH = 31)

        assertEquals(
            LocalDate.of(2026, 4, 28) to LocalDate.of(2026, 5, 27),
            versao.calcularPeriodoRH(LocalDate.of(2026, 5, 10))
        )
        assertEquals(
            LocalDate.of(2026, 5, 28) to LocalDate.of(2026, 6, 27),
            versao.calcularPeriodoRH(LocalDate.of(2026, 5, 28))
        )
    }

    @Test
    fun `formatacoes de carga horaria devem considerar acrescimo de ponte`() {
        val versao = criarVersao(
            cargaHorariaDiariaMinutos = 480,
            acrescimoMinutosDiasPontes = 12,
            cargaHorariaSemanalMinutos = 2460
        )

        assertEquals(492, versao.cargaHorariaEfetivaDiariaMinutos)
        assertEquals("08:00", versao.cargaHorariaDiariaFormatada)
        assertEquals("08:12", versao.cargaHorariaEfetivaDiariaFormatada)
        assertEquals("41:00", versao.cargaHorariaSemanalFormatada)
        assertEquals("12min", versao.intervaloDescansoFormatado)
    }

    private fun criarVersao(
        dataInicio: LocalDate = LocalDate.of(2026, 1, 1),
        dataFim: LocalDate? = null,
        bancoHorasHabilitado: Boolean = false,
        periodoBancoDias: Int = 0,
        periodoBancoSemanas: Int = 0,
        periodoBancoMeses: Int = 0,
        periodoBancoAnos: Int = 0,
        dataInicioCicloBancoAtual: LocalDate? = null,
        diaInicioFechamentoRH: Int = 1,
        cargaHorariaDiariaMinutos: Int = 480,
        acrescimoMinutosDiasPontes: Int = 12,
        cargaHorariaSemanalMinutos: Int = 2460
    ): VersaoJornada = VersaoJornada(
        empregoId = 1L,
        dataInicio = dataInicio,
        dataFim = dataFim,
        bancoHorasHabilitado = bancoHorasHabilitado,
        periodoBancoDias = periodoBancoDias,
        periodoBancoSemanas = periodoBancoSemanas,
        periodoBancoMeses = periodoBancoMeses,
        periodoBancoAnos = periodoBancoAnos,
        dataInicioCicloBancoAtual = dataInicioCicloBancoAtual,
        diaInicioFechamentoRH = diaInicioFechamentoRH,
        cargaHorariaDiariaMinutos = cargaHorariaDiariaMinutos,
        acrescimoMinutosDiasPontes = acrescimoMinutosDiasPontes,
        cargaHorariaSemanalMinutos = cargaHorariaSemanalMinutos,
        intervaloMinimoDescansoMinutos = acrescimoMinutosDiasPontes
    )
}
