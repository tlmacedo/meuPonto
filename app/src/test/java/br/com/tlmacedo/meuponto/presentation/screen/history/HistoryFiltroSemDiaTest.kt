package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.presentation.screen.history.captura.HistoricoFixtures
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

/** Decisão de oferecer a saída (Carregar mais / Limpar filtros) quando o filtro não casa dia algum da janela. */
class HistoryFiltroSemDiaTest {

    private val semResultado = HistoricoFixtures.listaFiltroSemResultado()

    @Test
    fun `lista com filtro ativo e nenhum dia casado na janela assentada oferece a saida`() {
        assertTrue(semResultado.registrosFiltrados.isEmpty())
        assertTrue(semResultado.podeVoltarMes)
        assertTrue(semResultado.filtroSemDiaNaJanela(semResultado.registrosFiltrados))
    }

    @Test
    fun `com resultado no filtro nao oferece a saida`() {
        val comResultado = HistoricoFixtures.listaFiltroEsgotado()
        assertFalse(comResultado.filtroSemDiaNaJanela(comResultado.registrosFiltrados))
    }

    @Test
    fun `sem filtro ativo nao oferece a saida`() {
        val semFiltro = semResultado.copy(filtrosAtivos = emptySet(), diasHistorico = emptyList())
        assertFalse(semFiltro.filtroSemDiaNaJanela(semFiltro.registrosFiltrados))
    }

    @Test
    fun `carga em voo ou carregando inicial nao oferece a saida`() {
        val emVoo = semResultado.copy(janelaPedida = semResultado.janelaPedida.copy(maisAntigo = YearMonth.of(2026, 9)))
        assertTrue(emVoo.carregandoJanela)
        assertFalse(emVoo.filtroSemDiaNaJanela(emVoo.registrosFiltrados))
        val carregando = semResultado.copy(isLoading = true)
        assertFalse(carregando.filtroSemDiaNaJanela(carregando.registrosFiltrados))
    }

    @Test
    fun `no calendario nao oferece a saida`() {
        val calendario = semResultado.copy(visualizacaoCalendario = true)
        assertFalse(calendario.filtroSemDiaNaJanela(calendario.registrosFiltrados))
    }

    @Test
    fun `com falha de carga pendente nao diz que o filtro nao tem dia`() {
        val comErro = semResultado.copy(erroCarga = "falhou")
        assertFalse(comErro.filtroSemDiaNaJanela(comErro.registrosFiltrados))
    }
}
