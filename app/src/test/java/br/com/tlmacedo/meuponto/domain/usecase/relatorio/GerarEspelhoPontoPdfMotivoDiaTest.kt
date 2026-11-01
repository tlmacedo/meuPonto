package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class GerarEspelhoPontoPdfMotivoDiaTest {

    // Segunda-feira passada e fixa.
    private val data = LocalDate.of(2026, 8, 3)

    private fun dia(
        cargaMinutos: Int,
        pontos: List<Ponto> = emptyList(),
        ausencias: List<Ausencia> = emptyList(),
        feriado: Feriado? = null,
        tipoAusencia: TipoAusencia? = null
    ) = ResumoDiaCompleto(
        data = data,
        resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = cargaMinutos),
        pontos = pontos,
        ausencias = ausencias,
        feriado = feriado,
        tipoAusencia = tipoAusencia,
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

    @Test
    fun `dia util com ponto nao mostra Sem registro`() {
        val ponto = Ponto(
            empregoId = 1L,
            dataHora = LocalDateTime.of(2026, 8, 3, 8, 0),
            horaConsiderada = LocalTime.of(8, 0)
        )

        assertThat(motivoDiaEspelho(dia(480, pontos = listOf(ponto)))).isNull()
    }

    @Test
    fun `feriado mostra selo de feriado e nao Sem registro`() {
        val feriado = Feriado(nome = "Dia de Teste", tipo = TipoFeriado.NACIONAL)

        assertThat(motivoDiaEspelho(dia(480, feriado = feriado)))
            .isEqualTo("FERIADO Dia de Teste")
    }

    @Test
    fun `ferias mostra selo de ferias e nao Sem registro`() {
        val resultado = motivoDiaEspelho(dia(480, tipoAusencia = TipoAusencia.Ferias))

        assertThat(resultado).isEqualTo("FÉRIAS")
    }

    @Test
    fun `ausencia mostra o selo da ausencia e nao Sem registro`() {
        val ausencia = Ausencia(
            empregoId = 1L,
            tipo = TipoAusencia.Atestado,
            dataInicio = data
        )

        val resultado = motivoDiaEspelho(
            dia(480, ausencias = listOf(ausencia), tipoAusencia = TipoAusencia.Atestado)
        )

        assertThat(resultado).isEqualTo("ATESTADO")
    }

    @Test
    fun `folga semanal tem prioridade sobre Sem registro`() {
        // Tipo de classificacao DESCANSO (sem feriado/ferias no dia) com jornada de 480 min:
        // o dia ainda e "util sem registro"; so a ordem do when faz o selo de folga vencer.
        val folga = dia(480, tipoAusencia = TipoAusencia.Feriado.Oficial)
        assertThat(folga.isSemRegistroEmDiaUtil).isTrue()

        assertThat(motivoDiaEspelho(folga)).isEqualTo("FOLGA SEMANAL")
    }

    private fun diaNaData(data: LocalDate) = ResumoDiaCompleto(
        data = data,
        resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480),
        horarioDiaSemana = HorarioDiaSemana(
            empregoId = 1L,
            diaSemana = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek),
            cargaHorariaMinutos = 480
        )
    )

    @Test
    fun `hoje util sem ponto nao mostra Sem registro`() {
        assertThat(motivoDiaEspelho(diaNaData(LocalDate.now()))).isNotEqualTo("Sem registro")
    }

    @Test
    fun `dia util futuro mostra o selo de dia futuro`() {
        assertThat(motivoDiaEspelho(diaNaData(LocalDate.now().plusDays(3)))).isEqualTo("DIA FUTURO")
    }
}
