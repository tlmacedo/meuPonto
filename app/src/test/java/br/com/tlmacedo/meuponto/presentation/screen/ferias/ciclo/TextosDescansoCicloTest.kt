package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CalcularDescansoFerias
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class TextosDescansoCicloTest {
    private fun d(a: Int, m: Int, dia: Int) = LocalDate.of(a, m, dia)

    private fun fimDeSemana(data: LocalDate) =
        if (data.dayOfWeek == DayOfWeek.SATURDAY || data.dayOfWeek == DayOfWeek.SUNDAY) TipoDiaDescanso.FIM_DE_SEMANA else null

    // 08/07 a 24/07/2026: antes 04-07 (fim de semana + 06 e 07 como banco), depois 25 e 26
    private val julho = CalcularDescansoFerias.calcular(d(2026, 7, 8), d(2026, 7, 24)) {
        when {
            it == d(2026, 7, 6) || it == d(2026, 7, 7) -> TipoDiaDescanso.BANCO_DE_HORAS
            else -> fimDeSemana(it)
        }
    }

    @Test fun `linha da ferias segue o formato escolhido`() {
        assertThat(TextosDescansoCiclo.linhaFerias(julho))
            .isEqualTo("08/07 a 24/07/2026 · 17 de férias · ganho 6 · descanso 23")
    }

    @Test fun `linha da ferias futura ganha previsto`() {
        assertThat(TextosDescansoCiclo.linhaFerias(julho.copy(previsto = true)))
            .isEqualTo("08/07 a 24/07/2026 · 17 de férias · ganho 6 · descanso 23 · previsto")
    }

    @Test fun `periodo que vira o ano mostra o ano nas duas datas`() {
        assertThat(TextosDescansoCiclo.periodo(d(2026, 12, 28), d(2027, 1, 5))).isEqualTo("28/12/2026 a 05/01/2027")
    }

    @Test fun `antes e depois`() {
        assertThat(TextosDescansoCiclo.antesDepois(julho)).isEqualTo("antes 4 · depois 2")
    }

    @Test fun `resumo do ciclo`() {
        val ciclo = DescansoDoCiclo(listOf(julho))
        assertThat(TextosDescansoCiclo.resumoCiclo(ciclo)).isEqualTo("Descanso no ciclo: ganho 6 · total 23")
    }

    @Test fun `descricao para leitor de tela resume a linha sem depender de cor`() {
        val texto = TextosDescansoCiclo.descricaoLinha(julho.copy(previsto = true))
        assertThat(texto).isEqualTo(
            "Férias de 08/07 a 24/07/2026, previstas. 17 dias de férias, ganho de 6 dias de descanso, " +
                "23 dias de descanso no total. 4 dias antes e 2 depois. Toque para abrir."
        )
    }

    @Test fun `descricao no singular`() {
        val um = CalcularDescansoFerias.calcular(d(2026, 3, 4), d(2026, 3, 4)) { null }
        assertThat(TextosDescansoCiclo.descricaoLinha(um)).isEqualTo(
            "Férias de 04/03 a 04/03/2026. 1 dia de férias, ganho de 0 dias de descanso, " +
                "1 dia de descanso no total. 0 dias antes e 0 depois. Toque para abrir."
        )
    }

    @Test fun `rotulos da legenda`() {
        assertThat(TipoDiaDescanso.entries.map { TextosDescansoCiclo.rotulo(it) }).containsExactly(
            "Férias", "Fim de semana / sem expediente", "Feriado / ponte", "Banco de horas",
            "Folga / day off", "Falta justificada / atestado"
        ).inOrder()
    }

    @Test fun `periodos aquisitivo e concessivo`() {
        val c = CicloFerias(
            id = 4, empregoId = 1, numero = 4, inicioAquisitivo = d(2024, 11, 10),
            fimAquisitivo = d(2025, 11, 9), fimConcessivo = d(2026, 11, 9)
        )
        assertThat(TextosDescansoCiclo.aquisitivo(c)).isEqualTo("10/11/2024 a 09/11/2025")
        assertThat(TextosDescansoCiclo.concessivo(c)).isEqualTo("10/11/2025 a 09/11/2026")
    }

    @Test fun `texto de indisponivel`() {
        assertThat(TextosDescansoCiclo.INDISPONIVEL).isEqualTo("Descanso indisponível no momento.")
    }
}
