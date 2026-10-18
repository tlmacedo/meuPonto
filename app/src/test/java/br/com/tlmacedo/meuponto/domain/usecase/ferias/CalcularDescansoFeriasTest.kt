package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso.BANCO_DE_HORAS
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso.FALTA_JUSTIFICADA
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso.FERIADO
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso.FERIAS
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso.FIM_DE_SEMANA
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso.FOLGA
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class CalcularDescansoFeriasTest {

    private fun d(a: Int, m: Int, dia: Int) = LocalDate.of(a, m, dia)

    /** Sábado e domingo sem expediente, mais as datas indicadas; o resto é dia de trabalho. */
    private fun jornada(vararg extras: Pair<LocalDate, TipoDiaDescanso>): (LocalDate) -> TipoDiaDescanso? {
        val mapa = extras.toMap()
        return { data ->
            mapa[data] ?: if (data.dayOfWeek == DayOfWeek.SATURDAY || data.dayOfWeek == DayOfWeek.SUNDAY) FIM_DE_SEMANA else null
        }
    }

    private fun calcular(ini: LocalDate, fim: LocalDate, f: (LocalDate) -> TipoDiaDescanso?) =
        CalcularDescansoFerias.calcular(ini, fim, f)

    @Test fun `exemplo do usuario - 5 dias de ferias, fim de semana antes, fim de semana depois, ponte e feriado`() {
        // Férias seg 2026-03-02 a sex 2026-03-06; depois: sáb 07, dom 08, seg 09 (ponte), ter 10 (feriado)
        val r = calcular(
            d(2026, 3, 2), d(2026, 3, 6),
            jornada(d(2026, 3, 9) to FERIADO, d(2026, 3, 10) to FERIADO)
        )
        assertThat(r.diasFerias).isEqualTo(5)
        assertThat(r.antes).isEqualTo(2)
        assertThat(r.depois).isEqualTo(4)
        assertThat(r.total).isEqualTo(11)
        assertThat(r.ganho).isEqualTo(6)
    }

    @Test fun `monta a lista de dias em ordem com o tipo de cada um`() {
        val r = calcular(d(2026, 3, 2), d(2026, 3, 6), jornada())
        assertThat(r.dias.map { it.data }).containsExactly(
            d(2026, 2, 28), d(2026, 3, 1), d(2026, 3, 2), d(2026, 3, 3), d(2026, 3, 4),
            d(2026, 3, 5), d(2026, 3, 6), d(2026, 3, 7), d(2026, 3, 8)
        ).inOrder()
        assertThat(r.dias.map { it.tipo }).containsExactly(
            FIM_DE_SEMANA, FIM_DE_SEMANA, FERIAS, FERIAS, FERIAS, FERIAS, FERIAS, FIM_DE_SEMANA, FIM_DE_SEMANA
        ).inOrder()
        assertThat(r.inicio).isEqualTo(d(2026, 3, 2))
        assertThat(r.fim).isEqualTo(d(2026, 3, 6))
    }

    @Test fun `vizinhos todos dias de trabalho dao ganho zero`() {
        // quarta a quinta, sem fim de semana colado
        val r = calcular(d(2026, 3, 4), d(2026, 3, 5), jornada())
        assertThat(r.antes).isEqualTo(0)
        assertThat(r.depois).isEqualTo(0)
        assertThat(r.ganho).isEqualTo(0)
        assertThat(r.total).isEqualTo(2)
    }

    @Test fun `falta injustificada nao conta e interrompe a sequencia`() {
        // a jornada devolve null para a falta injustificada (dia de trabalho): interrompe, mesmo com fim de semana atrás
        val r = calcular(d(2026, 4, 22), d(2026, 4, 29), jornada(d(2026, 4, 30) to FALTA_JUSTIFICADA, d(2026, 5, 1) to FERIADO))
        assertThat(r.antes).isEqualTo(0)
        assertThat(r.depois).isEqualTo(4)
    }

    @Test fun `atestado de dia inteiro conta e nao interrompe`() {
        val r = calcular(d(2026, 3, 9), d(2026, 3, 13), jornada(d(2026, 3, 6) to FALTA_JUSTIFICADA))
        // sex 06 (atestado) + sáb 07 + dom 08
        assertThat(r.antes).isEqualTo(3)
    }

    @Test fun `sequencia atravessa a virada do ano`() {
        // férias 2026-12-28 (seg) a 2027-01-01 (sex); depois sáb 02 e dom 03; antes 26 e 27
        val r = calcular(d(2026, 12, 28), d(2027, 1, 1), jornada(d(2027, 1, 1) to FERIAS))
        assertThat(r.diasFerias).isEqualTo(5)
        assertThat(r.antes).isEqualTo(2)
        assertThat(r.depois).isEqualTo(2)
        assertThat(r.dias.first().data).isEqualTo(d(2026, 12, 26))
        assertThat(r.dias.last().data).isEqualTo(d(2027, 1, 3))
    }

    @Test fun `ferias vizinhas emendam a sequencia`() {
        // outra férias de seg 09 a sex 13/03 vira "dia sem trabalho" do tipo férias para a primeira
        val colada = calcular(d(2026, 3, 2), d(2026, 3, 6), jornada(*((9..13).associate { d(2026, 3, it) to FERIAS }.toList().toTypedArray())))
        // sáb, dom + seg a sex de férias + sáb 14 + dom 15
        assertThat(colada.depois).isEqualTo(9)
        assertThat(colada.dias.count { it.tipo == FERIAS }).isEqualTo(10)
    }

    @Test fun `limite de 60 dias por lado`() {
        val r = calcular(d(2026, 6, 10), d(2026, 6, 12)) { FIM_DE_SEMANA }
        assertThat(r.antes).isEqualTo(60)
        assertThat(r.depois).isEqualTo(60)
        assertThat(r.total).isEqualTo(123)
        assertThat(CalcularDescansoFerias.LIMITE_DIAS_POR_LADO).isEqualTo(60)
    }

    @Test fun `um dia de ferias no meio da semana`() {
        val r = calcular(d(2026, 3, 4), d(2026, 3, 4), jornada())
        assertThat(r.diasFerias).isEqualTo(1)
    }

    // ---- Dados reais do usuário (jornada seg-sex), ciclo 4 ----

    private val real = jornada(
        d(2026, 2, 6) to BANCO_DE_HORAS,
        d(2026, 2, 16) to FERIADO, d(2026, 2, 17) to FERIADO, d(2026, 2, 18) to FERIADO,
        d(2026, 4, 20) to FERIADO, d(2026, 4, 30) to FALTA_JUSTIFICADA, d(2026, 5, 1) to FERIADO,
        d(2026, 7, 6) to BANCO_DE_HORAS, d(2026, 7, 7) to BANCO_DE_HORAS
        // 21/04 falta injustificada = dia de trabalho (null)
    )

    private val feriasA = calcular(d(2026, 2, 9), d(2026, 2, 13), real)
    private val feriasB = calcular(d(2026, 4, 22), d(2026, 4, 29), real)
    private val feriasC = calcular(d(2026, 7, 8), d(2026, 7, 24), real)

    @Test fun `real - fevereiro`() {
        assertThat(feriasA.diasFerias).isEqualTo(5)
        assertThat(feriasA.antes).isEqualTo(3) // sex 06 (banco) + sáb 07 + dom 08
        assertThat(feriasA.depois).isEqualTo(5) // sáb 14, dom 15, 16, 17, 18
        assertThat(feriasA.total).isEqualTo(13)
        assertThat(feriasA.ganho).isEqualTo(8)
    }

    @Test fun `real - abril`() {
        assertThat(feriasB.diasFerias).isEqualTo(8)
        assertThat(feriasB.antes).isEqualTo(0) // 21/04 falta injustificada quebra
        assertThat(feriasB.depois).isEqualTo(4) // 30 falta justificada, 01 feriado, 02 e 03
        assertThat(feriasB.total).isEqualTo(12)
        assertThat(feriasB.ganho).isEqualTo(4)
    }

    @Test fun `real - julho`() {
        assertThat(feriasC.diasFerias).isEqualTo(17)
        assertThat(feriasC.antes).isEqualTo(4) // 04, 05 e banco 06, 07
        assertThat(feriasC.depois).isEqualTo(2)
        assertThat(feriasC.total).isEqualTo(23)
        assertThat(feriasC.ganho).isEqualTo(6)
    }

    @Test fun `real - totais do ciclo 4`() {
        val ciclo = CalcularDescansoFerias.doCiclo(listOf(feriasA, feriasB, feriasC))
        assertThat(ciclo.diasFerias).isEqualTo(30)
        assertThat(ciclo.ganho).isEqualTo(18)
        assertThat(ciclo.total).isEqualTo(48)
    }

    @Test fun `real - ferias sem ciclo em setembro de 2025 teria total 9 e ganho 4 mas nao entra no ciclo`() {
        val solta = calcular(d(2025, 9, 22), d(2025, 9, 26), real)
        assertThat(solta.total).isEqualTo(9)
        assertThat(solta.ganho).isEqualTo(4)
        val ciclo = CalcularDescansoFerias.doCiclo(listOf(feriasA, feriasB, feriasC))
        assertThat(ciclo.total).isEqualTo(48)
    }

    // ---- Agregação do ciclo ----

    @Test fun `duas ferias que dividem o mesmo fim de semana contam cada dia uma vez`() {
        // A: seg 02 a sex 06 ; B: seg 09 a sex 13 -> fim de semana 07-08 compartilhado
        val a = calcular(d(2026, 3, 2), d(2026, 3, 6), jornada())
        val b = calcular(d(2026, 3, 9), d(2026, 3, 13), jornada())
        // A e B são quase coladas pelo fim de semana: cada uma enxerga 07-08
        assertThat(a.total).isEqualTo(9)
        assertThat(b.total).isEqualTo(9)
        val ciclo = DescansoDoCiclo(listOf(a, b))
        // união: 28/02 a 15/03 = 16 dias (a soma ingênua daria 18)
        assertThat(ciclo.diasFerias).isEqualTo(10)
        assertThat(ciclo.total).isEqualTo(16)
        assertThat(ciclo.ganho).isEqualTo(6)
    }

    @Test fun `ferias coladas contam os dias do vizinho uma vez no ciclo`() {
        val a = calcular(d(2026, 3, 2), d(2026, 3, 6), jornada(*((9..13).associate { d(2026, 3, it) to FERIAS }.toList().toTypedArray())))
        val b = calcular(d(2026, 3, 9), d(2026, 3, 13), jornada(*((2..6).associate { d(2026, 3, it) to FERIAS }.toList().toTypedArray())))
        val ciclo = DescansoDoCiclo(listOf(a, b))
        assertThat(ciclo.diasFerias).isEqualTo(10)
        assertThat(ciclo.total).isEqualTo(16)
        assertThat(ciclo.ganho).isEqualTo(6)
    }

    @Test fun `ferias sobrepostas (dado inconsistente) nao contam dias em dobro nem geram ganho negativo`() {
        val a = calcular(d(2026, 3, 2), d(2026, 3, 6), jornada())
        val b = calcular(d(2026, 3, 4), d(2026, 3, 8), jornada())
        val ciclo = DescansoDoCiclo(listOf(a, b))
        // 02..08 = 7 dias de férias distintos (a soma ingênua daria 10)
        assertThat(ciclo.diasFerias).isEqualTo(7)
        assertThat(ciclo.ganho).isAtLeast(0)
        assertThat(ciclo.total).isEqualTo(ciclo.diasFerias + ciclo.ganho)
        // idênticas: nunca negativo
        val iguais = DescansoDoCiclo(listOf(a, a.copy(ausenciaId = 2)))
        assertThat(iguais.diasFerias).isEqualTo(5)
        assertThat(iguais.ganho).isEqualTo(4)
    }

    @Test fun `ciclo sem ferias tem tudo zerado`() {
        val ciclo = DescansoDoCiclo(emptyList())
        assertThat(ciclo.total).isEqualTo(0)
        assertThat(ciclo.ganho).isEqualTo(0)
        assertThat(ciclo.diasFerias).isEqualTo(0)
    }

    @Test fun `tipos presentes seguem a ordem da legenda e ignoram os ausentes`() {
        val ciclo = CalcularDescansoFerias.doCiclo(listOf(feriasA, feriasB))
        assertThat(ciclo.tiposPresentes).containsExactly(FERIAS, FIM_DE_SEMANA, FERIADO, BANCO_DE_HORAS, FALTA_JUSTIFICADA).inOrder()
    }

}
