package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

/**
 * Testes dos textos da listagem de chamados.
 *
 * Protege o CHM-20260524-330F9640 contra regressões de UI, principalmente
 * pluralização inadequada em contadores, mensagens dos filtros ativos e resumo
 * compacto exibido ao lado do botão do modal de filtros.
 */
class ChamadoListTextFormattersTest {

    @Test
    fun formatarResumoChamados_deveUsarPluralQuandoTotalForZeroOuMaiorQueUm() {
        assertThat(formatarResumoChamados(totalFiltrado = 0, total = 15))
            .isEqualTo("0 de 15 chamados")

        assertThat(formatarResumoChamados(totalFiltrado = 2, total = 15))
            .isEqualTo("2 de 15 chamados")
    }

    @Test
    fun formatarResumoChamados_deveUsarSingularQuandoTotalForUm() {
        assertThat(formatarResumoChamados(totalFiltrado = 1, total = 1))
            .isEqualTo("1 de 1 chamado")
    }

    @Test
    fun formatarMensagemFiltrosAtivos_deveUsarPluralParaChamadosOcultos() {
        val resultado = formatarMensagemFiltrosAtivos(total = 15, totalFiltrado = 0)

        assertThat(resultado)
            .isEqualTo("15 chamados ocultos pelos filtros aplicados.")
    }

    @Test
    fun formatarMensagemFiltrosAtivos_deveUsarSingularParaUmChamadoOculto() {
        val resultado = formatarMensagemFiltrosAtivos(total = 2, totalFiltrado = 1)

        assertThat(resultado)
            .isEqualTo("1 chamado oculto pelos filtros aplicados.")
    }

    @Test
    fun formatarMensagemFiltrosAtivos_deveInformarQuandoNenhumChamadoFoiOcultado() {
        val resultado = formatarMensagemFiltrosAtivos(total = 5, totalFiltrado = 5)

        assertThat(resultado)
            .isEqualTo("Filtros aplicados. Todos os chamados continuam visíveis.")
    }

    @Test
    fun formatarMensagemFiltrosAtivos_naoDeveGerarQuantidadeNegativa() {
        val resultado = formatarMensagemFiltrosAtivos(total = 3, totalFiltrado = 5)

        assertThat(resultado)
            .isEqualTo("Filtros aplicados. Todos os chamados continuam visíveis.")
    }

    @Test
    fun formatarResumoFiltrosChamado_deveInformarSemFiltrosAtivos() {
        val resultado = formatarResumoFiltrosChamado(ChamadoListFiltros())

        assertThat(resultado).isEqualTo("Sem filtros ativos")
    }

    @Test
    fun formatarResumoFiltrosChamado_deveExibirStatusComoResumo() {
        val resultado = formatarResumoFiltrosChamado(
            ChamadoListFiltros(status = setOf(ChamadoStatusFiltro.FECHADOS))
        )

        assertThat(resultado).isEqualTo("Fechados")
    }

    @Test
    fun formatarResumoFiltrosChamado_deveCombinarFiltrosAtivos() {
        val resultado = formatarResumoFiltrosChamado(
            ChamadoListFiltros(
                status = setOf(ChamadoStatusFiltro.AGUARDANDO_VERSAO),
                periodo = ChamadoPeriodoFiltro.ULTIMOS_30_DIAS,
                categorias = setOf(CategoriaChamado.BUG),
                prioridades = setOf(PrioridadeChamado.ALTA)
            )
        )

        // Usa os labels reais dos enums para proteger a regra do resumo sem
        // acoplar o teste a uma tradução específica que possa mudar no domínio.
        val esperado = listOf(
            ChamadoStatusFiltro.AGUARDANDO_VERSAO.label,
            ChamadoPeriodoFiltro.ULTIMOS_30_DIAS.label,
            CategoriaChamado.BUG.label,
            PrioridadeChamado.ALTA.label
        ).joinToString(separator = " • ")

        assertThat(resultado).isEqualTo(esperado)
    }

    @Test
    fun formatarResumoFiltrosChamado_deveExibirPeriodoPersonalizadoComDatas() {
        val resultado = formatarResumoFiltrosChamado(
            ChamadoListFiltros(
                periodo = ChamadoPeriodoFiltro.PERSONALIZADO,
                dataInicial = LocalDate.of(2026, 5, 1),
                dataFinal = LocalDate.of(2026, 5, 24)
            )
        )

        assertThat(resultado)
            .isEqualTo("01/05/2026–24/05/2026")
    }
}
