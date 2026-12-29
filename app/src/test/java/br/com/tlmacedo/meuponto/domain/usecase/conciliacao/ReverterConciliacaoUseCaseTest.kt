package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ChaveConciliacao
import br.com.tlmacedo.meuponto.domain.repository.ResultadoReversao
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReverterConciliacaoUseCaseTest {
    private val dia = LocalDate.of(2026, 10, 15)
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao()
    private val conciliar = ConciliarExcedenteUseCase(repo, ctx)
    private val reverter = ReverterConciliacaoUseCase(repo)

    private suspend fun aplicar(tipo: TipoMovimentoConciliacao, cat: CategoriaHora, min: Int) {
        ctx.dia(dia, 0, 200)
        conciliar.aplicar(conciliar.previa(1L, dia, listOf(DecisaoConciliacao(cat, tipo, min, "j"))).getOrThrow()).getOrThrow()
    }

    @Test fun reverter_gera_ajuste_inverso_e_mantem_historico() = runTest {
        aplicar(TipoMovimentoConciliacao.RESTITUIDO, CategoriaHora.DIURNA, 108)
        val id = repo.movimentos.single().id
        reverter(id, "lançamento errado").getOrThrow()
        assertEquals(listOf(108, -108), repo.ajustes.ajustes.map { it.minutos })
        assertEquals(0, repo.ajustes.ajustes.sumOf { it.minutos })
        val m = repo.movimentos.single() // nada apagado
        assertNotNull(m.revertidoEm)
        assertEquals(108, m.minutos)
    }

    @Test fun reverter_tolerancia_devolve_os_minutos() = runTest {
        aplicar(TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, CategoriaHora.TOLERANCIA, 10)
        reverter(repo.movimentos.single().id, "erro").getOrThrow()
        assertEquals(listOf(-10, 10), repo.ajustes.ajustes.map { it.minutos })
    }

    @Test fun reverter_duas_vezes_e_idempotente() = runTest {
        aplicar(TipoMovimentoConciliacao.RESTITUIDO, CategoriaHora.DIURNA, 50)
        val id = repo.movimentos.single().id
        reverter(id, "erro").getOrThrow()
        assertTrue(reverter(id, "erro de novo").isSuccess)
        assertEquals(2, repo.ajustes.ajustes.size)
    }

    @Test fun reverter_movimento_sem_ajuste_so_carimba() = runTest {
        aplicar(TipoMovimentoConciliacao.PAGO, CategoriaHora.DIURNA, 30)
        reverter(repo.movimentos.single().id, "erro").getOrThrow()
        assertTrue(repo.ajustes.ajustes.isEmpty())
        assertNotNull(repo.movimentos.single().revertidoEm)
    }

    @Test fun reverter_movimento_inexistente_falha() = runTest {
        val r = reverter(999L, "x")
        assertTrue(r.exceptionOrNull() is FalhaDominio)
        assertEquals("Movimento de conciliação não encontrado.", r.fraseDaFalha())
        assertNull(repo.movimentos.firstOrNull())
    }

    @Test fun reverter_sem_justificativa_falha() = runTest {
        aplicar(TipoMovimentoConciliacao.PAGO, CategoriaHora.DIURNA, 30)
        assertEquals("Informe a justificativa da reversão.", reverter(repo.movimentos.single().id, " ").fraseDaFalha())
    }

    @Test fun movimento_revertido_libera_o_pendente() = runTest {
        aplicar(TipoMovimentoConciliacao.PAGO, CategoriaHora.DIURNA, 200)
        val div = CalcularDivergenciaDiaUseCase(repo, ctx)
        assertEquals(0, div(1L, dia).getOrThrow().retidoPendenteMin)
        reverter(repo.movimentos.single().id, "erro").getOrThrow()
        assertEquals(200, div(1L, dia).getOrThrow().retidoPendenteMin)
    }

    @Test fun reverter_libera_a_chave_preservando_o_historico() = runTest {
        aplicar(TipoMovimentoConciliacao.RESTITUIDO, CategoriaHora.DIURNA, 50)
        val original = repo.movimentos.single()
        reverter(original.id, "erro").getOrThrow()
        val revertido = repo.movimentos.single()
        assertEquals(ChaveConciliacao.revertida(original.chaveIdempotencia, original.id), revertido.chaveIdempotencia)
    }

    @Test fun ajuste_original_inexistente_carimba_sem_criar_inverso() = runTest {
        aplicar(TipoMovimentoConciliacao.RESTITUIDO, CategoriaHora.DIURNA, 50)
        val id = repo.movimentos.single().id
        repo.ajustes.ajustes.clear() // ajuste original sumiu (ex.: excluído por outro caminho)
        reverter(id, "erro").getOrThrow()
        assertTrue(repo.ajustes.ajustes.isEmpty())
        assertNotNull(repo.movimentos.single().revertidoEm)
    }

    @Test fun movimento_de_versao_futura_falha_com_mensagem_especifica() = runTest {
        aplicar(TipoMovimentoConciliacao.PAGO, CategoriaHora.DIURNA, 30)
        val id = repo.movimentos.single().id
        repo.idsDeMovimentoDesconhecido += id
        val r = reverter(id, "erro")
        assertTrue(r.exceptionOrNull()!!.cause is MovimentoConciliacaoDesconhecidoException)
        assertEquals(TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA_REVERSAO.texto(), (r.exceptionOrNull() as FalhaDominio).texto)
        assertEquals(
            "Este movimento de conciliação foi criado por uma versão mais nova do app; atualize o app antes de revertê-lo.",
            r.fraseDaFalha()
        )
        assertNull(repo.movimentos.single().revertidoEm)
    }

    @Test fun devolve_o_resultado_da_reversao_para_a_tela_distinguir() = runTest {
        aplicar(TipoMovimentoConciliacao.RESTITUIDO, CategoriaHora.DIURNA, 50)
        val id = repo.movimentos.single().id
        assertEquals(ResultadoReversao.REVERTIDO, reverter(id, "erro").getOrThrow())
        assertEquals(ResultadoReversao.JA_REVERTIDO, reverter(id, "de novo").getOrThrow())
    }

    @Test fun devolve_revertido_sem_ajuste_quando_o_ajuste_original_nao_existe() = runTest {
        aplicar(TipoMovimentoConciliacao.RESTITUIDO, CategoriaHora.DIURNA, 50)
        val id = repo.movimentos.single().id
        repo.ajustes.ajustes.clear()
        assertEquals(ResultadoReversao.REVERTIDO_SEM_AJUSTE, reverter(id, "erro").getOrThrow())
    }
}
