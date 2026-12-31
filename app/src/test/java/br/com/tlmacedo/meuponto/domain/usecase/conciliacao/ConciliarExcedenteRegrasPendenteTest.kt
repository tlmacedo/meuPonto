package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.repository.ResultadoReversao
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Regras do pendente (D) e caminhos de falha inesperada do repositório (sem vazar detalhe). */
class ConciliarExcedenteRegrasPendenteTest {
    private val dia15 = LocalDate.of(2026, 10, 15)
    private val dia16 = LocalDate.of(2026, 10, 16)
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao(banco = 600)
    private val useCase = ConciliarExcedenteUseCase(repo, ctx)
    private val divergencia = CalcularDivergenciaDiaUseCase(repo, ctx)

    private fun pendenteExcedido(pedido: Int, pendente: Int) =
        "A decisão ($pedido min) é maior que o excedente pendente do dia ($pendente min)."

    private fun decisao(
        tipo: TipoMovimentoConciliacao, min: Int, competencia: String? = null,
        categoria: CategoriaHora = CategoriaHora.DIURNA
    ) = DecisaoConciliacao(categoria, tipo, min, "j", competencia)

    private suspend fun aplicar(emprego: Long, data: LocalDate, vararg d: DecisaoConciliacao) =
        useCase.aplicar(useCase.previa(emprego, data, d.toList()).getOrThrow())

    @Test fun pendente_nunca_e_negativo_dentro_do_aplicar() = runTest {
        ctx.dia(dia15, 0, 100)
        aplicar(1L, dia15, decisao(TipoMovimentoConciliacao.PAGO, 100)).getOrThrow()
        val previaRestituir = useCase.previa(1L, dia15, listOf(decisao(TipoMovimentoConciliacao.RESTITUIDO, 1)))
        assertEquals(pendenteExcedido(1, 0), previaRestituir.fraseDaFalha())

        // O retido cai para 40 com PAGO 100 já gravado: pendente = max(0, 40 - 100) = 0, nunca "-60 min".
        ctx.dia(dia15, 0, 40)
        val r = useCase.aplicar(
            // Prévia montada antes da queda do retido.
            ConciliarExcedenteUseCase(repo, FakeContextoConciliacao().also { it.dia(dia15, 0, 500) })
                .previa(1L, dia15, listOf(decisao(TipoMovimentoConciliacao.RESTITUIDO, 1))).getOrThrow()
        )
        assertEquals(pendenteExcedido(1, 0), r.fraseDaFalha())
        assertEquals(1, repo.movimentos.size)
    }

    @Test fun retido_aumentando_entre_previa_e_aplicar_aplica_com_sucesso() = runTest {
        ctx.dia(dia15, 0, 100)
        val previa = useCase.previa(1L, dia15, listOf(decisao(TipoMovimentoConciliacao.RESTITUIDO, 80))).getOrThrow()
        ctx.dia(dia15, 0, 300)

        useCase.aplicar(previa).getOrThrow()

        assertEquals(1, repo.movimentos.size)
        assertEquals(80, repo.ajustes.ajustes.single().minutos)
    }

    @Test fun pago_e_restituido_misturados_consomem_o_mesmo_pendente() = runTest {
        ctx.dia(dia15, 0, 100)
        assertEquals(
            pendenteExcedido(110, 100),
            useCase.previa(
                1L, dia15,
                listOf(decisao(TipoMovimentoConciliacao.PAGO, 60), decisao(TipoMovimentoConciliacao.RESTITUIDO, 50))
            ).fraseDaFalha()
        )
        aplicar(1L, dia15, decisao(TipoMovimentoConciliacao.PAGO, 60), decisao(TipoMovimentoConciliacao.RESTITUIDO, 40)).getOrThrow()
        assertEquals(0, divergencia(1L, dia15).getOrThrow().retidoPendenteMin)
        assertEquals(
            pendenteExcedido(1, 0),
            useCase.previa(1L, dia15, listOf(decisao(TipoMovimentoConciliacao.RESTITUIDO, 1, "outra"))).fraseDaFalha()
        )
    }

    @Test fun diurna_e_noturna_dividem_o_mesmo_pendente_do_dia() = runTest {
        ctx.dia(dia15, 0, 100)
        assertEquals(
            pendenteExcedido(110, 100),
            useCase.previa(
                1L, dia15,
                listOf(
                    decisao(TipoMovimentoConciliacao.RESTITUIDO, 60, categoria = CategoriaHora.DIURNA),
                    decisao(TipoMovimentoConciliacao.RESTITUIDO, 50, categoria = CategoriaHora.NOTURNA)
                )
            ).fraseDaFalha()
        )
        aplicar(
            1L, dia15,
            decisao(TipoMovimentoConciliacao.RESTITUIDO, 60, categoria = CategoriaHora.DIURNA),
            decisao(TipoMovimentoConciliacao.RESTITUIDO, 40, categoria = CategoriaHora.NOTURNA)
        ).getOrThrow()
        assertEquals(2, repo.movimentos.size)
        assertEquals(0, divergencia(1L, dia15).getOrThrow().retidoPendenteMin)
    }

    @Test fun dois_empregos_e_dois_dias_vizinhos_nao_vazam_chave_nem_pendente() = runTest {
        ctx.dia(dia15, 0, 100)
        ctx.dia(dia16, 0, 100)
        val mesmaDecisao = decisao(TipoMovimentoConciliacao.RESTITUIDO, 100, "2026-10")

        aplicar(1L, dia15, mesmaDecisao).getOrThrow()
        aplicar(2L, dia15, mesmaDecisao).getOrThrow() // outro emprego, mesma decisão e dia: chave distinta
        aplicar(1L, dia16, mesmaDecisao).getOrThrow() // dia vizinho, mesmo emprego: chave distinta

        assertEquals(3, repo.movimentos.size)
        assertEquals(3, repo.movimentos.map { it.chaveIdempotencia }.toSet().size)
        assertEquals(300, repo.ajustes.ajustes.sumOf { it.minutos })
        assertEquals(0, divergencia(1L, dia15).getOrThrow().retidoPendenteMin)
        assertEquals(0, divergencia(2L, dia15).getOrThrow().retidoPendenteMin)
        assertEquals(0, divergencia(1L, dia16).getOrThrow().retidoPendenteMin)
        // Um emprego sem movimentos nesse dia continua com o pendente cheio.
        assertEquals(100, divergencia(3L, dia16).getOrThrow().retidoPendenteMin)
    }

    @Test fun decisao_duplicada_e_sinalizada_na_previa() = runTest {
        ctx.dia(dia15, 0, 100)
        val d = decisao(TipoMovimentoConciliacao.PAGO, 30)

        val comDuplicata = useCase.previa(1L, dia15, listOf(d, d, d)).getOrThrow()
        val semDuplicata = useCase.previa(1L, dia15, listOf(d)).getOrThrow()

        assertEquals(2, comDuplicata.decisoesDuplicadasIgnoradas)
        assertEquals(1, comDuplicata.movimentos.size)
        assertEquals(0, semDuplicata.decisoesDuplicadasIgnoradas)
        assertFalse(comDuplicata.jaAplicado)
    }

    // ---- falha inesperada do repositório: mensagem genérica, sem vazar detalhe ----

    private val detalhe = "SQLITE_CORRUPT: tabela conciliacao_movimento"

    private fun assertGenerica(esperada: String, r: Result<*>) {
        assertEquals(esperada, r.fraseDaFalha())
        assertFalse(r.fraseDaFalha()!!.contains("SQLITE"))
        assertTrue(r.exceptionOrNull()!!.cause is IllegalStateException) // a causa fica só como `cause`/log
    }

    @Test fun falha_inesperada_do_repositorio_em_previa_aplicar_reverter_e_divergencia() = runTest {
        val quebrado = mockk<ConciliacaoRepository>()
        coEvery { quebrado.listarMovimentosDoDia(any(), any()) } throws IllegalStateException(detalhe)
        coEvery { quebrado.aplicarMovimentos(any(), any(), any(), any()) } throws IllegalStateException(detalhe)
        coEvery { quebrado.reverterMovimento(any(), any(), any()) } throws IllegalStateException(detalhe)
        coEvery { quebrado.listarExtratoDoDia(any(), any()) } throws IllegalStateException(detalhe)
        ctx.dia(dia15, 0, 100)
        val uc = ConciliarExcedenteUseCase(quebrado, ctx)
        val previaValida = ConciliarExcedenteUseCase(repo, ctx)
            .previa(1L, dia15, listOf(decisao(TipoMovimentoConciliacao.PAGO, 10))).getOrThrow()

        assertGenerica(
            "Não foi possível calcular a prévia da conciliação.",
            uc.previa(1L, dia15, listOf(decisao(TipoMovimentoConciliacao.PAGO, 10)))
        )
        assertGenerica("Não foi possível aplicar a conciliação.", uc.aplicar(previaValida))
        assertGenerica("Não foi possível reverter a conciliação.", ReverterConciliacaoUseCase(quebrado)(1L, "erro"))
        assertGenerica("Não foi possível calcular a divergência do dia.", CalcularDivergenciaDiaUseCase(quebrado, ctx)(1L, dia15))
    }

    @Test fun falha_com_frase_de_outro_assunto_na_gravacao_vira_a_generica_da_conciliacao() = runTest {
        val deOutroAssunto = FalhaDominio(TextoAusencia.ID_INVALIDO.texto())
        val quebrado = mockk<ConciliacaoRepository>()
        coEvery { quebrado.aplicarMovimentos(any(), any(), any(), any()) } throws deOutroAssunto
        ctx.dia(dia15, 0, 100)
        val previaValida = ConciliarExcedenteUseCase(repo, ctx)
            .previa(1L, dia15, listOf(decisao(TipoMovimentoConciliacao.PAGO, 10))).getOrThrow()

        val r = ConciliarExcedenteUseCase(quebrado, ctx).aplicar(previaValida)

        assertEquals("Não foi possível aplicar a conciliação.", r.fraseDaFalha())
        assertEquals(deOutroAssunto, r.exceptionOrNull()!!.cause)
    }

    @Test fun reversao_ja_revertida_e_sucesso_explicito_sem_novo_ajuste() = runTest {
        val repoMock = mockk<ConciliacaoRepository>()
        coEvery { repoMock.reverterMovimento(7L, any(), any()) } returns ResultadoReversao.JA_REVERTIDO

        val r = ReverterConciliacaoUseCase(repoMock)(7L, "erro")

        assertTrue(r.isSuccess)
        coVerify(exactly = 1) { repoMock.reverterMovimento(7L, any(), any()) }
    }

    @Test fun reversao_calcula_o_inverso_a_partir_do_ajuste_lido_pelo_repositorio() = runTest {
        ctx.dia(dia15, 0, 100)
        aplicar(1L, dia15, decisao(TipoMovimentoConciliacao.RESTITUIDO, 70)).getOrThrow()

        ReverterConciliacaoUseCase(repo)(repo.movimentos.single().id, "lançamento errado").getOrThrow()

        val inverso = repo.ajustes.ajustes.last()
        assertEquals(-70, inverso.minutos)
        assertEquals("Reversão de conciliação: lançamento errado", inverso.justificativa)
        assertEquals(dia15, inverso.data)
    }
}
