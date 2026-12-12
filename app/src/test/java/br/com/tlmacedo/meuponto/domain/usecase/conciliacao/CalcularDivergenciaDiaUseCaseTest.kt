package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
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
        assertTrue(r.exceptionOrNull() is MovimentoConciliacaoDesconhecidoException)
        assertEquals(MovimentoConciliacaoDesconhecidoException.MENSAGEM_PADRAO, r.exceptionOrNull()!!.message)
    }
}
