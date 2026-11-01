package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class GerarEspelhoPontoPdfMotivoDiaTest {

    // Segunda-feira passada e fixa.
    private val data = LocalDate.of(2026, 8, 3)

    private fun dia(cargaMinutos: Int) = ResumoDiaCompleto(
        data = data,
        resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = cargaMinutos),
        horarioDiaSemana = HorarioDiaSemana(
            empregoId = 1L,
            diaSemana = DiaSemana.SEGUNDA,
            cargaHorariaMinutos = cargaMinutos
        )
    )

    @Test
    fun `dia util passado sem registro mostra Sem registro`() {
        assertThat(motivoDiaEspelho(dia(480))).isEqualTo("Sem registro")
    }

    @Test
    fun `dia sem jornada prevista continua como folga semanal`() {
        assertThat(motivoDiaEspelho(dia(0))).isEqualTo("FOLGA SEMANAL")
    }
}
