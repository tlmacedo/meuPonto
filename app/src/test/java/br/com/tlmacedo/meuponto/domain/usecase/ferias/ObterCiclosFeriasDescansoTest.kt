package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

/** Descanso no ciclo, com os dados reais do usuário (ciclo 4, jornada seg-sex). */
class ObterCiclosFeriasDescansoTest {
    private val empregos = mockk<EmpregoRepository>()
    private val ausencias = mockk<AusenciaRepository>()
    private val ciclosRepo = mockk<PeriodoAquisitivoRepository>()
    private val configRepo = mockk<ConfiguracaoFeriasRepository>()
    private val feriadosRepo = mockk<FeriadoRepository>()
    private val versoesRepo = mockk<VersaoJornadaRepository>()
    private val horariosRepo = mockk<HorarioDiaSemanaRepository>()
    private val useCase = ObterCiclosFeriasUseCase(
        empregos, ausencias, ciclosRepo, configRepo, DiasSemTrabalhoProvider(feriadosRepo, versoesRepo, horariosRepo)
    )

    private fun d(a: Int, m: Int, dia: Int) = LocalDate.of(a, m, dia)
    private val hoje = d(2026, 10, 12)
    private val admissao = d(2021, 11, 10)

    private val ciclo4 = CicloFerias(
        id = 4, empregoId = 1, numero = 4, inicioAquisitivo = d(2024, 11, 10),
        fimAquisitivo = d(2025, 11, 9), fimConcessivo = d(2026, 11, 9)
    )

    private fun ausencia(id: Long, tipo: TipoAusencia, ini: LocalDate, fim: LocalDate = ini, cicloId: Long? = null) =
        Ausencia(id = id, empregoId = 1, tipo = tipo, dataInicio = ini, dataFim = fim, periodoAquisitivoId = cicloId)

    private fun feriado(nome: String, data: LocalDate, tipo: TipoFeriado = TipoFeriado.NACIONAL) = Feriado(
        nome = nome, tipo = tipo, recorrencia = RecorrenciaFeriado.UNICO, dataEspecifica = data, anoReferencia = data.year
    )

    private val feriadosReais = listOf(
        feriado("Ponte", d(2026, 2, 16), TipoFeriado.PONTE), feriado("Carnaval", d(2026, 2, 17)),
        feriado("Ponte", d(2026, 2, 18), TipoFeriado.PONTE), feriado("Tiradentes", d(2026, 4, 20)),
        feriado("Dia do Trabalho", d(2026, 5, 1))
    )

    private val ausenciasReais = listOf(
        ausencia(1, TipoAusencia.CompensacaoBanco, d(2026, 2, 6)),
        ausencia(2, TipoAusencia.CompensacaoBanco, d(2026, 7, 6), d(2026, 7, 7)),
        ausencia(3, TipoAusencia.Falta.Justificada, d(2026, 4, 30)),
        ausencia(4, TipoAusencia.Falta.Injustificada, d(2026, 4, 21)),
        ausencia(5, TipoAusencia.Declaracao, d(2026, 3, 3)),
        ausencia(6, TipoAusencia.Abono, d(2026, 3, 4)),
        ausencia(10, TipoAusencia.Ferias, d(2026, 2, 9), d(2026, 2, 13), cicloId = 4),
        ausencia(11, TipoAusencia.Ferias, d(2026, 4, 22), d(2026, 4, 29), cicloId = 4),
        ausencia(12, TipoAusencia.Ferias, d(2026, 7, 8), d(2026, 7, 24), cicloId = 4)
    )

    private fun preparar(lista: List<Ausencia> = ausenciasReais, feriados: List<Feriado> = feriadosReais) {
        coEvery { empregos.buscarPorId(1) } returns Emprego(id = 1, nome = "E", dataInicioTrabalho = admissao)
        coEvery { ausencias.buscarAtivasPorEmprego(1) } returns lista
        coEvery { ciclosRepo.listar(1) } returns listOf(ciclo4)
        coEvery { configRepo.obter(1) } returns ConfiguracaoFerias(1)
        coEvery { feriadosRepo.buscarTodosAtivos() } returns feriados
        coEvery { versoesRepo.listarPorEmprego(1) } returns listOf(VersaoJornada(id = 5, empregoId = 1, dataInicio = d(2020, 1, 1)))
        coEvery { horariosRepo.buscarPorVersaoJornada(5) } returns DiaSemana.entries.map {
            val util = it != DiaSemana.SABADO && it != DiaSemana.DOMINGO
            HorarioDiaSemana(empregoId = 1, versaoJornadaId = 5, diaSemana = it, ativo = util, cargaHorariaMinutos = if (util) 492 else 0)
        }
    }

    private suspend fun cicloQuatro() = useCase(1, hoje).ciclos.first { it.ciclo.id == 4L }

    @Test fun `ciclo 4 real - cada ferias traz antes, depois, ganho e total`() = runTest {
        preparar()
        val itens = cicloQuatro().descanso!!.ferias.sortedBy { it.inicio }
        assertThat(itens.map { it.ausenciaId }).containsExactly(10L, 11L, 12L).inOrder()
        assertThat(itens.map { it.diasFerias }).containsExactly(5, 8, 17).inOrder()
        assertThat(itens.map { it.total }).containsExactly(13, 12, 23).inOrder()
        assertThat(itens.map { it.ganho }).containsExactly(8, 4, 6).inOrder()
        assertThat(itens.map { it.antes to it.depois }).containsExactly(3 to 5, 0 to 4, 4 to 2).inOrder()
    }

    @Test fun `ciclo 4 real - totais do ciclo`() = runTest {
        preparar()
        val descanso = cicloQuatro().descanso!!
        assertThat(descanso.diasFerias).isEqualTo(30)
        assertThat(descanso.ganho).isEqualTo(18)
        assertThat(descanso.total).isEqualTo(48)
    }

    @Test fun `ferias solta nao entra no resumo do ciclo`() = runTest {
        preparar(ausenciasReais + ausencia(20, TipoAusencia.Ferias, d(2025, 9, 22), d(2025, 9, 26), cicloId = null))
        val v = useCase(1, hoje)
        val c = v.ciclos.first { it.ciclo.id == 4L }
        assertThat(c.descanso!!.ferias.map { it.ausenciaId }).containsNoneIn(listOf(20L))
        assertThat(c.descanso!!.total).isEqualTo(48)
        assertThat(v.feriasSemCiclo.map { it.id }).containsExactly(20L)
    }

    @Test fun `ferias futura e marcada como prevista`() = runTest {
        preparar(ausenciasReais + ausencia(13, TipoAusencia.Ferias, d(2026, 10, 26), d(2026, 10, 30), cicloId = 4))
        val itens = cicloQuatro().descanso!!.ferias.associateBy { it.ausenciaId }
        assertThat(itens.getValue(13L).previsto).isTrue()
        assertThat(itens.getValue(12L).previsto).isFalse()
        assertThat(itens.getValue(13L).total).isEqualTo(9)
    }

    @Test fun `ferias vizinhas emendam e o ciclo conta os dias comuns uma vez`() = runTest {
        preparar(
            listOf(
                ausencia(10, TipoAusencia.Ferias, d(2026, 3, 2), d(2026, 3, 6), cicloId = 4),
                ausencia(11, TipoAusencia.Ferias, d(2026, 3, 9), d(2026, 3, 13), cicloId = 4)
            ),
            feriados = emptyList()
        )
        val descanso = cicloQuatro().descanso!!
        // cada uma enxerga a outra (e o fim de semana entre elas) como sem trabalho: 28/02 a 15/03 = 16 dias
        assertThat(descanso.ferias.map { it.total }).containsExactly(16, 16)
        assertThat(descanso.total).isEqualTo(16)
        assertThat(descanso.ganho).isEqualTo(6)
    }

    @Test fun `ciclo sem ferias tem descanso vazio`() = runTest {
        preparar(emptyList())
        val descanso = cicloQuatro().descanso!!
        assertThat(descanso.vazio).isTrue()
    }

    @Test fun `falha ao carregar o descanso nao derruba o ciclo`() = runTest {
        preparar()
        coEvery { feriadosRepo.buscarTodosAtivos() } throws IllegalStateException("banco indisponível")
        val c = cicloQuatro()
        assertThat(c.descanso).isNull()
        assertThat(c.ferias).hasSize(3)
        assertThat(c.saldo.gozados + c.saldo.marcados).isEqualTo(30)
    }
}
