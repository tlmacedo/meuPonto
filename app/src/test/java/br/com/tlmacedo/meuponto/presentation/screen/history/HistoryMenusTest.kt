package br.com.tlmacedo.meuponto.presentation.screen.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Itens do menu (overflow) da barra superior do Histórico (Onda 1B, Task 11a). */
class HistoryMenusTest {

    private var alternou = false

    private fun acoes(
        visualizacaoCalendario: Boolean = false,
        listaForcada: Boolean = false,
        hasRegistros: Boolean = true,
        isExporting: Boolean = false
    ) = acoesMenuHistory(
        res = recursosHistorico,
        visualizacaoCalendario = visualizacaoCalendario,
        listaForcada = listaForcada,
        hasRegistros = hasRegistros,
        isExporting = isExporting,
        onToggleVisualizacao = { alternou = true },
        onIrParaHoje = {},
        onImportarFeriados = {},
        onExportar = {},
        onNavigateToGraficos = {}
    )

    @Test
    fun `sem registros o menu nao oferece Exportar CSV`() {
        val rotulos = acoes(hasRegistros = false).map { it.label }

        assertFalse("Exportar CSV" in rotulos)
        assertEquals(listOf("Ver Calendário", "Ir para hoje", "Importar feriados", "Gráficos"), rotulos)
    }

    @Test
    fun `com registros o menu oferece Exportar CSV habilitado`() {
        val exportar = acoes().first { it.label == "Exportar CSV" }

        assertTrue(exportar.enabled)
    }

    @Test
    fun `exportando desabilita Exportar CSV`() {
        val exportar = acoes(isExporting = true).first { it.label == "Exportar CSV" }

        assertFalse(exportar.enabled)
    }

    @Test
    fun `lista forcada mostra o item desabilitado e neutro e nao altera a preferencia`() {
        val primeiro = acoes(visualizacaoCalendario = true, listaForcada = true).first()

        assertEquals("Calendário indisponível nesta tela", primeiro.label)
        assertFalse(primeiro.enabled)
        primeiro.onClick()
        assertFalse(alternou)
    }

    @Test
    fun `lista forcada mantem os demais itens do menu`() {
        val rotulos = acoes(listaForcada = true).map { it.label }

        assertEquals(
            listOf("Calendário indisponível nesta tela", "Ir para hoje", "Importar feriados", "Exportar CSV", "Gráficos"),
            rotulos
        )
    }

    @Test
    fun `sem lista forcada o item alterna a visao e chama o callback`() {
        val calendario = acoes(visualizacaoCalendario = true).first()
        assertEquals("Ver Lista", calendario.label)
        calendario.onClick()
        assertTrue(alternou)
        assertEquals("Ver Calendário", acoes(visualizacaoCalendario = false).first().label)
    }

    private fun rotulosComLegenda(visualizacaoCalendario: Boolean, listaForcada: Boolean = false) =
        acoesMenuHistory(
            res = recursosHistorico,
            visualizacaoCalendario = visualizacaoCalendario,
            listaForcada = listaForcada,
            hasRegistros = true,
            isExporting = false,
            onToggleVisualizacao = {},
            onIrParaHoje = {},
            onImportarFeriados = {},
            onExportar = {},
            onNavigateToGraficos = {},
            onLegenda = {}
        ).map { it.label }

    @Test
    fun `legenda do calendario so aparece na visao de calendario`() {
        assertTrue("Legenda do calendário" in rotulosComLegenda(visualizacaoCalendario = true))
        // Na lista (ou com lista forçada) a legenda não se aplica.
        assertFalse("Legenda do calendário" in rotulosComLegenda(visualizacaoCalendario = false))
        assertFalse("Legenda do calendário" in rotulosComLegenda(visualizacaoCalendario = true, listaForcada = true))
    }

    @Test
    fun `historico de ciclos aparece no menu quando ha destino e dispara a navegacao`() {
        var abriu = false
        val itens = acoesMenuHistory(
            res = recursosHistorico,
            visualizacaoCalendario = false,
            listaForcada = false,
            hasRegistros = true,
            isExporting = false,
            onToggleVisualizacao = {},
            onIrParaHoje = {},
            onImportarFeriados = {},
            onExportar = {},
            onNavigateToGraficos = {},
            onHistoricoCiclos = { abriu = true }
        )

        itens.first { it.label == "Histórico de Ciclos" }.onClick()

        assertTrue(abriu)
        // Sem destino informado o item não existe (padrão dos demais testes).
        assertFalse("Histórico de Ciclos" in acoes().map { it.label })
    }
}
