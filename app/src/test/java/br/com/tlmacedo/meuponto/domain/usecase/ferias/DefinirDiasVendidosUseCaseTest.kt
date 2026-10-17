package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class DefinirDiasVendidosUseCaseTest {
    private val periodoRepo = mockk<PeriodoAquisitivoRepository>()
    private val ausenciaRepo = mockk<AusenciaRepository>()
    private val useCase = DefinirDiasVendidosUseCase(periodoRepo, ausenciaRepo)

    private val hoje = LocalDate.of(2026, 10, 12)
    private val ciclo = CicloFerias(
        id = 7, empregoId = 1, numero = 1,
        inicioAquisitivo = LocalDate.of(2022, 3, 15), fimAquisitivo = LocalDate.of(2023, 3, 14),
        fimConcessivo = LocalDate.of(2024, 3, 14)
    )

    init {
        coEvery { periodoRepo.buscarPorInicio(1, ciclo.inicioAquisitivo) } returns ciclo
    }

    private fun persistido(c: CicloFerias?) {
        coEvery { periodoRepo.buscarPorInicio(1, ciclo.inicioAquisitivo) } returns c
    }

    private fun faltas(dias: Int) = Ausencia(
        id = 50, empregoId = 1, tipo = TipoAusencia.Falta.Injustificada,
        dataInicio = LocalDate.of(2022, 6, 1), dataFim = LocalDate.of(2022, 6, 1).plusDays(dias - 1L)
    )

    private fun preparar(existentes: List<Ausencia> = emptyList()) {
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns existentes
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns existentes
    }

    private fun capturarSalvar(): io.mockk.CapturingSlot<CicloFerias> {
        val s = slot<CicloFerias>()
        coEvery { periodoRepo.salvar(capture(s)) } answers { s.captured.copy(id = s.captured.id ?: 7) }
        return s
    }

    @Test fun `vender 10 de 30 grava o ciclo`() = runTest {
        preparar(); val s = capturarSalvar()
        val r = useCase(ciclo, 10, null, hoje)
        assertThat(r).isInstanceOf(ResultadoVenda.Sucesso::class.java)
        assertThat(s.captured.diasVendidos).isEqualTo(10)
    }

    @Test fun `vender 11 de 30 e recusado e nada e gravado`() = runTest {
        preparar()
        val r = useCase(ciclo, 11, null, hoje)
        assertThat((r as ResultadoVenda.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.VENDA_EXCEDE_LIMITE)
        coVerify(exactly = 0) { periodoRepo.salvar(any()) }
    }

    @Test fun `vender 8 de 24 com faltasAjuste 10 e aceito`() = runTest {
        preparar(); capturarSalvar()
        val r = useCase(ciclo.copy(faltasAjuste = 10), 8, null, hoje)
        assertThat(r).isInstanceOf(ResultadoVenda.Sucesso::class.java)
    }

    @Test fun `pedido fora do prazo devolve aviso e grava`() = runTest {
        preparar(); val s = capturarSalvar()
        val r = useCase(ciclo, 10, ciclo.fimAquisitivo.minusDays(5), hoje)
        assertThat(r).isInstanceOf(ResultadoVenda.Aviso::class.java)
        assertThat((r as ResultadoVenda.Aviso).validacao.codigo).isEqualTo(CodigoValidacaoFerias.VENDA_FORA_DO_PRAZO)
        assertThat(s.captured.diasVendidos).isEqualTo(10)
        assertThat(s.captured.vendaSolicitadaEm).isEqualTo(ciclo.fimAquisitivo.minusDays(5))
    }

    @Test fun `vender 10 quando ja ha 25 dias marcados excede o direito`() = runTest {
        preparar(listOf(Ausencia(id = 1, empregoId = 1, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2024, 1, 1), dataFim = LocalDate.of(2024, 1, 25), periodoAquisitivoId = 7)))
        val r = useCase(ciclo, 10, null, hoje)
        assertThat((r as ResultadoVenda.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.EXCEDE_DIREITO)
        coVerify(exactly = 0) { periodoRepo.salvar(any()) }
    }

    @Test fun `ciclo derivado e gravado e o resultado traz o id`() = runTest {
        persistido(null)
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns emptyList()
        val s = capturarSalvar()
        val r = useCase(ciclo.copy(id = null), 10, null, hoje)
        assertThat(s.captured.id).isNull()
        assertThat((r as ResultadoVenda.Sucesso).ciclo.id).isEqualTo(7L)
    }

    @Test fun `salvar lancando excecao devolve erro`() = runTest {
        preparar()
        coEvery { periodoRepo.salvar(any()) } throws IllegalStateException("ciclo não existe mais")
        val r = useCase(ciclo, 10, null, hoje)
        assertThat(r).isInstanceOf(ResultadoVenda.Erro::class.java)
    }

    @Test fun `oito faltas automaticas limitam a venda a 8 dias`() = runTest {
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns listOf(faltas(8)) // direito 24
        capturarSalvar()
        val r9 = useCase(ciclo, 9, null, hoje)
        assertThat((r9 as ResultadoVenda.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.VENDA_EXCEDE_LIMITE)
        assertThat(useCase(ciclo, 8, null, hoje)).isInstanceOf(ResultadoVenda.Sucesso::class.java)
    }

    @Test fun `ajuste manual zero prevalece sobre as faltas reais`() = runTest {
        persistido(ciclo.copy(faltasAjuste = 0))
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns emptyList()
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns listOf(faltas(8))
        capturarSalvar()
        assertThat(useCase(ciclo, 10, null, hoje)).isInstanceOf(ResultadoVenda.Sucesso::class.java)
    }

    @Test fun `grava sobre o ciclo persistido preservando campos que a tela nao conhece`() = runTest {
        persistido(ciclo.copy(faltasAjuste = 10)) // a tela ainda mostra sem ajuste
        preparar(); val s = capturarSalvar()
        assertThat(useCase(ciclo, 8, null, hoje)).isInstanceOf(ResultadoVenda.Sucesso::class.java)
        assertThat(s.captured.faltasAjuste).isEqualTo(10)
    }

    @Test fun `ciclo ignorado e recusado com mensagem`() = runTest {
        persistido(ciclo.copy(ignorado = true))
        val r = useCase(ciclo, 10, null, hoje)
        assertThat((r as ResultadoVenda.Erro).mensagem).startsWith("Este ciclo está ignorado")
        coVerify(exactly = 0) { periodoRepo.salvar(any()) }
    }

    @Test fun `ciclo removido devolve erro`() = runTest {
        persistido(null)
        val r = useCase(ciclo, 10, null, hoje)
        assertThat((r as ResultadoVenda.Erro).mensagem).contains("não existe mais")
    }

    @Test fun `RuntimeException de banco ao salvar devolve erro sem propagar`() = runTest {
        preparar()
        coEvery { periodoRepo.salvar(any()) } throws RuntimeException("constraint")
        assertThat(useCase(ciclo, 10, null, hoje)).isInstanceOf(ResultadoVenda.Erro::class.java)
    }
}
