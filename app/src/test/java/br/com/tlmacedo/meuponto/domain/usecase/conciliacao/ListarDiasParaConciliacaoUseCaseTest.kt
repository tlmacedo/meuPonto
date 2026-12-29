package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ListarDiasParaConciliacaoUseCaseTest {
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao()
    private val useCase = ListarDiasParaConciliacaoUseCase(repo, CalcularDivergenciaDiaUseCase(repo, ctx), Dispatchers.Unconfined)
    private fun d(dia: Int) = LocalDate.of(2026, 10, dia)

    private fun movimento(data: LocalDate, revertido: Boolean = false) = ConciliacaoMovimento(
        id = data.dayOfMonth.toLong(), empregoId = 1L, dataReferencia = data, categoria = CategoriaHora.DIURNA,
        tipo = TipoMovimentoConciliacao.PAGO, minutos = 30, chaveIdempotencia = "k$data", extratoEventoId = null,
        competencia = null, justificativa = "x", ajusteSaldoId = null, criadoEm = LocalDateTime.of(2026, 10, 20, 8, 0),
        revertidoEm = if (revertido) LocalDateTime.of(2026, 10, 21, 8, 0) else null
    )

    @Test
    fun `devolve somente dias com retido divergencia ou movimento ativo`() = runTest {
        ctx.dia(d(13), saldoDiaMinutos = 480, retidoMinutos = 0)        // normal: fora
        ctx.dia(d(14), saldoDiaMinutos = 490, retidoMinutos = 0)        // normal: fora
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 213)      // retido
        ctx.dia(d(16), saldoDiaMinutos = -79, retidoMinutos = 0)        // divergência com extrato
        repo.extrato += extrato(d(16), credito = 0, debito = 100)
        ctx.dia(d(17), saldoDiaMinutos = 480, retidoMinutos = 0)        // só movimento ativo
        repo.movimentos += movimento(d(17))
        ctx.dia(d(18), saldoDiaMinutos = 480, retidoMinutos = 0)        // movimento revertido: fora
        repo.movimentos += movimento(d(18), revertido = true)
        ctx.dia(d(19), saldoDiaMinutos = 100, retidoMinutos = 0)        // extrato sem diferença: fora
        repo.extrato += extrato(d(19), credito = 100)

        val dias = useCase(1L, d(1), d(31)).getOrThrow()

        assertEquals(listOf(d(15), d(16), d(17)), dias.map { it.data })
        val quinze = dias[0]
        assertEquals(213, quinze.retidoPendenteMin)
        assertNull(quinze.oficialMin)
        assertNull(quinze.diferencaMin)
        val dezesseis = dias[1]
        assertTrue(dezesseis.temExtrato)
        assertEquals(-100, dezesseis.oficialMin)
        assertEquals(-21, dezesseis.diferencaMin)
        assertTrue(dias[2].temMovimentos)
    }

    @Test
    fun `periodo invertido falha com mensagem`() = runTest {
        val r = useCase(1L, d(10), d(1))
        assertTrue(r.isFailure)
        assertEquals("O período é inválido: o fim vem antes do início.", r.fraseDaFalha())
    }

    @Test
    fun `faz so uma leitura de extrato e uma de movimentos por dia e nenhuma por periodo`() = runTest {
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 213)

        useCase(1L, d(1), d(31)).getOrThrow()

        // Antes: 2 leituras de extrato + 1 de movimentos por dia, mais 1 consulta de período no total.
        assertEquals(31, repo.leiturasExtratoDia)
        assertEquals(31, repo.leiturasMovimentosDia)
        assertEquals(0, repo.leiturasMovimentosPeriodo)
        assertEquals(31, ctx.leiturasResumo)
    }

    @Test
    fun `movimento desconhecido ativo no dia falha a lista dizendo qual dia`() = runTest {
        repo.datasComMovimentoDesconhecido += d(12)

        val r = useCase(1L, d(1), d(31))

        assertTrue(r.isFailure)
        assertTrue(r.fraseDaFalha()!!.startsWith("Não foi possível calcular o dia 12/10: "))
    }

    @Test
    fun `falha inesperada de leitura de um dia diz qual dia`() = runTest {
        val quebrado = object : ContextoConciliacaoProvider {
            override suspend fun resumoDoDia(empregoId: Long, data: LocalDate): ResumoConciliacaoDia = error("boom")
            override suspend fun bancoAtualMinutos(empregoId: Long) = 0
        }
        val uc = ListarDiasParaConciliacaoUseCase(repo, CalcularDivergenciaDiaUseCase(repo, quebrado), Dispatchers.Unconfined)

        val r = uc(1L, d(3), d(4))

        assertTrue(r.fraseDaFalha()!!.startsWith("Não foi possível calcular o dia 03/10: "))
    }

    @Test
    fun `excecao de argumento do repositorio nao vaza com mensagem crua`() = runTest {
        val repoQuebrado = object : ConciliacaoRepository by repo {
            override suspend fun listarExtratoDoDia(empregoId: Long, data: LocalDate): List<ExtratoOficialEvento> =
                throw IllegalArgumentException("coluna x nula")
        }
        val uc = ListarDiasParaConciliacaoUseCase(repoQuebrado, CalcularDivergenciaDiaUseCase(repoQuebrado, ctx), Dispatchers.Unconfined)

        val r = uc(1L, d(3), d(3))

        assertTrue(r.isFailure)
        assertEquals("Não foi possível calcular o dia 03/10: erro inesperado.", r.fraseDaFalha())
    }

    @Test
    fun `o calculo roda no dispatcher injetado`() = runTest {
        var despachos = 0
        val contador = object : CoroutineDispatcher() {
            override fun dispatch(context: kotlin.coroutines.CoroutineContext, block: Runnable) {
                despachos++
                block.run()
            }
        }
        val uc = ListarDiasParaConciliacaoUseCase(repo, CalcularDivergenciaDiaUseCase(repo, ctx), contador)

        uc(1L, d(1), d(3)).getOrThrow()

        assertTrue(despachos > 0)
    }

    @Test
    fun `movimento desconhecido na leitura do dia falha a lista citando o dia`() = runTest {
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 213)
        repo.datasComMovimentoDesconhecido += d(15)

        val r = useCase(1L, d(14), d(16))

        val e = r.exceptionOrNull()!!
        assertTrue(e.cause is MovimentoConciliacaoDesconhecidoException)
        assertTrue(e.fraseDaFalha()!!.startsWith("Não foi possível calcular o dia 15/10: "))
    }

    @Test
    fun `movimento desconhecido que vem do calculo da divergencia passa pelo caminho getOrElse`() = runTest {
        val calcular = mockk<CalcularDivergenciaDiaUseCase>()
        coEvery { calcular(any(), any(), any(), any()) } returns Result.failure(MovimentoConciliacaoDesconhecidoException())
        val comMock = ListarDiasParaConciliacaoUseCase(repo, calcular, Dispatchers.Unconfined)

        val r = comMock(1L, d(15), d(15))

        val e = r.exceptionOrNull()!!
        assertTrue(e.cause is MovimentoConciliacaoDesconhecidoException)
        assertEquals(
            "Não foi possível calcular o dia 15/10: Há movimentos de conciliação desta data criados por uma versão mais " +
                "nova do app; atualize o app antes de conciliar.",
            e.fraseDaFalha()
        )
    }
}
