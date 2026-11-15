package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.usecase.banco.periodoDoCicloBanco
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.LocalDate

/** C-22: período (mês de RH ou ciclo do banco) de QUALQUER dia no modo em uso, para marcar início e fim de cada um. */
class HistoryPeriodoDoDiaNoModoTest {

    private fun d(m: Int, dia: Int, ano: Int = 2026) = LocalDate.of(ano, m, dia)

    private val versaoCiclo = VersaoJornada(
        id = 1L,
        empregoId = 1L,
        dataInicio = d(1, 1),
        bancoHorasHabilitado = true,
        periodoBancoSemanas = 3,
        dataInicioCicloBancoAtual = d(10, 5)
    )

    @Test
    fun `mes de RH usa o dia de fechamento do emprego em qualquer dia`() {
        val estado = HistoryUiState(diaInicioFechamento = 11)
        val memo = MemoPeriodosDoModo()
        assertEquals(PeriodoHistorico(d(11, 11), d(12, 10), 11), estado.periodoDoDiaNoModo(d(12, 10), memo))
        assertEquals(PeriodoHistorico(d(12, 11), d(1, 10, 2027), 11), estado.periodoDoDiaNoModo(d(12, 11), memo))
    }

    @Test
    fun `ciclo do banco devolve o ciclo que contem o dia`() {
        val estado = HistoryUiState(resumoPorCiclo = true, bancoHorasHabilitado = true, versaoCiclo = versaoCiclo)
        val memo = MemoPeriodosDoModo()
        val atual = estado.periodoDoDiaNoModo(d(10, 12), memo)
        assertEquals(d(10, 5), atual.dataInicio)
        assertEquals(d(10, 25), atual.dataFim)
        assertEquals(true, atual.ehCiclo)
        // Outro ciclo (o seguinte): começa no dia seguinte ao fim do atual.
        val seguinte = estado.periodoDoDiaNoModo(d(10, 26), memo)
        assertEquals(d(10, 26), seguinte.dataInicio)
    }

    @Test
    fun `preferencia de ciclo sem banco habilitado cai no mes de RH`() {
        val estado = HistoryUiState(resumoPorCiclo = true, bancoHorasHabilitado = false, versaoCiclo = versaoCiclo, diaInicioFechamento = 1)
        val periodo = estado.periodoDoDiaNoModo(d(10, 12), MemoPeriodosDoModo())
        assertEquals(false, periodo.ehCiclo)
        assertEquals(PeriodoHistorico(d(10, 1), d(10, 31), 1), periodo)
    }

    @Test
    fun `memo guarda varios ciclos e nao recalcula ao voltar a um ciclo anterior`() {
        var chamadas = 0
        val memo = MemoPeriodosDoModo { dia, versao ->
            chamadas++
            periodoDoCicloBanco(dia, versao)
        }
        val primeiro = memo.obter(d(10, 12), versaoCiclo)
        memo.obter(d(10, 28), versaoCiclo) // outro ciclo
        val voltou = memo.obter(d(10, 10), versaoCiclo) // volta ao primeiro
        assertEquals(2, chamadas)
        assertSame(primeiro, voltou)
    }
}
