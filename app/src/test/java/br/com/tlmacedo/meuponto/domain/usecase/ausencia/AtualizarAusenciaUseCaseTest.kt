package br.com.tlmacedo.meuponto.domain.usecase.ausencia

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.AtualizarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoAtualizarAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ResultadoValidacaoSobreposicao
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ValidarSobreposicaoAusenciaUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class AtualizarAusenciaUseCaseTest {
    private val ausenciaRepo = mockk<AusenciaRepository>()
    private val sobreposicao = mockk<ValidarSobreposicaoAusenciaUseCase>()
    private val periodoRepo = mockk<PeriodoAquisitivoRepository>()
    private val useCase = AtualizarAusenciaUseCase(ausenciaRepo, sobreposicao, periodoRepo)

    private val ciclo = CicloFerias(
        id = 7, empregoId = 1, numero = 1,
        inicioAquisitivo = LocalDate.of(2022, 3, 15), fimAquisitivo = LocalDate.of(2023, 3, 14),
        fimConcessivo = LocalDate.of(2024, 3, 14)
    )
    private val propria = Ausencia(
        id = 1, empregoId = 1, tipo = TipoAusencia.Ferias,
        dataInicio = LocalDate.of(2024, 1, 1), dataFim = LocalDate.of(2024, 1, 14), periodoAquisitivoId = 7 // 14 dias
    )
    private val outra = Ausencia(
        id = 2, empregoId = 1, tipo = TipoAusencia.Ferias,
        dataInicio = LocalDate.of(2024, 2, 1), dataFim = LocalDate.of(2024, 2, 16), periodoAquisitivoId = 7 // 16 dias
    )

    private fun preparar(existente: Ausencia) {
        coEvery { ausenciaRepo.buscarPorId(existente.id) } returns existente
        coEvery { sobreposicao(any(), any(), any(), any()) } returns ResultadoValidacaoSobreposicao.SemSobreposicao
        coEvery { ausenciaRepo.atualizar(any()) } returns Unit
    }

    private fun prepararCiclo() {
        coEvery { periodoRepo.listar(1) } returns listOf(ciclo)
        coEvery { ausenciaRepo.buscarFeriasDoPeriodo(7) } returns listOf(propria, outra)
        coEvery { ausenciaRepo.buscarAtivasPorEmprego(1) } returns listOf(propria, outra)
    }

    @Test fun `editar periodo de 14 para 4 dias existindo outro de 16 e recusado`() = runTest {
        preparar(propria); prepararCiclo()
        val r = useCase(propria.copy(dataFim = LocalDate.of(2024, 1, 4)))
        r as ResultadoAtualizarAusencia.Erro
        assertThat(r.mensagem).contains("nenhum pode ter menos de 5 dias")
        coVerify(exactly = 0) { ausenciaRepo.atualizar(any()) }
    }

    @Test fun `editar ferias sem mudar as datas continua funcionando`() = runTest {
        preparar(propria); prepararCiclo()
        val r = useCase(propria.copy(observacao = "nova obs"))
        assertThat(r).isInstanceOf(ResultadoAtualizarAusencia.Sucesso::class.java)
        coVerify(exactly = 1) { ausenciaRepo.atualizar(any()) }
    }

    @Test fun `ausencia que nao e ferias nao consulta o ciclo`() = runTest {
        val folga = Ausencia(id = 9, empregoId = 1, tipo = TipoAusencia.Folga, dataInicio = LocalDate.of(2024, 5, 5))
        preparar(folga)
        val r = useCase(folga.copy(observacao = "x"))
        assertThat(r).isInstanceOf(ResultadoAtualizarAusencia.Sucesso::class.java)
        coVerify(exactly = 0) { periodoRepo.listar(any()) }
        coVerify(exactly = 0) { ausenciaRepo.buscarFeriasDoPeriodo(any()) }
    }

    @Test fun `ferias sem vinculo com ciclo nao consulta o ciclo`() = runTest {
        val solta = propria.copy(periodoAquisitivoId = null)
        preparar(solta)
        val r = useCase(solta.copy(dataFim = LocalDate.of(2024, 1, 4)))
        assertThat(r).isInstanceOf(ResultadoAtualizarAusencia.Sucesso::class.java)
        coVerify(exactly = 0) { periodoRepo.listar(any()) }
    }
}
