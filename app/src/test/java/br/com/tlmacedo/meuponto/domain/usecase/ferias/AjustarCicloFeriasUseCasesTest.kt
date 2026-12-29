package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias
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

    init {
        coEvery { periodoRepo.buscarPorInicio(1, ciclo.inicioAquisitivo) } returns ciclo
    }

    private fun persistido(c: CicloFerias?) {
        coEvery { periodoRepo.buscarPorInicio(1, ciclo.inicioAquisitivo) } returns c
    }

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
        // A falha leva a chave da ação e a causa como argumento (a frase é conferida no teste de fidelidade).
        val falha = IgnorarCicloUseCase(periodoRepo)(ciclo, null).exceptionOrNull() as FalhaDominio
        assertThat(falha.texto).isEqualTo(TextoFerias.FALHA_SALVAR_CICLO.texto("ciclo não existe mais"))
        assertThat(IgnorarCicloUseCase(periodoRepo)(ciclo, null).isFailure).isTrue()
        assertThat(ReativarCicloUseCase(periodoRepo)(ciclo).isFailure).isTrue()
        assertThat(AjustarFaltasCicloUseCase(periodoRepo)(ciclo, 3).isFailure).isTrue()
    }

    @Test fun `ignorar ciclo derivado ja gravado preserva dias vendidos e usa o id gravado`() = runTest {
        persistido(ciclo.copy(diasVendidos = 10))
        val s = capturarSalvar()
        IgnorarCicloUseCase(periodoRepo)(ciclo.copy(id = null), "x").getOrThrow()
        assertThat(s.captured.diasVendidos).isEqualTo(10)
        assertThat(s.captured.id).isEqualTo(7L)
        assertThat(s.captured.ignorado).isTrue()
    }

    @Test fun `reativar logo apos ignorar com o mesmo objeto em memoria nao duplica nem lanca`() = runTest {
        var gravado: CicloFerias? = null
        coEvery { periodoRepo.buscarPorInicio(1, ciclo.inicioAquisitivo) } answers { gravado }
        val s = slot<CicloFerias>()
        coEvery { periodoRepo.salvar(capture(s)) } answers {
            if (s.captured.id == null && gravado != null) throw RuntimeException("UNIQUE constraint failed")
            gravado = s.captured.copy(id = 7); gravado!!
        }
        val emMemoria = ciclo.copy(id = null)
        assertThat(IgnorarCicloUseCase(periodoRepo)(emMemoria, "m").isSuccess).isTrue()
        assertThat(ReativarCicloUseCase(periodoRepo)(emMemoria).isSuccess).isTrue()
        assertThat(gravado!!.ignorado).isFalse()
    }

    @Test fun `ajustar faltas depois de vender preserva a venda`() = runTest {
        persistido(ciclo.copy(diasVendidos = 10))
        val s = capturarSalvar()
        AjustarFaltasCicloUseCase(periodoRepo)(ciclo, 3).getOrThrow() // tela ainda com diasVendidos = 0
        assertThat(s.captured.diasVendidos).isEqualTo(10)
        assertThat(s.captured.faltasAjuste).isEqualTo(3)
    }

    @Test fun `ciclo removido devolve falha sem gravar`() = runTest {
        persistido(null)
        val falha = IgnorarCicloUseCase(periodoRepo)(ciclo, null).exceptionOrNull() as FalhaDominio
        assertThat(falha.texto).isEqualTo(TextoFerias.CICLO_INEXISTENTE.texto())
        assertThat(IgnorarCicloUseCase(periodoRepo)(ciclo, null).isFailure).isTrue()
        assertThat(ReativarCicloUseCase(periodoRepo)(ciclo).isFailure).isTrue()
        assertThat(AjustarFaltasCicloUseCase(periodoRepo)(ciclo, 1).isFailure).isTrue()
        coVerify(exactly = 0) { periodoRepo.salvar(any()) }
    }

    @Test fun `RuntimeException de banco vira falha sem propagar`() = runTest {
        persistido(null)
        coEvery { periodoRepo.salvar(any()) } throws RuntimeException("constraint")
        assertThat(IgnorarCicloUseCase(periodoRepo)(ciclo.copy(id = null), null).isFailure).isTrue()
        assertThat(ReativarCicloUseCase(periodoRepo)(ciclo.copy(id = null)).isFailure).isTrue()
        assertThat(AjustarFaltasCicloUseCase(periodoRepo)(ciclo.copy(id = null), 2).isFailure).isTrue()
    }

    private fun feriasSolta(id: Long, ini: LocalDate, dias: Int) = Ausencia(
        id = id, empregoId = 1, tipo = TipoAusencia.Ferias,
        dataInicio = ini, dataFim = ini.plusDays(dias - 1L)
    )

    private fun vincular() = VincularFeriasAoCicloUseCase(periodoRepo, ausenciaRepo)

    private fun prepararVinculo(solta: Ausencia, doCiclo: List<Ausencia> = emptyList()) {
        coEvery { ausenciaRepo.buscarPorId(solta.id) } returns solta
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns doCiclo
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns doCiclo + solta
        coEvery { ausenciaRepo.atualizar(any()) } returns Unit
    }

    @Test fun `vincular valido copia o par de datas do ciclo para a ausencia`() = runTest {
        val solta = feriasSolta(3, LocalDate.of(2024, 1, 1), 14)
        prepararVinculo(solta)
        val s = slot<Ausencia>()
        coEvery { ausenciaRepo.atualizar(capture(s)) } returns Unit
        val r = vincular()(3, ciclo)
        assertThat(r).isInstanceOf(ResultadoVinculo.Sucesso::class.java)
        assertThat(s.captured.periodoAquisitivoId).isEqualTo(7L)
        assertThat(s.captured.dataInicioPeriodoAquisitivo).isEqualTo(ciclo.inicioAquisitivo)
        assertThat(s.captured.dataFimPeriodoAquisitivo).isEqualTo(ciclo.fimAquisitivo)
    }

    @Test fun `vincular grava o ciclo derivado antes`() = runTest {
        val solta = feriasSolta(3, LocalDate.of(2024, 1, 1), 14)
        prepararVinculo(solta)
        persistido(null)
        capturarSalvar()
        val s = slot<Ausencia>()
        coEvery { ausenciaRepo.atualizar(capture(s)) } returns Unit
        val r = vincular()(3, ciclo.copy(id = null))
        assertThat(r).isInstanceOf(ResultadoVinculo.Sucesso::class.java)
        assertThat(s.captured.periodoAquisitivoId).isEqualTo(7L)
    }

    @Test fun `vincular recusa excesso de dias sem gravar`() = runTest {
        val solta = feriasSolta(3, LocalDate.of(2024, 6, 1), 20)
        prepararVinculo(solta, listOf(feriasSolta(1, LocalDate.of(2024, 1, 1), 20)))
        val r = vincular()(3, ciclo)
        assertThat((r as ResultadoVinculo.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.EXCEDE_DIREITO)
        coVerify(exactly = 0) { ausenciaRepo.atualizar(any()) }
    }

    @Test fun `vincular recusa o quarto periodo`() = runTest {
        val solta = feriasSolta(4, LocalDate.of(2024, 8, 1), 5)
        prepararVinculo(solta, listOf(
            feriasSolta(1, LocalDate.of(2024, 1, 1), 14),
            feriasSolta(2, LocalDate.of(2024, 3, 1), 5),
            feriasSolta(3, LocalDate.of(2024, 5, 1), 5)
        ))
        val r = vincular()(4, ciclo)
        assertThat((r as ResultadoVinculo.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.MAXIMO_PERIODOS)
    }

    @Test fun `vincular recusa sobreposicao com as ferias do ciclo`() = runTest {
        val solta = feriasSolta(3, LocalDate.of(2024, 1, 10), 10)
        prepararVinculo(solta, listOf(feriasSolta(1, LocalDate.of(2024, 1, 1), 14)))
        val r = vincular()(3, ciclo)
        assertThat((r as ResultadoVinculo.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.SOBREPOSICAO)
    }

    @Test fun `vincular considera a venda gravada do ciclo`() = runTest {
        persistido(ciclo.copy(diasVendidos = 10))
        val solta = feriasSolta(3, LocalDate.of(2024, 1, 1), 25)
        prepararVinculo(solta)
        val r = vincular()(3, ciclo)
        assertThat((r as ResultadoVinculo.Recusado).validacao.codigo).isEqualTo(CodigoValidacaoFerias.EXCEDE_DIREITO)
    }

    @Test fun `vincular devolve erro se a ausencia nao existe ou nao e ferias`() = runTest {
        coEvery { ausenciaRepo.buscarPorId(3) } returns null
        coEvery { ausenciaRepo.buscarPorId(4) } returns Ausencia(id = 4, empregoId = 1, tipo = TipoAusencia.Folga,
            dataInicio = LocalDate.of(2024, 1, 1))
        assertThat(vincular()(3, ciclo)).isInstanceOf(ResultadoVinculo.Erro::class.java)
        assertThat(vincular()(4, ciclo)).isInstanceOf(ResultadoVinculo.Erro::class.java)
        coVerify(exactly = 0) { ausenciaRepo.atualizar(any()) }
    }

    @Test fun `vincular devolve erro quando o ciclo gravado nao existe mais`() = runTest {
        prepararVinculo(feriasSolta(3, LocalDate.of(2024, 1, 1), 10))
        persistido(null)
        val r = vincular()(3, ciclo)
        assertThat((r as ResultadoVinculo.Erro).texto).isEqualTo(TextoFerias.CICLO_INEXISTENTE.texto())
        coVerify(exactly = 0) { ausenciaRepo.atualizar(any()) }
    }

    @Test fun `vincular devolve erro e nao atualiza quando salvar lanca excecao`() = runTest {
        prepararVinculo(feriasSolta(3, LocalDate.of(2024, 1, 1), 10))
        persistido(null)
        coEvery { periodoRepo.salvar(any()) } throws RuntimeException("constraint")
        val r = vincular()(3, ciclo.copy(id = null))
        assertThat(r).isInstanceOf(ResultadoVinculo.Erro::class.java)
        coVerify(exactly = 0) { ausenciaRepo.atualizar(any()) }
    }
}
