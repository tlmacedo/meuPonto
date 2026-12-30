package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.CriarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoCriarAusencia
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class RegistrarFeriasNoCicloUseCaseTest {
    private val periodoRepo = mockk<PeriodoAquisitivoRepository>()
    private val ausenciaRepo = mockk<AusenciaRepository>()
    private val criar = mockk<CriarAusenciaUseCase>()
    private val useCase = RegistrarFeriasNoCicloUseCase(periodoRepo, ausenciaRepo, criar)

    private val hoje = LocalDate.of(2026, 10, 12)
    private val semDescanso: (LocalDate) -> Boolean = { false }

    private val derivado = CicloFerias(
        id = null, empregoId = 1, numero = 1,
        inicioAquisitivo = LocalDate.of(2022, 3, 15), fimAquisitivo = LocalDate.of(2023, 3, 14),
        fimConcessivo = LocalDate.of(2024, 3, 14)
    )
    private val gravado = derivado.copy(id = 7)

    init {
        // Por padrão o ciclo 7 está gravado e o ciclo relido é o próprio
        coEvery { periodoRepo.buscarPorInicio(1, derivado.inicioAquisitivo) } returns gravado
    }

    private fun persistido(c: CicloFerias?) {
        coEvery { periodoRepo.buscarPorInicio(1, derivado.inicioAquisitivo) } returns c
    }

    private fun ferias(id: Long, ini: LocalDate, dias: Int, cicloId: Long? = 7) = Ausencia(
        id = id, empregoId = 1, tipo = TipoAusencia.Ferias,
        dataInicio = ini, dataFim = ini.plusDays(dias - 1L), periodoAquisitivoId = cicloId
    )

    private fun criarGrava(lista: MutableList<Ausencia>? = null) {
        val s = slot<Ausencia>()
        coEvery { criar(capture(s)) } answers {
            val salva = s.captured.copy(id = 100L + (lista?.size ?: 0))
            lista?.add(salva)
            ResultadoCriarAusencia.Sucesso(salva)
        }
    }

    @Test fun `ciclo derivado e gravado antes de criar a ausencia que recebe o id`() = runTest {
        persistido(null)
        coEvery { periodoRepo.salvar(derivado) } returns gravado
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()
        val capturada = slot<Ausencia>()
        coEvery { criar(capture(capturada)) } answers { ResultadoCriarAusencia.Sucesso(capturada.captured.copy(id = 50)) }

        val r = useCase(derivado, LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 29), semDescanso, hoje = hoje)

        assertThat(r).isInstanceOf(ResultadoRegistroFerias.Sucesso::class.java)
        r as ResultadoRegistroFerias.Sucesso
        assertThat(r.ciclo.id).isEqualTo(7L)
        assertThat(capturada.captured.periodoAquisitivoId).isEqualTo(7L)
        assertThat(capturada.captured.dataInicioPeriodoAquisitivo).isEqualTo(gravado.inicioAquisitivo)
        assertThat(capturada.captured.dataFimPeriodoAquisitivo).isEqualTo(gravado.fimAquisitivo)
        coVerifyOrder { periodoRepo.salvar(derivado); criar(any<Ausencia>()) }
    }

    @Test fun `tres periodos existentes mais um novo e recusado por maximo de periodos`() = runTest {
        val existentes = listOf(
            ferias(1, LocalDate.of(2023, 4, 1), 5),
            ferias(2, LocalDate.of(2023, 6, 1), 5),
            ferias(3, LocalDate.of(2023, 8, 1), 14)
        )
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns existentes
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns existentes

        val r = useCase(gravado, LocalDate.of(2023, 10, 1), LocalDate.of(2023, 10, 5), semDescanso, hoje = hoje)

        assertThat((r as ResultadoRegistroFerias.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.MAXIMO_PERIODOS)
        coVerify(exactly = 0) { criar(any<Ausencia>()) }
    }

    @Test fun `sobreposicao com ferias de outro ciclo do mesmo emprego usa a mensagem do dominio`() = runTest {
        val deOutroCiclo = ferias(9, LocalDate.of(2024, 1, 15), 10, cicloId = 8)
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns listOf(deOutroCiclo)

        val r = useCase(gravado, LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 20), semDescanso, hoje = hoje)

        r as ResultadoRegistroFerias.Recusado
        assertThat(r.validacao.codigo).isEqualTo(CodigoValidacaoFerias.SOBREPOSICAO)
        assertThat(r.validacao.texto).isEqualTo(TextoFerias.SOBREPOE_OUTRAS_FERIAS.texto())
        coVerify(exactly = 0) { criar(any<Ausencia>()) }
        coVerify(exactly = 0) { periodoRepo.salvar(any()) }
    }

    @Test fun `inicio na vespera de descanso pede confirmacao e nada e gravado`() = runTest {
        val inicio = LocalDate.of(2026, 11, 10) // futuro: a regra do art. 134 par. 3 se aplica
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()

        val r = useCase(gravado, inicio, inicio.plusDays(19), { true }, hoje = hoje)

        assertThat((r as ResultadoRegistroFerias.ConfirmarInicioProximoDescanso).validacao.codigo)
            .isEqualTo(CodigoValidacaoFerias.INICIO_PROXIMO_DESCANSO)
        coVerify(exactly = 0) { criar(any<Ausencia>()) }
        coVerify(exactly = 0) { periodoRepo.salvar(any()) }
    }

    @Test fun `quinta-feira com jornada seg-sex confirmada e gravada`() = runTest {
        // 12/11/2026 é quinta; sábado (14) é descanso numa jornada de segunda a sexta.
        val quinta = LocalDate.of(2026, 11, 12)
        val segASex: (LocalDate) -> Boolean = { it.dayOfWeek.value >= 6 }
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()
        criarGrava()

        val semConfirmar = useCase(gravado, quinta, quinta.plusDays(19), segASex, hoje = hoje)
        assertThat(semConfirmar).isInstanceOf(ResultadoRegistroFerias.ConfirmarInicioProximoDescanso::class.java)
        coVerify(exactly = 0) { criar(any<Ausencia>()) }

        val confirmado = useCase(
            gravado, quinta, quinta.plusDays(19), segASex, hoje = hoje, confirmarInicioProximoDescanso = true
        )
        assertThat(confirmado).isInstanceOf(ResultadoRegistroFerias.Sucesso::class.java)
        coVerify(exactly = 1) { criar(any<Ausencia>()) }
    }

    @Test fun `confirmar o inicio nao libera outras recusas`() = runTest {
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns listOf(ferias(1, LocalDate.of(2026, 1, 5), 25))
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns listOf(ferias(1, LocalDate.of(2026, 1, 5), 25))
        val inicio = LocalDate.of(2026, 11, 10)
        val r = useCase(gravado, inicio, inicio.plusDays(9), { true }, hoje = hoje, confirmarInicioProximoDescanso = true)
        assertThat((r as ResultadoRegistroFerias.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.EXCEDE_DIREITO)
    }

    @Test fun `cadastro retroativo em ciclo vencido e aceito`() = runTest {
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()
        criarGrava()

        val r = useCase(gravado, LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 29), semDescanso, hoje = hoje)

        assertThat(r).isInstanceOf(ResultadoRegistroFerias.Sucesso::class.java)
    }

    @Test fun `fracionamento parcial 5 depois 14 depois 6 dias e aceito em todas as etapas`() = runTest {
        val lista = mutableListOf<Ausencia>()
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } answers { lista.toList() }
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } answers { lista.toList() }
        criarGrava(lista)

        val r1 = useCase(gravado, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5), semDescanso, hoje = hoje)
        val r2 = useCase(gravado, LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 14), semDescanso, hoje = hoje)
        val r3 = useCase(gravado, LocalDate.of(2024, 3, 1), LocalDate.of(2024, 3, 6), semDescanso, hoje = hoje)

        listOf(r1, r2, r3).forEach { assertThat(it).isInstanceOf(ResultadoRegistroFerias.Sucesso::class.java) }
        assertThat(lista).hasSize(3)
    }

    @Test fun `ciclo ignorado devolve erro e nao grava nada`() = runTest {
        persistido(gravado.copy(ignorado = true))
        val r = useCase(gravado.copy(ignorado = true), LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 29), semDescanso, hoje = hoje)

        assertThat((r as ResultadoRegistroFerias.Erro).texto).isEqualTo(TextoFerias.CICLO_IGNORADO.texto())
        coVerify(exactly = 0) { periodoRepo.salvar(any()) }
        coVerify(exactly = 0) { criar(any<Ausencia>()) }
    }

    @Test fun `faltas injustificadas reduzem o direito e o registro que excede e recusado`() = runTest {
        val faltas = Ausencia(
            id = 5, empregoId = 1, tipo = TipoAusencia.Falta.Injustificada,
            dataInicio = LocalDate.of(2022, 6, 1), dataFim = LocalDate.of(2022, 6, 6) // 6 dias => direito 24
        )
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns listOf(faltas)

        val r = useCase(gravado, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 25), semDescanso, hoje = hoje) // 25 dias

        assertThat((r as ResultadoRegistroFerias.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.EXCEDE_DIREITO)
    }

    @Test fun `salvar lancando excecao devolve erro e nao cria ausencia`() = runTest {
        persistido(null)
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()
        coEvery { periodoRepo.salvar(derivado) } throws IllegalStateException("ciclo não existe mais")

        val r = useCase(derivado, LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 29), semDescanso, hoje = hoje)

        assertThat(r).isEqualTo(ResultadoRegistroFerias.Erro(TextoFerias.FALHA_REGISTRAR.texto("ciclo não existe mais")))
        coVerify(exactly = 0) { criar(any<Ausencia>()) }
    }

    @Test fun `erro do criar ausencia e repassado como erro`() = runTest {
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()
        coEvery { criar(any<Ausencia>()) } returns ResultadoCriarAusencia.Erro(TextoAusencia.SOBREPOSICAO.texto())

        val r = useCase(gravado, LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 29), semDescanso, hoje = hoje)

        assertThat((r as ResultadoRegistroFerias.Erro).texto).isEqualTo(TextoAusencia.SOBREPOSICAO.texto())
    }

    @Test fun `salvar lancando RuntimeException de banco devolve erro sem propagar`() = runTest {
        persistido(null)
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()
        coEvery { periodoRepo.salvar(derivado) } throws RuntimeException("UNIQUE constraint failed")

        val r = useCase(derivado, LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 29), semDescanso, hoje = hoje)

        assertThat(r).isInstanceOf(ResultadoRegistroFerias.Erro::class.java)
        coVerify(exactly = 0) { criar(any<Ausencia>()) }
    }

    @Test fun `venda gravada que a tela nao conhece e considerada e o gozo excedente e recusado`() = runTest {
        persistido(gravado.copy(diasVendidos = 10)) // a tela ainda tem diasVendidos = 0
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()

        val r = useCase(gravado, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 30), semDescanso, hoje = hoje) // 30 dias

        assertThat((r as ResultadoRegistroFerias.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.EXCEDE_DIREITO)
        coVerify(exactly = 0) { criar(any<Ausencia>()) }
    }

    @Test fun `ciclo com id que nao existe mais devolve mensagem clara e nao cria ausencia`() = runTest {
        persistido(null)

        val r = useCase(gravado, LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 29), semDescanso, hoje = hoje)

        assertThat((r as ResultadoRegistroFerias.Erro).texto).isEqualTo(TextoFerias.CICLO_INEXISTENTE.texto())
        coVerify(exactly = 0) { criar(any<Ausencia>()) }
    }

    @Test fun `registro retroativo nao e bloqueado pela vespera de descanso`() = runTest {
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()
        criarGrava()

        val retro = useCase(gravado, LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 29), { true }, hoje = hoje)
        assertThat(retro).isInstanceOf(ResultadoRegistroFerias.Sucesso::class.java)

        // fim == hoje: ainda não é fato histórico, a regra vale
        val naoRetro = useCase(gravado, hoje.minusDays(19), hoje, { true }, hoje = hoje)
        assertThat((naoRetro as ResultadoRegistroFerias.ConfirmarInicioProximoDescanso).validacao.codigo)
            .isEqualTo(CodigoValidacaoFerias.INICIO_PROXIMO_DESCANSO)
    }

    @Test fun `opcao de contador do formulario chega a ausencia criada`() = runTest {
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()
        val capturada = slot<Ausencia>()
        coEvery { criar(capture(capturada)) } answers { ResultadoCriarAusencia.Sucesso(capturada.captured.copy(id = 51)) }

        useCase(gravado, LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 29), semDescanso, hoje = hoje, exibirContadorFerias = true)

        assertThat(capturada.captured.exibirContadorFerias).isTrue()
    }
}
