package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class ObterCiclosFeriasUseCaseTest {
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

    private val hoje = LocalDate.of(2026, 10, 12)
    private val admissao = LocalDate.of(2022, 3, 15)

    private fun emprego(admissao: LocalDate?) = Emprego(id = 1, nome = "E", dataInicioTrabalho = admissao)

    private fun preparar(
        admissao: LocalDate?,
        lista: List<Ausencia> = emptyList(),
        config: ConfiguracaoFerias = ConfiguracaoFerias(1),
        persistidos: List<CicloFerias> = emptyList()
    ) {
        coEvery { empregos.buscarPorId(1) } returns emprego(admissao)
        coEvery { ausencias.buscarAtivasPorEmprego(1) } returns lista
        coEvery { ciclosRepo.listar(1) } returns persistidos
        coEvery { configRepo.obter(1) } returns config
        coEvery { feriadosRepo.buscarTodosAtivos() } returns emptyList()
        coEvery { versoesRepo.listarPorEmprego(1) } returns emptyList()
    }

    private fun ferias(id: Long, ini: LocalDate, fim: LocalDate, cicloId: Long? = null) =
        Ausencia(id = id, empregoId = 1, tipo = TipoAusencia.Ferias, dataInicio = ini, dataFim = fim, periodoAquisitivoId = cicloId)

    /** Ciclo 1 persistido (id 7), igual ao derivado da admissão. */
    private fun ciclo7(ignorado: Boolean = false) = CicloFerias(
        id = 7, empregoId = 1, numero = 0,
        inicioAquisitivo = admissao, fimAquisitivo = LocalDate.of(2023, 3, 14),
        fimConcessivo = LocalDate.of(2024, 3, 14), ignorado = ignorado
    )

    @Test fun `sem admissao devolve visao sem ciclos para orientar o usuario`() = runTest {
        preparar(null)
        val v = useCase(1, hoje)
        assertThat(v.admissao).isNull()
        assertThat(v.ciclos).isEmpty()
    }

    @Test fun `ferias sem periodoAquisitivoId aparecem em ferias sem ciclo`() = runTest {
        val solta = ferias(1, LocalDate.of(2025, 7, 1), LocalDate.of(2025, 7, 10))
        preparar(admissao, listOf(solta))
        val v = useCase(1, hoje)
        assertThat(v.feriasSemCiclo).containsExactly(solta)
    }

    @Test fun `deriva cinco ciclos da admissao com primeiro vencido e ultimo em aquisicao`() = runTest {
        preparar(admissao)
        val v = useCase(1, hoje)
        assertThat(v.ciclos).hasSize(5)
        assertThat(v.ciclos.first().estado).isEqualTo(EstadoCiclo.VENCIDO)
        assertThat(v.ciclos.last().estado).isEqualTo(EstadoCiclo.EM_AQUISICAO)
    }

    @Test fun `ponto de corte marca ciclos antigos como ignorados`() = runTest {
        preparar(admissao, config = ConfiguracaoFerias(1, controlarAPartirDe = LocalDate.of(2025, 3, 15)))
        val v = useCase(1, hoje)
        assertThat(v.ciclos.filter { it.estado == EstadoCiclo.IGNORADO }.map { it.ciclo.numero }).containsExactly(1, 2, 3)
    }

    @Test fun `so a ferias ligada ao ciclo entra no saldo e a solta vai para ferias sem ciclo`() = runTest {
        val ligada = ferias(1, LocalDate.of(2023, 5, 1), LocalDate.of(2023, 5, 10), cicloId = 7)
        val solta = ferias(2, LocalDate.of(2023, 8, 1), LocalDate.of(2023, 8, 5), cicloId = null)
        preparar(admissao, listOf(ligada, solta), persistidos = listOf(ciclo7()))
        val v = useCase(1, hoje)
        val c = v.ciclos.first { it.ciclo.id == 7L }
        assertThat(c.ferias).containsExactly(ligada)
        assertThat(c.saldo.gozados).isEqualTo(10)
        assertThat(v.feriasSemCiclo).containsExactly(solta)
    }

    @Test fun `ferias apontando para ciclo inexistente vai para ferias sem ciclo`() = runTest {
        val orfa = ferias(3, LocalDate.of(2023, 5, 1), LocalDate.of(2023, 5, 10), cicloId = 999)
        preparar(admissao, listOf(orfa), persistidos = listOf(ciclo7()))
        val v = useCase(1, hoje)
        assertThat(v.feriasSemCiclo).containsExactly(orfa)
        assertThat(v.ciclos.first { it.ciclo.id == 7L }.saldo.gozados).isEqualTo(0)
    }

    @Test fun `falta injustificada no periodo aquisitivo reduz o direito`() = runTest {
        val faltas = Ausencia(
            id = 5, empregoId = 1, tipo = TipoAusencia.Falta.Injustificada,
            dataInicio = LocalDate.of(2022, 6, 1), dataFim = LocalDate.of(2022, 6, 6) // 6 dias
        )
        preparar(admissao, listOf(faltas), persistidos = listOf(ciclo7()))
        val c = useCase(1, hoje).ciclos.first { it.ciclo.id == 7L }
        assertThat(c.saldo.faltasConsideradas).isEqualTo(6)
        assertThat(c.saldo.diasDeDireito).isEqualTo(24)
    }

    @Test fun `ciclo ignorado individualmente aparece com estado IGNORADO`() = runTest {
        preparar(admissao, persistidos = listOf(ciclo7(ignorado = true)))
        val c = useCase(1, hoje).ciclos.first { it.ciclo.id == 7L }
        assertThat(c.estado).isEqualTo(EstadoCiclo.IGNORADO)
    }

    @Test fun `faltasAutomaticas do ciclo bate com as faltas consideradas sem ajuste manual`() = runTest {
        val injustificada = Ausencia(
            id = 40, empregoId = 1, tipo = TipoAusencia.Falta.Injustificada,
            dataInicio = LocalDate.of(2025, 4, 21), dataFim = LocalDate.of(2025, 4, 22), observacao = "Sem aviso"
        )
        val justificada = Ausencia(
            id = 41, empregoId = 1, tipo = TipoAusencia.Falta.Justificada,
            dataInicio = LocalDate.of(2025, 4, 30), dataFim = LocalDate.of(2025, 4, 30)
        )
        preparar(admissao, listOf(injustificada, justificada))
        val v = useCase(1, hoje)
        val c = v.ciclos.first { !it.ciclo.inicioAquisitivo.isAfter(injustificada.dataInicio) && !it.ciclo.fimAquisitivo.isBefore(injustificada.dataFim) }
        assertThat(c.faltasAutomaticas.map { it.ausenciaId }).containsExactly(40L)
        assertThat(c.faltasAutomaticas.sumOf { it.dias }).isEqualTo(c.saldo.faltasConsideradas)
        assertThat(c.faltasAutomaticas.single().motivo).isEqualTo("Sem aviso")
        v.ciclos.filter { it !== c }.forEach { assertThat(it.faltasAutomaticas).isEmpty() }
    }
}
