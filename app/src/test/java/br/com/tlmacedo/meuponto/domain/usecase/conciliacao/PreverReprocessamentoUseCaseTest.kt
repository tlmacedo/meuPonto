package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class PreverReprocessamentoUseCaseTest {
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao()
    private val prever = PreverReprocessamentoUseCase(repo, ctx, Dispatchers.Unconfined)
    private val conciliar = ConciliarExcedenteUseCase(repo, ctx)
    private fun d(dia: Int) = LocalDate.of(2026, 10, dia)

    private fun movimento(
        data: LocalDate, tipo: TipoMovimentoConciliacao = TipoMovimentoConciliacao.RESTITUIDO, minutos: Int = 213,
        categoria: CategoriaHora = CategoriaHora.DIURNA, revertido: Boolean = false
    ) = ConciliacaoMovimento(
        id = repo.movimentos.size + 1L, empregoId = 1L, dataReferencia = data, categoria = categoria, tipo = tipo,
        minutos = minutos, chaveIdempotencia = "k$data$tipo$minutos", extratoEventoId = null, competencia = null,
        justificativa = "x", ajusteSaldoId = null, criadoEm = LocalDateTime.of(2026, 10, 20, 8, 0),
        revertidoEm = if (revertido) LocalDateTime.of(2026, 10, 21, 8, 0) else null
    )

    @Test
    fun `mudar modo de regra lista os dias afetados`() = runTest {
        // 15/10 foi conciliado inteiro (213) na regra GLOBAL; 16/10 também (60).
        repo.movimentos += movimento(d(15), minutos = 213)
        repo.movimentos += movimento(d(16), minutos = 60)
        // Depois de mudar para POR_CATEGORIA o 15/10 passa a reter 224; o 16/10 segue igual.
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 224)
        ctx.dia(d(16), saldoDiaMinutos = 100, retidoMinutos = 60)

        val dias = prever(1L, d(1), d(31)).getOrThrow()

        assertEquals(listOf(DiaReprocessado(d(15), retidoGravadoMin = 213, retidoAtualMin = 224)), dias)
        assertEquals(11, dias.single().diferencaMin)
    }

    @Test
    fun `nada a reprocessar devolve lista vazia`() = runTest {
        repo.movimentos += movimento(d(15), minutos = 213)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 213)
        // Dia com retido e sem decisão, decisão revertida e tolerância revertida não contam.
        ctx.dia(d(16), saldoDiaMinutos = 0, retidoMinutos = 90)
        repo.movimentos += movimento(d(17), minutos = 50, revertido = true)
        ctx.dia(d(17), saldoDiaMinutos = 0, retidoMinutos = 0)
        repo.movimentos += movimento(d(18), TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, 10, CategoriaHora.TOLERANCIA)
        ctx.dia(d(18), saldoDiaMinutos = 0, retidoMinutos = 0)

        assertTrue(prever(1L, d(1), d(31)).getOrThrow().isEmpty())
    }

    @Test
    fun `decisao pendente e pagamento parcial somam no gravado`() = runTest {
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.PAGO, 100)
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.PENDENTE, 113)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 213) // 100 + 113 = 213: nada mudou
        repo.movimentos += movimento(d(16), TipoMovimentoConciliacao.PAGO, 100)
        ctx.dia(d(16), saldoDiaMinutos = 108, retidoMinutos = 40) // decisões passam do retido

        val dias = prever(1L, d(1), d(31)).getOrThrow()

        assertEquals(listOf(DiaReprocessado(d(16), 100, 40)), dias)
        assertEquals(-60, dias.single().diferencaMin)
    }

    @Test
    fun `reprocessar nao altera movimentos existentes`() = runTest {
        repo.movimentos += movimento(d(15), minutos = 213)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 224)
        val antes = repo.movimentos.toList()

        prever(1L, d(1), d(31)).getOrThrow()

        assertEquals(antes, repo.movimentos.toList())
        assertEquals(0, repo.chamadasAplicar)
        assertEquals(0, repo.chamadasReverter)
        assertTrue(repo.ajustes.ajustes.isEmpty())
    }

    @Test
    fun `confirmar gera ajuste apenas uma vez`() = runTest {
        // Dia afetado: gravado 100 (PAGO), a regra atual retém 224. Confirmar = fluxo de conciliação existente.
        repo.movimentos += movimento(d(15), TipoMovimentoConciliacao.PAGO, 100)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 224)
        assertEquals(1, prever(1L, d(1), d(31)).getOrThrow().size)
        val decisao = DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.RESTITUIDO, 124, "Reprocessamento")

        repeat(2) {
            val previa = conciliar.previa(1L, d(15), listOf(decisao)).getOrThrow()
            conciliar.aplicar(previa).getOrThrow()
        }

        assertEquals(1, repo.ajustes.ajustes.size)
        assertEquals(124, repo.ajustes.ajustes.single().minutos)
        assertEquals(2, repo.movimentos.size) // o PAGO original + uma única restituição
    }

    @Test
    fun `periodo invalido ou longo demais e falha em portugues`() = runTest {
        assertEquals("O período é inválido: o fim vem antes do início.", prever(1L, d(10), d(9)).exceptionOrNull()?.message)
        val longo = prever(1L, d(1), d(1).plusDays(400)).exceptionOrNull()
        assertTrue(longo is IllegalArgumentException && longo.message!!.contains("366"))
    }

    @Test
    fun `falha de um dia falha a lista e cita o dia`() = runTest {
        repo.datasComMovimentoDesconhecido += d(15)

        val falha = prever(1L, d(14), d(16)).exceptionOrNull()

        assertTrue(falha!!.message!!.startsWith("Não foi possível reprocessar o dia 15/10: "))
    }
}
