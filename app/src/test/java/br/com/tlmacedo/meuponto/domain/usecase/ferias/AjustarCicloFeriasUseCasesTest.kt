package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class AjustarCicloFeriasUseCasesTest {
    private val periodoRepo = mockk<PeriodoAquisitivoRepository>()
    private val configRepo = mockk<ConfiguracaoFeriasRepository>()
    private val ausenciaRepo = mockk<AusenciaRepository>()

    private val ciclo = CicloFerias(
        id = 7, empregoId = 1, numero = 1,
        inicioAquisitivo = LocalDate.of(2022, 3, 15), fimAquisitivo = LocalDate.of(2023, 3, 14),
        fimConcessivo = LocalDate.of(2024, 3, 14)
    )

    private fun capturarSalvar(): io.mockk.CapturingSlot<CicloFerias> {
        val s = slot<CicloFerias>()
        coEvery { periodoRepo.salvar(capture(s)) } answers { s.captured.copy(id = s.captured.id ?: 7) }
        return s
    }

    @Test fun `ignorar grava ignorado e motivo, motivo em branco vira nulo`() = runTest {
        val s = capturarSalvar()
        val ok = IgnorarCicloUseCase(periodoRepo)(ciclo, "emprego anterior")
        assertThat(ok.getOrThrow().ignorado).isTrue()
        assertThat(s.captured.motivoIgnorado).isEqualTo("emprego anterior")
        IgnorarCicloUseCase(periodoRepo)(ciclo, "   ")
        assertThat(s.captured.motivoIgnorado).isNull()
    }

    @Test fun `reativar limpa ignorado e motivo`() = runTest {
        val s = capturarSalvar()
        val r = ReativarCicloUseCase(periodoRepo)(ciclo.copy(ignorado = true, motivoIgnorado = "x"))
        assertThat(r.isSuccess).isTrue()
        assertThat(s.captured.ignorado).isFalse()
        assertThat(s.captured.motivoIgnorado).isNull()
    }

    @Test fun `ponto de corte preserva os demais campos da configuracao`() = runTest {
        val cfg = ConfiguracaoFerias(1, avisoPrazoVenda = true, antecedenciaConcessivoDias = 60)
        coEvery { configRepo.obter(1) } returns cfg
        val s = slot<ConfiguracaoFerias>()
        coEvery { configRepo.salvar(capture(s)) } returns Unit
        val data = LocalDate.of(2025, 3, 15)
        DefinirPontoDeCorteUseCase(configRepo)(1, data)
        assertThat(s.captured).isEqualTo(cfg.copy(controlarAPartirDe = data))
        DefinirPontoDeCorteUseCase(configRepo)(1, null)
        assertThat(s.captured.controlarAPartirDe).isNull()
    }

    @Test fun `ajustar faltas aceita nulo e trava negativos em zero`() = runTest {
        val s = capturarSalvar()
        val uc = AjustarFaltasCicloUseCase(periodoRepo)
        uc(ciclo.copy(faltasAjuste = 4), null)
        assertThat(s.captured.faltasAjuste).isNull()
        uc(ciclo, -3)
        assertThat(s.captured.faltasAjuste).isEqualTo(0)
        uc(ciclo, 12)
        assertThat(s.captured.faltasAjuste).isEqualTo(12)
    }

    @Test fun `ignorar reativar e ajustar devolvem falha quando salvar lanca excecao`() = runTest {
        coEvery { periodoRepo.salvar(any()) } throws IllegalStateException("ciclo não existe mais")
        assertThat(IgnorarCicloUseCase(periodoRepo)(ciclo, null).isFailure).isTrue()
        assertThat(ReativarCicloUseCase(periodoRepo)(ciclo).isFailure).isTrue()
        assertThat(AjustarFaltasCicloUseCase(periodoRepo)(ciclo, 3).isFailure).isTrue()
    }

    @Test fun `vincular copia o par de datas do ciclo para a ausencia`() = runTest {
        val ferias = Ausencia(id = 3, empregoId = 1, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2024, 1, 1), dataFim = LocalDate.of(2024, 1, 10))
        coEvery { ausenciaRepo.buscarPorId(3) } returns ferias
        coEvery { periodoRepo.listar(1) } returns listOf(ciclo)
        val s = slot<Ausencia>()
        coEvery { ausenciaRepo.atualizar(capture(s)) } returns Unit
        assertThat(VincularFeriasAoCicloUseCase(periodoRepo, ausenciaRepo)(3, ciclo)).isTrue()
        assertThat(s.captured.periodoAquisitivoId).isEqualTo(7L)
        assertThat(s.captured.dataInicioPeriodoAquisitivo).isEqualTo(ciclo.inicioAquisitivo)
        assertThat(s.captured.dataFimPeriodoAquisitivo).isEqualTo(ciclo.fimAquisitivo)
    }

    @Test fun `vincular grava o ciclo derivado antes`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(3) } returns Ausencia(id = 3, empregoId = 1, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2024, 1, 1))
        capturarSalvar()
        val s = slot<Ausencia>()
        coEvery { ausenciaRepo.atualizar(capture(s)) } returns Unit
        assertThat(VincularFeriasAoCicloUseCase(periodoRepo, ausenciaRepo)(3, ciclo.copy(id = null))).isTrue()
        assertThat(s.captured.periodoAquisitivoId).isEqualTo(7L)
    }

    @Test fun `vincular devolve false se a ausencia nao existe ou nao e ferias`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(3) } returns null
        coEvery { ausenciaRepo.buscarPorId(4) } returns Ausencia(id = 4, empregoId = 1, tipo = TipoAusencia.Folga,
            dataInicio = LocalDate.of(2024, 1, 1))
        val uc = VincularFeriasAoCicloUseCase(periodoRepo, ausenciaRepo)
        assertThat(uc(3, ciclo)).isFalse()
        assertThat(uc(4, ciclo)).isFalse()
        coVerify(exactly = 0) { ausenciaRepo.atualizar(any()) }
    }

    @Test fun `vincular devolve false e nao atualiza quando salvar lanca excecao`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(3) } returns Ausencia(id = 3, empregoId = 1, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2024, 1, 1))
        coEvery { periodoRepo.salvar(any()) } throws IllegalStateException("ciclo não existe mais")
        assertThat(VincularFeriasAoCicloUseCase(periodoRepo, ausenciaRepo)(3, ciclo.copy(id = null))).isFalse()
        coVerify(exactly = 0) { ausenciaRepo.atualizar(any()) }
    }

    @Test fun `vincular devolve false quando o ciclo gravado nao existe mais`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(3) } returns Ausencia(id = 3, empregoId = 1, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2024, 1, 1))
        coEvery { periodoRepo.listar(1) } returns emptyList()
        assertThat(VincularFeriasAoCicloUseCase(periodoRepo, ausenciaRepo)(3, ciclo)).isFalse()
        coVerify(exactly = 0) { ausenciaRepo.atualizar(any()) }
    }
}
