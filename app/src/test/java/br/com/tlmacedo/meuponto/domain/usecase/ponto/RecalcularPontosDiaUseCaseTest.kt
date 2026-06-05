package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes unitários da regra oficial de horaConsiderada.
 */
class RecalcularPontosDiaUseCaseTest {

    private val data = LocalDate.of(2026, 5, 5)

    private val useCase = RecalcularPontosDiaUseCase(
        pontoRepository = mockk<PontoRepository>(relaxed = true),
        obterContextoJornadaDiaUseCase = mockk<ObterContextoJornadaDiaUseCase>(relaxed = true)
    )

    private fun ponto(
        id: Long,
        hora: String,
        horaConsiderada: String? = null
    ): Ponto {
        val horaReal = LocalTime.parse(hora)
        val horaCalculo = horaConsiderada?.let(LocalTime::parse) ?: horaReal

        return Ponto(
            id = id,
            empregoId = 1L,
            dataHora = LocalDateTime.of(data, horaReal),
            horaConsiderada = horaCalculo
        )
    }

    private fun contexto(
        intervaloMinimoMinutos: Int = 60,
        toleranciaVoltaIntervaloMinutos: Int = 0,
        saidaIntervaloIdeal: LocalTime? = LocalTime.of(12, 0)
    ): ContextoJornadaDia {
        val versao = VersaoJornada(
            id = 1L,
            empregoId = 1L,
            dataInicio = data.minusDays(30),
            intervaloMinimoAlmocoMinutos = intervaloMinimoMinutos,
            toleranciaRetornoIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
            cargaHorariaDiariaMinutos = 480
        )

        val horario = HorarioDiaSemana(
            id = 1L,
            empregoId = 1L,
            versaoJornadaId = versao.id,
            diaSemana = DiaSemana.TERCA,
            ativo = true,
            cargaHorariaMinutos = 480,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = saidaIntervaloIdeal,
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0),
            intervaloMinimoMinutos = 15
        )

        return ContextoJornadaDia(
            empregoId = 1L,
            data = data,
            diaSemana = DiaSemana.TERCA,
            emprego = mockk<Emprego>(relaxed = true),
            configuracaoEmprego = mockk<ConfiguracaoEmprego>(relaxed = true),
            versaoJornada = versao,
            horarioDiaSemana = horario,
            jornadaDoDiaMinutos = 480,
            acrescimoDiasPontesMinutos = 0,
            intervaloMinimoMinutos = intervaloMinimoMinutos,
            toleranciaVoltaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
            turnoMaximoMinutos = 360,
            jornadaMaximaDiariaMinutos = 600,
            intervaloMinimoInterjornadaMinutos = 660,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = saidaIntervaloIdeal,
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0)
        )
    }

    private fun calcular(
        pontos: List<Ponto>,
        intervaloMinimoMinutos: Int = 60,
        toleranciaVoltaIntervaloMinutos: Int = 0,
        saidaIntervaloIdeal: LocalTime? = LocalTime.of(12, 0)
    ): List<Ponto> {
        return useCase.calcularSemPersistir(
            pontos = pontos,
            contexto = contexto(
                intervaloMinimoMinutos = intervaloMinimoMinutos,
                toleranciaVoltaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
                saidaIntervaloIdeal = saidaIntervaloIdeal
            )
        )
    }

    @Test
    fun `primeira entrada deve manter hora real mesmo com tolerancia configurada`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:05"),
                ponto(2, "12:00"),
                ponto(3, "13:00"),
                ponto(4, "17:00")
            ),
            toleranciaVoltaIntervaloMinutos = 10
        )

        assertEquals(LocalTime.of(8, 5), resultado.first { it.id == 1L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 1L }.temAjusteTolerancia)
    }

    @Test
    fun `saida de turno deve manter hora real mesmo com tolerancia configurada`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:05"),
                ponto(3, "13:00"),
                ponto(4, "17:00")
            ),
            toleranciaVoltaIntervaloMinutos = 10
        )

        assertEquals(LocalTime.of(12, 5), resultado.first { it.id == 2L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 2L }.temAjusteTolerancia)
    }

    @Test
    fun `tolerancia zero deve manter retorno do intervalo com hora real`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:05"),
                ponto(4, "17:00")
            ),
            toleranciaVoltaIntervaloMinutos = 0
        )

        assertEquals(LocalTime.of(13, 5), resultado.first { it.id == 3L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 3L }.temAjusteTolerancia)
    }

    @Test
    fun `tolerancia cinco minutos dentro da janela deve considerar volta no minimo`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:05"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 5
        )

        assertEquals(LocalTime.of(13, 0), resultado.first { it.id == 3L }.horaConsiderada)
        assertEquals(5, resultado.first { it.id == 3L }.diferencaToleranciaMinutos)
    }

    @Test
    fun `tolerancia cinco minutos fora da janela deve manter hora real`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:06"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 5
        )

        assertEquals(LocalTime.of(13, 6), resultado.first { it.id == 3L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 3L }.temAjusteTolerancia)
    }

    @Test
    fun `tolerancia dez minutos no limite deve considerar volta no minimo`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:10"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10
        )

        assertEquals(LocalTime.of(13, 0), resultado.first { it.id == 3L }.horaConsiderada)
        assertEquals(10, resultado.first { it.id == 3L }.diferencaToleranciaMinutos)
    }

    @Test
    fun `intervalo exatamente no minimo nao deve receber ajuste de tolerancia`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:00"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10
        )

        assertEquals(LocalTime.of(13, 0), resultado.first { it.id == 3L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 3L }.temAjusteTolerancia)
    }

    @Test
    fun `apenas um retorno deve receber tolerancia escolhendo saida mais proxima do almoco ideal`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "07:00"),
                ponto(2, "10:00"),
                ponto(3, "11:05"),
                ponto(4, "12:00"),
                ponto(5, "13:04"),
                ponto(6, "18:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10,
            saidaIntervaloIdeal = LocalTime.of(12, 0)
        )

        val primeiroRetornoElegivel = resultado.first { it.id == 3L }
        val retornoAlmoco = resultado.first { it.id == 5L }

        assertEquals(LocalTime.of(11, 5), primeiroRetornoElegivel.horaConsiderada)
        assertFalse(primeiroRetornoElegivel.temAjusteTolerancia)

        assertEquals(LocalTime.of(13, 0), retornoAlmoco.horaConsiderada)
        assertEquals(4, retornoAlmoco.diferencaToleranciaMinutos)

        assertEquals(1, resultado.count { it.temAjusteTolerancia })
    }

    @Test
    fun `recalculo deve limpar hora considerada antiga quando ponto nao recebe tolerancia`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:05", horaConsiderada = "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:00"),
                ponto(4, "17:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10
        )

        val primeiraEntrada = resultado.first { it.id == 1L }

        assertEquals(LocalTime.of(8, 5), primeiraEntrada.horaConsiderada)
        assertFalse(primeiraEntrada.temAjusteTolerancia)
    }

    @Test
    fun `recalculo deve ordenar pelo horario real ao corrigir ponto fora de ordem cronologica`() {
        val resultado = calcular(
            pontos = listOf(
                ponto(1, "08:00"),
                ponto(2, "12:00"),
                ponto(3, "13:05"),
                ponto(4, "11:30", horaConsiderada = "11:00")
            ),
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 10
        )

        assertEquals(LocalTime.of(11, 30), resultado.first { it.id == 4L }.horaConsiderada)
        assertFalse(resultado.first { it.id == 4L }.temAjusteTolerancia)
        assertEquals(LocalTime.of(13, 0), resultado.first { it.id == 3L }.horaConsiderada)
    }
}
