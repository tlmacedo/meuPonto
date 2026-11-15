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
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * CHM-20261114-6DC1A4B5: turno que começa num dia e termina após a meia-noite.
 *
 * Reproduz o dia 15/10/2026 do aparelho: o ponto das 00:33 tem dataHora em 16/10
 * mas data (competência) 15/10, e deve ser o ÚLTIMO ponto da competência 15/10.
 * Exercita o caminho persistido (invoke), que é onde a ordenação por data+hora
 * jogava o ponto da madrugada para o início da lista.
 */
class RecalcularPontosDiaViradaMeiaNoiteTest {

    private val competencia = LocalDate.of(2026, 10, 15)

    private fun ponto(id: Long, dataHora: LocalDateTime, data: LocalDate = competencia) = Ponto(
        id = id,
        empregoId = 1L,
        dataHora = dataHora,
        horaConsiderada = dataHora.toLocalTime(),
        data = data
    )

    // Pontos reais de 15/10 (ids 1190..1193 do aparelho).
    private val pontosDia = listOf(
        ponto(1190, LocalDateTime.of(2026, 10, 15, 8, 23)),
        ponto(1191, LocalDateTime.of(2026, 10, 15, 12, 27)),
        ponto(1192, LocalDateTime.of(2026, 10, 15, 13, 38)),
        ponto(1193, LocalDateTime.of(2026, 10, 16, 0, 33))
    )

    private fun contexto(): ContextoJornadaDia {
        val versao = VersaoJornada(
            id = 1L, empregoId = 1L, dataInicio = competencia.minusDays(30),
            intervaloMinimoAlmocoMinutos = 60,
            toleranciaRetornoIntervaloMinutos = 15,
            cargaHorariaDiariaMinutos = 480,
            toleranciaAplicadaPrimeiroIntervalo = true
        )
        val horario = HorarioDiaSemana(
            id = 1L, empregoId = 1L, versaoJornadaId = versao.id,
            diaSemana = DiaSemana.QUINTA, ativo = true, cargaHorariaMinutos = 480,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0),
            intervaloMinimoMinutos = 60
        )
        return ContextoJornadaDia(
            empregoId = 1L, data = competencia, diaSemana = DiaSemana.QUINTA,
            emprego = mockk<Emprego>(relaxed = true),
            configuracaoEmprego = mockk<ConfiguracaoEmprego>(relaxed = true),
            versaoJornada = versao, horarioDiaSemana = horario,
            jornadaDoDiaMinutos = 480, acrescimoDiasPontesMinutos = 0,
            intervaloMinimoMinutos = 60, toleranciaVoltaIntervaloMinutos = 15,
            turnoMaximoMinutos = 360, jornadaMaximaDiariaMinutos = 600,
            intervaloMinimoInterjornadaMinutos = 660,
            excedenteJornadaNaoContabilizaBanco = false,
            toleranciaAplicadaPrimeiroIntervalo = true,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0)
        )
    }

    @Test
    fun `volta do almoco recebe tolerancia mesmo com saida apos a meia-noite`() = runTest {
        val repo = mockk<PontoRepository>(relaxed = true)
        val obter = mockk<ObterContextoJornadaDiaUseCase>()
        coEvery { repo.buscarPorEmpregoEData(1L, competencia) } returns pontosDia
        coEvery { obter(1L, competencia) } returns
            ObterContextoJornadaDiaUseCase.Resultado.Sucesso(contexto())

        val resultado = RecalcularPontosDiaUseCase(repo, obter)(1L, competencia)

        // 12:27 + 60min = 13:27 deve ser gravado no ponto 1192 (e só nele).
        coVerify(exactly = 1) {
            repo.atualizar(match { it.id == 1192L && it.horaConsiderada == LocalTime.of(13, 27) })
        }
        assertEquals(
            1192L,
            (resultado as RecalcularPontosResultado.Sucesso).pontoComToleranciaId
        )
    }

    @Test
    fun `ponto da madrugada e o ultimo da competencia nos detalhes do recalculo`() = runTest {
        val repo = mockk<PontoRepository>(relaxed = true)
        val obter = mockk<ObterContextoJornadaDiaUseCase>()
        coEvery { repo.buscarPorEmpregoEData(1L, competencia) } returns pontosDia
        coEvery { obter(1L, competencia) } returns
            ObterContextoJornadaDiaUseCase.Resultado.Sucesso(contexto())

        val resultado = RecalcularPontosDiaUseCase(repo, obter)(1L, competencia)
            as RecalcularPontosResultado.Sucesso

        // Ordem pela competência: 00:33 (dia 16) é o 4º ponto do dia 15, não o 1º.
        assertEquals(
            listOf(1190L, 1191L, 1192L, 1193L),
            resultado.detalhes.map { it.pontoId }
        )
        assertEquals(LocalTime.of(0, 33), resultado.detalhes.last().horaReal)
    }

    @Test
    fun `tolerancia ja gravada as 13h27 nao e desfeita quando chega o ponto da madrugada`() = runTest {
        val repo = mockk<PontoRepository>(relaxed = true)
        val obter = mockk<ObterContextoJornadaDiaUseCase>()
        val jaGravado = pontosDia.map {
            if (it.id == 1192L) it.copy(horaConsiderada = LocalTime.of(13, 27)) else it
        }
        coEvery { repo.buscarPorEmpregoEData(1L, competencia) } returns jaGravado
        coEvery { obter(1L, competencia) } returns
            ObterContextoJornadaDiaUseCase.Resultado.Sucesso(contexto())

        RecalcularPontosDiaUseCase(repo, obter)(1L, competencia)

        // Nenhum ponto pode ser regravado: 13:27 continua sendo o valor correto.
        coVerify(exactly = 0) { repo.atualizar(any()) }
    }

    /**
     * Candidata "24:33": minutos desde o início da competência. Prova que a chave
     * (data, dataHora) ordena igual, sem precisar de coluna nova.
     */
    @Test
    fun `chave data+dataHora equivale a minutos desde o inicio da competencia`() {
        // Cenário com edição no meio do dia: o ponto 1191 passa de 12:27 para 12:10
        // e o da madrugada continua sendo o último.
        val editado = pontosDia.map {
            if (it.id == 1191L) it.copy(dataHora = LocalDateTime.of(2026, 10, 15, 12, 10)) else it
        }.shuffled(java.util.Random(7))

        fun minutosDesdeCompetencia(p: Ponto) =
            Duration.between(p.data.atStartOfDay(), p.dataHora).toMinutes()

        val porDataHora = editado.sortedWith(compareBy<Ponto> { it.data }.thenBy { it.dataHora })
        val porMinutos = editado.sortedBy { minutosDesdeCompetencia(it) }

        assertEquals(porMinutos.map { it.id }, porDataHora.map { it.id })
        assertEquals(listOf(1190L, 1191L, 1192L, 1193L), porDataHora.map { it.id })
        assertEquals(24 * 60 + 33L, minutosDesdeCompetencia(pontosDia.last())) // "24:33"
    }
}
