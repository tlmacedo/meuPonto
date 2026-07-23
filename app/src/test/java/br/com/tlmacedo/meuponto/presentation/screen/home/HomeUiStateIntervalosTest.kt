// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeUiStateIntervalosTest.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes de HomeUiState.intervalos — regressão do dia 17/06/2026 relatada pelo
 * usuário: com o toggle toleranciaAplicadaPrimeiroIntervalo desativado, o
 * Resumo do Dia deixava de aplicar o abono, mas a timeline da Home
 * (HomeUiState.intervalos) continuava aplicando, pois recalculava
 * toIntervalosPonto() sem repassar o toggle (default = ativado).
 */
class HomeUiStateIntervalosTest {

    private val data = LocalDate.of(2026, 6, 17)

    private fun ponto(id: Long, hora: String): Ponto {
        val horaReal = LocalTime.parse(hora)
        return Ponto(
            id = id,
            empregoId = 1L,
            dataHora = LocalDateTime.of(data, horaReal),
            horaConsiderada = horaReal
        )
    }

    private fun contexto(toleranciaAplicadaPrimeiroIntervalo: Boolean): ContextoJornadaDia {
        val versao = VersaoJornada(
            id = 1L,
            empregoId = 1L,
            dataInicio = data.minusDays(30),
            intervaloMinimoAlmocoMinutos = 60,
            toleranciaRetornoIntervaloMinutos = 10,
            cargaHorariaDiariaMinutos = 480,
            toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo
        )

        val horario = HorarioDiaSemana(
            id = 1L,
            empregoId = 1L,
            versaoJornadaId = versao.id,
            diaSemana = DiaSemana.QUARTA,
            ativo = true,
            cargaHorariaMinutos = 480,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0),
            intervaloMinimoMinutos = 15
        )

        return ContextoJornadaDia(
            empregoId = 1L,
            data = data,
            diaSemana = DiaSemana.QUARTA,
            emprego = mockk<Emprego>(relaxed = true),
            configuracaoEmprego = mockk<ConfiguracaoEmprego>(relaxed = true),
            versaoJornada = versao,
            horarioDiaSemana = horario,
            jornadaDoDiaMinutos = 480,
            acrescimoDiasPontesMinutos = 0,
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            turnoMaximoMinutos = 360,
            jornadaMaximaDiariaMinutos = 600,
            intervaloMinimoInterjornadaMinutos = 660,
            excedenteJornadaNaoContabilizaBanco = false,
            toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0)
        )
    }

    private fun pontosDoCaso17Junho(): List<Ponto> = listOf(
        ponto(1, "08:20"),
        ponto(2, "12:50"),
        ponto(3, "13:50"),
        ponto(4, "18:29"),
        ponto(5, "19:39"),
        ponto(6, "20:43")
    )

    private fun state(toleranciaAplicadaPrimeiroIntervalo: Boolean): HomeUiState {
        val pontos = pontosDoCaso17Junho()
        val resumoCompleto = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = 480,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 10
            ),
            pontos = pontos,
            contextoJornadaDia = contexto(toleranciaAplicadaPrimeiroIntervalo)
        )

        return HomeUiState(
            dataSelecionada = data,
            pontosHoje = pontos,
            resumoDia = resumoCompleto.resumoDia,
            resumoDiaCompleto = resumoCompleto
        )
    }

    @Test
    fun `intervalos com toggle desativado nao aplica abono na pausa da noite`() {
        val pausaNoite = state(toleranciaAplicadaPrimeiroIntervalo = false)
            .intervalos
            .first { it.entrada.id == 5L }

        assertFalse(
            "Com o toggle desativado, a Home nao deve mostrar tolerancia aplicada",
            pausaNoite.toleranciaAplicada
        )
        assertEquals(
            "Considerado deve igualar o real (sem abono) quando desativado",
            LocalTime.of(19, 39),
            pausaNoite.entradaParaCalculo.toLocalTime()
        )
    }

    @Test
    fun `intervalos com toggle ativado aplica abono na pausa da noite rotulada como jantar`() {
        val pausaNoite = state(toleranciaAplicadaPrimeiroIntervalo = true)
            .intervalos
            .first { it.entrada.id == 5L }

        assertTrue(
            "Com o toggle ativado, a Home deve mostrar tolerancia aplicada (paridade com o resumo)",
            pausaNoite.toleranciaAplicada
        )
        assertEquals(
            LocalTime.of(19, 29),
            pausaNoite.entradaParaCalculo.toLocalTime()
        )
        assertEquals(TipoPausa.JANTAR, pausaNoite.tipoPausa)
    }
}
