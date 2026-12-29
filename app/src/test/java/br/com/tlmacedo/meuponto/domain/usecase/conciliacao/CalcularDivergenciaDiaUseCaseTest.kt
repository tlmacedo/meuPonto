package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalcularDivergenciaDiaUseCaseTest {
    private val dia = LocalDate.of(2026, 10, 15)
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao()
    private val divergencia = CalcularDivergenciaDiaUseCase(repo, ctx)
    private val conciliar = ConciliarExcedenteUseCase(repo, ctx)

    @Test fun oficial_e_creditos_menos_debitos_e_diferenca_e_oficial_menos_app() = runTest {
        ctx.dia(dia, saldoDiaMinutos = 108, retidoMinutos = 108)
        repo.inserirExtrato(listOf(extrato(dia, credito = 105, codigo = "A"), extrato(dia, credito = 111, codigo = "B"), extrato(dia, debito = 6, codigo = "C")))
        val d = divergencia(1L, dia).getOrThrow()
        assertEquals(DivergenciaDia(dia, appMin = 108, oficialMin = 210, retidoPendenteMin = 108), d)
    }

    @Test fun ajuste_manual_ja_lancado_no_dia_vem_na_divergencia_para_a_tela_avisar() = runTest {
        ctx.dia(dia, saldoDiaMinutos = 108, retidoMinutos = 108, ajustesManuaisMinutos = 98)
        assertEquals(98, divergencia(1L, dia).getOrThrow().ajustesManuaisMin)
    }

    @Test fun extrato_vazio_tem_oficial_zero() = runTest {
        ctx.dia(dia, saldoDiaMinutos = 30, retidoMinutos = 0)
        val d = divergencia(1L, dia).getOrThrow()
        assertEquals(0, d.oficialMin)
        assertEquals(-30, d.diferencaMin)
    }

    @Test fun pendente_desconta_pago_e_restituido_nao_revertidos_mas_nao_pendente_nem_tolerancia() = runTest {
        ctx.dia(dia, 0, retidoMinutos = 100)
        listOf(
            DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.PAGO, 20, "pago"),
            DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.RESTITUIDO, 10, "rest"),
            DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.PENDENTE, 50, "pend"),
            DecisaoConciliacao(CategoriaHora.TOLERANCIA, TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, 5, "tol")
        ).let { conciliar.aplicar(conciliar.previa(1L, dia, it).getOrThrow()).getOrThrow() }
        assertEquals(70, divergencia(1L, dia).getOrThrow().retidoPendenteMin)
    }

    @Test fun pendente_nunca_fica_negativo_se_o_retido_diminui() = runTest {
        ctx.dia(dia, 0, retidoMinutos = 100)
        val previa = conciliar.previa(1L, dia, listOf(DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.PAGO, 100, "x"))).getOrThrow()
        conciliar.aplicar(previa).getOrThrow()
        ctx.dia(dia, 0, retidoMinutos = 40) // ponto antigo editado
        assertEquals(0, divergencia(1L, dia).getOrThrow().retidoPendenteMin)
    }

    @Test fun movimento_de_versao_futura_na_data_falha_em_vez_de_ignorar() = runTest {
        ctx.dia(dia, 0, retidoMinutos = 100)
        repo.datasComMovimentoDesconhecido += dia
        val r = divergencia(1L, dia)
        assertTrue(r.exceptionOrNull()!!.cause is MovimentoConciliacaoDesconhecidoException)
        assertEquals(TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA.texto(), (r.exceptionOrNull() as FalhaDominio).texto)
        assertEquals(
            "Há movimentos de conciliação desta data criados por uma versão mais nova do app; atualize o app antes de conciliar.",
            r.fraseDaFalha()
        )
    }

    // ---- sobrecarga de 4 argumentos (extrato e movimentos já lidos pelo chamador)

    @Test fun sobrecarga_de_quatro_argumentos_equivale_a_de_dois_sem_ler_o_repositorio() = runTest {
        ctx.dia(dia, saldoDiaMinutos = 108, retidoMinutos = 213)
        repo.inserirExtrato(listOf(extrato(dia, credito = 216)))
        conciliar.aplicar(
            conciliar.previa(1L, dia, listOf(DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.PAGO, 60, "pago"))).getOrThrow()
        ).getOrThrow()
        val extratoLido = repo.listarExtratoDoDia(1L, dia)
        val movimentosLidos = repo.listarMovimentosDoDia(1L, dia)
        val leiturasExtrato = repo.leiturasExtratoDia
        val leiturasMovimentos = repo.leiturasMovimentosDia

        val com4 = divergencia(1L, dia, extratoLido, movimentosLidos).getOrThrow()

        assertEquals("zero leituras de extrato", leiturasExtrato, repo.leiturasExtratoDia)
        assertEquals("zero leituras de movimentos", leiturasMovimentos, repo.leiturasMovimentosDia)
        assertEquals(divergencia(1L, dia).getOrThrow(), com4)
        assertEquals(153, com4.retidoPendenteMin)
    }

    @Test fun sobrecarga_de_quatro_argumentos_nao_conta_movimento_revertido_no_pendente() = runTest {
        ctx.dia(dia, 0, retidoMinutos = 100)
        conciliar.aplicar(
            conciliar.previa(1L, dia, listOf(DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.PAGO, 40, "pago"))).getOrThrow()
        ).getOrThrow()
        val id = repo.movimentos.single().id
        assertEquals(60, divergencia(1L, dia, emptyList(), repo.listarMovimentosDoDia(1L, dia)).getOrThrow().retidoPendenteMin)

        repo.reverterMovimento(id, java.time.LocalDateTime.of(2026, 12, 1, 9, 0)) { it }

        val revertido = repo.listarMovimentosDoDia(1L, dia)
        assertEquals(100, divergencia(1L, dia, emptyList(), revertido).getOrThrow().retidoPendenteMin)
    }
}
