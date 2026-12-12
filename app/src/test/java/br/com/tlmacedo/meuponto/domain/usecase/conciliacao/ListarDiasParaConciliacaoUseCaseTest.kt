package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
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
    private val useCase = ListarDiasParaConciliacaoUseCase(repo, CalcularDivergenciaDiaUseCase(repo, ctx))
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
        assertEquals("O período é inválido: o fim vem antes do início.", r.exceptionOrNull()?.message)
    }
}
