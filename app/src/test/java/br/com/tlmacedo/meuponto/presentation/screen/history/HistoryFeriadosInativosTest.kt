package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay
import java.time.YearMonth

/** Feriados desativados mostrados no fim da lista (Onda 1B, Task 11a). */
class HistoryFeriadosInativosTest {

    private fun feriado(id: Long, dia: MonthDay, ativo: Boolean) = Feriado(
        id = id,
        nome = "Feriado $id",
        tipo = TipoFeriado.NACIONAL,
        diaMes = dia,
        ativo = ativo
    )

    private fun estado(vararg feriados: Feriado) = HistoryUiState(
        janelaPedida = JanelaMeses(YearMonth.of(2026, 2), YearMonth.of(2026, 4)),
        todosFeriados = feriados.toList()
    )

    @Test
    fun `lista so os inativos dentro da janela, do mais recente ao mais antigo`() {
        val resultado = feriadosInativosNoPeriodo(
            estado(
                feriado(1, MonthDay.of(2, 10), ativo = false),
                feriado(2, MonthDay.of(4, 21), ativo = false),
                feriado(3, MonthDay.of(3, 5), ativo = true),
                feriado(4, MonthDay.of(9, 7), ativo = false)
            )
        )

        assertEquals(
            listOf(2L to LocalDate.of(2026, 4, 21), 1L to LocalDate.of(2026, 2, 10)),
            resultado.map { it.first.id to it.second }
        )
    }

    @Test
    fun `sem feriados inativos a lista e vazia`() {
        assertTrue(feriadosInativosNoPeriodo(estado(feriado(1, MonthDay.of(3, 5), ativo = true))).isEmpty())
    }

    @Test
    fun `feriado unico de outro ano nao entra`() {
        val unico = Feriado(
            id = 9,
            nome = "Ponte",
            tipo = TipoFeriado.PONTE,
            recorrencia = RecorrenciaFeriado.UNICO,
            dataEspecifica = LocalDate.of(2025, 3, 3),
            anoReferencia = 2025,
            ativo = false
        )

        assertTrue(feriadosInativosNoPeriodo(estado(unico)).isEmpty())
    }

    @Test
    fun `janela que cruza o ano considera os dois anos`() {
        val estado = HistoryUiState(
            janelaPedida = JanelaMeses(YearMonth.of(2025, 12), YearMonth.of(2026, 1)),
            todosFeriados = listOf(
                feriado(1, MonthDay.of(12, 25), ativo = false),
                feriado(2, MonthDay.of(1, 1), ativo = false)
            )
        )

        assertEquals(
            listOf(LocalDate.of(2026, 1, 1), LocalDate.of(2025, 12, 25)),
            feriadosInativosNoPeriodo(estado).map { it.second }
        )
    }

    private fun dia(d: LocalDate) = InfoDiaHistorico(resumoDia = ResumoDia(data = d))

    private fun inativo(id: Long, d: LocalDate) = feriado(id, MonthDay.from(d), ativo = false) to d

    @Test
    fun `mescla em ordem cronologica decrescente`() {
        val itens = mesclarListaComFeriadosInativos(
            dias = listOf(dia(LocalDate.of(2026, 4, 20)), dia(LocalDate.of(2026, 4, 10))),
            inativos = listOf(inativo(1, LocalDate.of(2026, 4, 21)), inativo(2, LocalDate.of(2026, 4, 15)))
        )

        assertEquals(
            listOf(
                LocalDate.of(2026, 4, 21), LocalDate.of(2026, 4, 20),
                LocalDate.of(2026, 4, 15), LocalDate.of(2026, 4, 10)
            ),
            itens.map { it.data }
        )
        assertTrue(itens[0] is ItemLista.FeriadoInativo && itens[1] is ItemLista.Dia)
    }

    @Test
    fun `empate de data coloca o dia antes do feriado inativo`() {
        val d = LocalDate.of(2026, 4, 21)
        val itens = mesclarListaComFeriadosInativos(listOf(dia(d)), listOf(inativo(1, d)))

        assertTrue(itens[0] is ItemLista.Dia)
        assertTrue(itens[1] is ItemLista.FeriadoInativo)
    }

    @Test
    fun `sem inativos devolve so dias`() {
        val itens = mesclarListaComFeriadosInativos(listOf(dia(LocalDate.of(2026, 4, 20))), emptyList())

        assertEquals(1, itens.size)
        assertTrue(itens.all { it is ItemLista.Dia })
    }

    @Test
    fun `chaves sao distintas entre dia e feriado da mesma data`() {
        val d = LocalDate.of(2026, 4, 21)
        val chaves = mesclarListaComFeriadosInativos(listOf(dia(d)), listOf(inativo(1, d))).map { it.chave }

        assertEquals(chaves.size, chaves.toSet().size)
    }

    @Test
    fun `indice de rolagem aponta para o dia correto com feriado inativo acima`() {
        val itens = mesclarListaComFeriadosInativos(
            dias = listOf(dia(LocalDate.of(2026, 4, 20)), dia(LocalDate.of(2026, 4, 10))),
            inativos = listOf(inativo(1, LocalDate.of(2026, 4, 25)), inativo(2, LocalDate.of(2026, 4, 15)))
        )

        val indice = indiceDaDataNaLista(itens, LocalDate.of(2026, 4, 10))

        assertEquals(LocalDate.of(2026, 4, 10), (itens[indice] as ItemLista.Dia).info.data)
        assertEquals(-1, indiceDaDataNaLista(itens, LocalDate.of(2026, 1, 1)))
    }

    @Test
    fun `ponta mais recente e o feriado inativo quando ele e mais novo que o ultimo dia`() {
        val itens = mesclarListaComFeriadosInativos(
            dias = listOf(dia(LocalDate.of(2026, 4, 20)), dia(LocalDate.of(2026, 4, 10))),
            inativos = listOf(inativo(1, LocalDate.of(2026, 4, 25)))
        )

        val (antiga, recente) = chavesDasPontasDaLista(itens)

        assertEquals(itens.first().chave, recente)
        assertEquals("feriado-inativo-1-2026-04-25", recente)
        assertEquals("2026-04-10", antiga)
    }

    @Test
    fun `ponta mais antiga e o feriado inativo quando ele e mais velho que o primeiro dia`() {
        val itens = mesclarListaComFeriadosInativos(
            dias = listOf(dia(LocalDate.of(2026, 4, 20))),
            inativos = listOf(inativo(2, LocalDate.of(2026, 4, 2)))
        )

        val (antiga, recente) = chavesDasPontasDaLista(itens)

        assertEquals("feriado-inativo-2-2026-04-02", antiga)
        assertEquals("2026-04-20", recente)
    }

    @Test
    fun `pontas sao os proprios dias quando nao ha feriado inativo e vazia da nulos`() {
        val itens = mesclarListaComFeriadosInativos(
            listOf(dia(LocalDate.of(2026, 4, 20)), dia(LocalDate.of(2026, 4, 10))),
            emptyList()
        )

        assertEquals("2026-04-10" to "2026-04-20", chavesDasPontasDaLista(itens).let { it.first to it.second })
        assertEquals(null to null, chavesDasPontasDaLista(emptyList()).let { it.first to it.second })
    }
}
