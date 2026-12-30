package br.com.tlmacedo.meuponto.domain.usecase.versaojornada

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.LimitesSimulacao
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.jornada.TextoJornada
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Criar e Atualizar versão: divisor e adicionais da simulação chegam à entidade, null preserva o valor
 * armazenado (Atualizar) e valores fora da faixa falham antes de gravar.
 */
class VersaoJornadaSimulacaoUseCasesTest {

    private val inicio = LocalDate.of(2026, 1, 1)
    private val repo = mockk<VersaoJornadaRepository>(relaxed = true)
    private val horarios = mockk<HorarioDiaSemanaRepository>(relaxed = true)
    private val empregos = mockk<EmpregoRepository>()
    private val criar = CriarVersaoJornadaUseCase(repo, horarios, empregos)
    private val atualizar = AtualizarVersaoJornadaUseCase(repo)

    private fun prepararCriar(): io.mockk.CapturingSlot<VersaoJornada> {
        val emprego = mockk<Emprego>(relaxed = true) { io.mockk.every { id } returns 1L }
        coEvery { empregos.buscarAtivos() } returns listOf(emprego)
        coEvery { repo.buscarPorEmprego(1L) } returns emptyList()
        val gravada = slot<VersaoJornada>()
        coEvery { repo.inserir(capture(gravada)) } returns 7L
        return gravada
    }

    private fun prepararAtualizar(existente: VersaoJornada): io.mockk.CapturingSlot<VersaoJornada> {
        coEvery { repo.buscarPorId(5L) } returns existente
        coEvery { repo.buscarPorEmprego(1L) } returns listOf(existente)
        val gravada = slot<VersaoJornada>()
        coEvery { repo.atualizar(capture(gravada)) } returns Unit
        return gravada
    }

    /** Antes: `VersaoJornadaException.ParametroSimulacaoInvalido`. A frase é conferida em TextosJornadaFidelidadeTest. */
    private val chavesDeSimulacao = setOf(
        TextoJornada.SIMULACAO_DIVISOR_FORA_DA_FAIXA,
        TextoJornada.SIMULACAO_ADICIONAL_HORA_EXTRA_FORA_DA_FAIXA,
        TextoJornada.SIMULACAO_ADICIONAL_NOTURNO_FORA_DA_FAIXA,
    )

    private fun chaveDaFalha(resultado: Result<*>) = (resultado.exceptionOrNull() as? FalhaDominio)?.texto?.chave

    private fun existente() = VersaoJornada(
        id = 5, empregoId = 1, dataInicio = inicio,
        divisorHoraMensal = 220, adicionalHoraExtraPercentual = 60, adicionalNoturnoPercentual = 25
    )

    @Test
    fun `criar grava os tres campos na entidade`() = runTest {
        val gravada = prepararCriar()
        val r = criar(CriarVersaoJornadaUseCase.Params(dataInicio = inicio, divisorHoraMensal = 220, adicionalHoraExtraPercentual = 60, adicionalNoturnoPercentual = 25))
        assertTrue(r.isSuccess)
        assertEquals(220, gravada.captured.divisorHoraMensal)
        assertEquals(60, gravada.captured.adicionalHoraExtraPercentual)
        assertEquals(25, gravada.captured.adicionalNoturnoPercentual)
    }

    @Test
    fun `criar sem informar usa os padroes 200 50 20`() = runTest {
        val gravada = prepararCriar()
        criar(CriarVersaoJornadaUseCase.Params(dataInicio = inicio)).getOrThrow()
        assertEquals(200, gravada.captured.divisorHoraMensal)
        assertEquals(50, gravada.captured.adicionalHoraExtraPercentual)
        assertEquals(20, gravada.captured.adicionalNoturnoPercentual)
    }

    @Test
    fun `criar com valores fora da faixa falha sem gravar`() = runTest {
        prepararCriar()
        val casos = listOf(
            CriarVersaoJornadaUseCase.Params(dataInicio = inicio, divisorHoraMensal = 0),
            CriarVersaoJornadaUseCase.Params(dataInicio = inicio, divisorHoraMensal = 401),
            CriarVersaoJornadaUseCase.Params(dataInicio = inicio, adicionalHoraExtraPercentual = -1),
            CriarVersaoJornadaUseCase.Params(dataInicio = inicio, adicionalHoraExtraPercentual = 301),
            CriarVersaoJornadaUseCase.Params(dataInicio = inicio, adicionalNoturnoPercentual = -1),
            CriarVersaoJornadaUseCase.Params(dataInicio = inicio, adicionalNoturnoPercentual = 301)
        )
        casos.forEach { p ->
            assertTrue("$p", chaveDaFalha(criar(p)) in chavesDeSimulacao)
        }
        coVerify(exactly = 0) { repo.inserir(any()) }
    }

    @Test
    fun `criar aceita os limites da faixa`() = runTest {
        prepararCriar()
        assertTrue(criar(CriarVersaoJornadaUseCase.Params(dataInicio = inicio, divisorHoraMensal = LimitesSimulacao.DIVISOR_MIN, adicionalHoraExtraPercentual = 0, adicionalNoturnoPercentual = 300)).isSuccess)
        assertTrue(criar(CriarVersaoJornadaUseCase.Params(dataInicio = inicio, divisorHoraMensal = LimitesSimulacao.DIVISOR_MAX, adicionalHoraExtraPercentual = 300, adicionalNoturnoPercentual = 0)).isSuccess)
    }

    @Test
    fun `atualizar grava os tres campos informados`() = runTest {
        val gravada = prepararAtualizar(existente())
        atualizar(AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio, divisorHoraMensal = 180, adicionalHoraExtraPercentual = 100, adicionalNoturnoPercentual = 30)).getOrThrow()
        assertEquals(180, gravada.captured.divisorHoraMensal)
        assertEquals(100, gravada.captured.adicionalHoraExtraPercentual)
        assertEquals(30, gravada.captured.adicionalNoturnoPercentual)
    }

    @Test
    fun `atualizar com null preserva os valores armazenados`() = runTest {
        val gravada = prepararAtualizar(existente())
        atualizar(AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio)).getOrThrow()
        assertEquals(220, gravada.captured.divisorHoraMensal)
        assertEquals(60, gravada.captured.adicionalHoraExtraPercentual)
        assertEquals(25, gravada.captured.adicionalNoturnoPercentual)
    }

    @Test
    fun `atualizar com valores fora da faixa falha sem gravar`() = runTest {
        prepararAtualizar(existente())
        val casos = listOf(
            AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio, divisorHoraMensal = 0),
            AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio, divisorHoraMensal = 401),
            AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio, adicionalHoraExtraPercentual = -1),
            AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio, adicionalHoraExtraPercentual = 301),
            AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio, adicionalNoturnoPercentual = -1),
            AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio, adicionalNoturnoPercentual = 301)
        )
        casos.forEach { p ->
            assertTrue("$p", chaveDaFalha(atualizar(p)) in chavesDeSimulacao)
        }
        coVerify(exactly = 0) { repo.atualizar(any()) }
    }

    @Test
    fun `limites compartilhados tem os padroes e faixas documentados`() {
        assertEquals(1..400, LimitesSimulacao.FAIXA_DIVISOR)
        assertEquals(0..300, LimitesSimulacao.FAIXA_PERCENTUAL)
        assertEquals(Triple(200, 50, 20), Triple(LimitesSimulacao.DIVISOR_PADRAO, LimitesSimulacao.ADICIONAL_HORA_EXTRA_PADRAO, LimitesSimulacao.ADICIONAL_NOTURNO_PADRAO))
    }

    @Test
    fun `cada faixa violada devolve a propria chave com minimo, maximo e valor recebido`() = runTest {
        prepararCriar()
        fun texto(r: Result<*>): TextoDominio? = (r.exceptionOrNull() as? FalhaDominio)?.texto
        val divisor = CriarVersaoJornadaUseCase.Params(dataInicio = inicio, divisorHoraMensal = 401)
        val horaExtra = CriarVersaoJornadaUseCase.Params(dataInicio = inicio, adicionalHoraExtraPercentual = -1)
        val noturno = CriarVersaoJornadaUseCase.Params(dataInicio = inicio, adicionalNoturnoPercentual = 301)
        assertEquals(TextoJornada.SIMULACAO_DIVISOR_FORA_DA_FAIXA.texto(1, 400, 401), texto(criar(divisor)))
        assertEquals(
            TextoJornada.SIMULACAO_ADICIONAL_HORA_EXTRA_FORA_DA_FAIXA.texto(0, 300, -1),
            texto(criar(horaExtra))
        )
        assertEquals(
            TextoJornada.SIMULACAO_ADICIONAL_NOTURNO_FORA_DA_FAIXA.texto(0, 300, 301),
            texto(criar(noturno))
        )
    }

    @Test
    fun `sobreposicao falha com o numero e o periodo da versao que conflita, sem gravar`() = runTest {
        prepararCriar()
        val conflitante = existente().copy(numeroVersao = 3, dataFim = LocalDate.of(2026, 6, 30))
        coEvery { repo.buscarPorEmprego(1L) } returns listOf(conflitante)

        val falha = criar(CriarVersaoJornadaUseCase.Params(dataInicio = inicio)).exceptionOrNull() as FalhaDominio

        assertEquals(TextoJornada.SOBREPOSICAO_DATAS.texto(3, conflitante.textoPeriodo), falha.texto)
        coVerify(exactly = 0) { repo.inserir(any()) }
    }

    @Test
    fun `excecao inesperada vira falha com a mensagem crua, ou erro desconhecido, e guarda a causa`() = runTest {
        val causa = IllegalStateException("Banco indisponível")
        coEvery { repo.buscarPorId(5L) } throws causa
        val comMensagem = atualizar(AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio))
            .exceptionOrNull() as FalhaDominio
        assertEquals(TextoJornada.ERRO_COM_MENSAGEM.texto("Banco indisponível"), comMensagem.texto)
        assertEquals(causa, comMensagem.cause)

        coEvery { repo.buscarPorId(5L) } throws IllegalStateException()
        assertEquals(
            TextoJornada.ERRO_DESCONHECIDO.texto(),
            chaveDaFalha(atualizar(AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio)))?.texto()
        )
    }

    @Test
    fun `falha de dominio vinda de dentro mantem a propria frase`() = runTest {
        // Sem isto a tela mostraria a chave técnica ("TextoJornada.UNICA_VERSAO[]"), que é só para log.
        coEvery { repo.buscarPorId(5L) } throws FalhaDominio(TextoJornada.UNICA_VERSAO.texto())
        val falha = atualizar(AtualizarVersaoJornadaUseCase.Params(versaoId = 5, dataInicio = inicio))
            .exceptionOrNull() as FalhaDominio
        assertEquals(TextoJornada.UNICA_VERSAO.texto(), falha.texto)
    }
}
