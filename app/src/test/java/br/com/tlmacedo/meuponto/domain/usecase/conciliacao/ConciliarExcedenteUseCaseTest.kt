package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ConciliarExcedenteUseCaseTest {
    private val dia15 = LocalDate.of(2026, 10, 15)
    private val dia16 = LocalDate.of(2026, 10, 16)
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao(banco = 600)
    private val useCase = ConciliarExcedenteUseCase(repo, ctx)
    private val divergencia = CalcularDivergenciaDiaUseCase(repo, ctx)

    private fun PENDENTE_EXCEDIDO(pedido: Int, pendente: Int) =
        "A decisão ($pedido min) é maior que o excedente pendente do dia ($pendente min)."

    private val TOLERANCIA_DUPLICADA = "Já existe tolerância revertida para este dia; reverta a anterior antes."

    private fun restituir(min: Int, competencia: String? = null) =
        DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.RESTITUIDO, min, "Empresa creditou", competencia)

    @Test fun dia_15_10_global_restitui_108_gera_ajuste() = runTest {
        ctx.dia(dia15, saldoDiaMinutos = 108, retidoMinutos = 108)
        repo.inserirExtrato(listOf(extrato(dia15, credito = 105, codigo = "A"), extrato(dia15, credito = 111, codigo = "B")))
        assertEquals(108, divergencia(1L, dia15).getOrThrow().diferencaMin)

        val previa = useCase.previa(1L, dia15, listOf(restituir(108))).getOrThrow()
        assertEquals(600, previa.bancoAntesMin)
        assertEquals(708, previa.bancoDepoisMin)
        assertFalse(previa.jaAplicado)
        assertTrue(repo.movimentos.isEmpty() && repo.ajustes.ajustes.isEmpty())

        useCase.aplicar(previa).getOrThrow()
        val ajuste = repo.ajustes.ajustes.single()
        assertEquals(108, ajuste.minutos)
        assertEquals("+01:48", ajuste.minutosFormatados)
        assertEquals(TipoAjusteSaldo.CONCILIACAO_EXCEDENTE, ajuste.tipo)
        assertEquals(dia15, ajuste.data)
        assertEquals(ajuste.id, repo.movimentos.single().ajusteSaldoId)
        assertEquals(0, divergencia(1L, dia15).getOrThrow().retidoPendenteMin)
    }

    @Test fun dia_16_10_tolerancia_revertida_gera_menos_10() = runTest {
        ctx.dia(dia16, saldoDiaMinutos = 0, retidoMinutos = 0)
        val d = DecisaoConciliacao(CategoriaHora.TOLERANCIA, TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, 10, "Tolerância revertida")
        val previa = useCase.previa(1L, dia16, listOf(d)).getOrThrow()
        assertEquals(590, previa.bancoDepoisMin)
        useCase.aplicar(previa).getOrThrow()
        assertEquals(-10, repo.ajustes.ajustes.single().minutos)
    }

    @Test fun aplicar_duas_vezes_nao_duplica() = runTest {
        ctx.dia(dia15, 108, 108)
        val previa = useCase.previa(1L, dia15, listOf(restituir(108))).getOrThrow()
        useCase.aplicar(previa).getOrThrow()
        assertTrue(useCase.aplicar(previa).isSuccess)
        assertEquals(1, repo.ajustes.ajustes.size)
        assertEquals(1, repo.movimentos.size)
    }

    @Test fun previa_da_mesma_decisao_depois_de_aplicada_marca_ja_aplicado() = runTest {
        ctx.dia(dia15, 108, 108)
        useCase.aplicar(useCase.previa(1L, dia15, listOf(restituir(108))).getOrThrow()).getOrThrow()
        val outra = useCase.previa(1L, dia15, listOf(restituir(108))).getOrThrow()
        assertTrue(outra.jaAplicado)
        assertEquals(600, outra.bancoDepoisMin)
        useCase.aplicar(outra).getOrThrow()
        assertEquals(1, repo.ajustes.ajustes.size)
    }

    @Test fun restituir_mais_que_o_pendente_falha() = runTest {
        ctx.dia(dia15, 0, retidoMinutos = 100)
        val r = useCase.previa(1L, dia15, listOf(restituir(101)))
        assertEquals(PENDENTE_EXCEDIDO(101, 100), r.fraseDaFalha())
        assertTrue(r.exceptionOrNull() is FalhaDominio)
    }

    @Test fun pagamento_parcial_mantem_pendencia() = runTest {
        ctx.dia(dia15, 0, retidoMinutos = 100)
        val pago = DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.PAGO, 40, "Pago na folha", "2026-10")
        useCase.aplicar(useCase.previa(1L, dia15, listOf(pago)).getOrThrow()).getOrThrow()
        assertEquals(60, divergencia(1L, dia15).getOrThrow().retidoPendenteMin)
        assertTrue(repo.ajustes.ajustes.isEmpty()) // PAGO não gera ajuste
        // um segundo pagamento acima do que sobrou falha
        assertEquals(
            PENDENTE_EXCEDIDO(61, 60),
            useCase.previa(1L, dia15, listOf(pago.copy(minutos = 61, competencia = "2026-11"))).fraseDaFalha()
        )
        assertTrue(useCase.previa(1L, dia15, listOf(pago.copy(minutos = 60, competencia = "2026-11"))).isSuccess)
    }

    @Test fun decisoes_diferentes_nao_colidem_na_chave() = runTest {
        ctx.dia(dia15, 0, 100)
        val previa = useCase.previa(1L, dia15, listOf(restituir(30, "2026-10"), restituir(30, "2026-11"), restituir(20, "2026-10"))).getOrThrow()
        useCase.aplicar(previa).getOrThrow()
        assertEquals(3, repo.movimentos.size)
        assertEquals(3, repo.ajustes.ajustes.size)
    }

    @Test fun decisoes_somadas_acima_do_pendente_falham() = runTest {
        ctx.dia(dia15, 0, 100)
        assertEquals(
            PENDENTE_EXCEDIDO(110, 100),
            useCase.previa(1L, dia15, listOf(restituir(60, "a"), restituir(50, "b"))).fraseDaFalha()
        )
    }

    @Test fun minutos_zero_ou_negativos_e_justificativa_vazia_sao_recusados_na_construcao_da_decisao() {
        assertEquals("Os minutos da decisão devem ser maiores que zero.", mensagemDe { restituir(0) })
        assertEquals("Os minutos da decisão devem ser maiores que zero.", mensagemDe { restituir(-5) })
        assertEquals("Informe a justificativa da decisão.", mensagemDe { restituir(5).copy(justificativa = " ") })
    }

    private fun mensagemDe(bloco: () -> Unit): String? =
        try { bloco(); null } catch (e: FalhaDominio) { e.fraseDaFalha() }

    @Test fun previa_nao_grava_nada_e_lista_vazia_e_ja_aplicada() = runTest {
        ctx.dia(dia15, 0, 100)
        val previa = useCase.previa(1L, dia15, emptyList()).getOrThrow()
        assertTrue(previa.jaAplicado)
        assertTrue(previa.movimentos.isEmpty())
        assertTrue(repo.movimentos.isEmpty())
    }

    @Test fun editar_ponto_antigo_nao_altera_movimentos() = runTest {
        ctx.dia(dia15, 108, 108)
        useCase.aplicar(useCase.previa(1L, dia15, listOf(restituir(108))).getOrThrow()).getOrThrow()
        val antes = repo.movimentos.toList()
        val divAntes = divergencia(1L, dia15).getOrThrow()
        ctx.dia(dia15, saldoDiaMinutos = 150, retidoMinutos = 200) // ponto editado
        assertEquals(antes, repo.movimentos)
        val divDepois = divergencia(1L, dia15).getOrThrow()
        assertTrue(divDepois != divAntes)
        assertEquals(92, divDepois.retidoPendenteMin)
        assertNotNull(repo.movimentos.single().ajusteSaldoId)
    }

    private fun tolerancia(min: Int) =
        DecisaoConciliacao(CategoriaHora.TOLERANCIA, TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, min, "Tolerância revertida")

    @Test fun aplicar_rejeita_se_o_retido_diminuiu_entre_previa_e_aplicar() = runTest {
        ctx.dia(dia15, 0, retidoMinutos = 108)
        val previa = useCase.previa(1L, dia15, listOf(restituir(108))).getOrThrow()
        ctx.dia(dia15, 0, retidoMinutos = 50) // ponto editado depois da prévia
        val r = useCase.aplicar(previa)
        assertEquals(PENDENTE_EXCEDIDO(108, 50), r.fraseDaFalha())
        assertTrue(repo.movimentos.isEmpty() && repo.ajustes.ajustes.isEmpty())
    }

    @Test fun duas_decisoes_diferentes_que_somam_acima_do_pendente_a_segunda_falha() = runTest {
        ctx.dia(dia15, 0, retidoMinutos = 100)
        val previaA = useCase.previa(1L, dia15, listOf(restituir(60, "a"))).getOrThrow()
        val previaB = useCase.previa(1L, dia15, listOf(restituir(60, "b"))).getOrThrow() // ambas válidas isoladamente
        useCase.aplicar(previaA).getOrThrow()
        assertEquals(PENDENTE_EXCEDIDO(60, 40), useCase.aplicar(previaB).fraseDaFalha())
        assertEquals(1, repo.movimentos.size)
        assertEquals(1, repo.ajustes.ajustes.size)
    }

    @Test fun segunda_tolerancia_revertida_com_minutos_diferentes_falha() = runTest {
        ctx.dia(dia16, 0, 0)
        useCase.aplicar(useCase.previa(1L, dia16, listOf(tolerancia(10))).getOrThrow()).getOrThrow()
        val r = useCase.previa(1L, dia16, listOf(tolerancia(11)))
        assertEquals(TOLERANCIA_DUPLICADA, r.fraseDaFalha())
        assertEquals(1, repo.ajustes.ajustes.size)
    }

    @Test fun mesma_tolerancia_revertida_continua_idempotente() = runTest {
        ctx.dia(dia16, 0, 0)
        useCase.aplicar(useCase.previa(1L, dia16, listOf(tolerancia(10))).getOrThrow()).getOrThrow()
        val outra = useCase.previa(1L, dia16, listOf(tolerancia(10))).getOrThrow()
        assertTrue(outra.jaAplicado)
        assertTrue(useCase.aplicar(outra).isSuccess)
        assertEquals(1, repo.ajustes.ajustes.size)
    }

    @Test fun tolerancias_diferentes_na_mesma_lista_ou_aplicadas_de_previas_antigas_falham() = runTest {
        ctx.dia(dia16, 0, 0)
        assertEquals(
            TOLERANCIA_DUPLICADA,
            useCase.previa(1L, dia16, listOf(tolerancia(10), tolerancia(11))).fraseDaFalha()
        )
        val a = useCase.previa(1L, dia16, listOf(tolerancia(10))).getOrThrow()
        val b = useCase.previa(1L, dia16, listOf(tolerancia(11))).getOrThrow()
        useCase.aplicar(a).getOrThrow()
        assertEquals(TOLERANCIA_DUPLICADA, useCase.aplicar(b).fraseDaFalha()) // revalidado dentro da transação
        assertEquals(1, repo.ajustes.ajustes.size)
    }

    @Test fun tolerancia_pode_ser_refeita_depois_de_reverter_a_anterior() = runTest {
        ctx.dia(dia16, 0, 0)
        useCase.aplicar(useCase.previa(1L, dia16, listOf(tolerancia(10))).getOrThrow()).getOrThrow()
        ReverterConciliacaoUseCase(repo)(repo.movimentos.single().id, "erro").getOrThrow()
        useCase.aplicar(useCase.previa(1L, dia16, listOf(tolerancia(11))).getOrThrow()).getOrThrow()
        assertEquals(listOf(-10, 10, -11), repo.ajustes.ajustes.map { it.minutos })
    }

    @Test fun previa_com_movimento_revertido_trata_como_inexistente() = runTest {
        ctx.dia(dia15, 0, 108)
        useCase.aplicar(useCase.previa(1L, dia15, listOf(restituir(108))).getOrThrow()).getOrThrow()
        ReverterConciliacaoUseCase(repo)(repo.movimentos.single().id, "erro").getOrThrow()
        val previa = useCase.previa(1L, dia15, listOf(restituir(108))).getOrThrow()
        assertFalse(previa.jaAplicado)
        assertEquals(0, previa.movimentos.single().id)
        assertEquals(600 + 108, previa.bancoDepoisMin)
    }

    @Test fun reverter_e_reaplicar_a_mesma_decisao_cria_novo_movimento_e_ajuste() = runTest {
        ctx.dia(dia15, 0, 108)
        useCase.aplicar(useCase.previa(1L, dia15, listOf(restituir(108))).getOrThrow()).getOrThrow()
        ReverterConciliacaoUseCase(repo)(repo.movimentos.single().id, "erro").getOrThrow()
        useCase.aplicar(useCase.previa(1L, dia15, listOf(restituir(108))).getOrThrow()).getOrThrow()
        assertEquals(2, repo.movimentos.size) // histórico preservado + novo
        assertEquals(listOf(108, -108, 108), repo.ajustes.ajustes.map { it.minutos })
        assertEquals(1, repo.movimentos.count { it.revertidoEm == null })
    }

    @Test fun decisoes_identicas_na_mesma_lista_sao_deduplicadas() = runTest {
        ctx.dia(dia15, 0, retidoMinutos = 100)
        val previa = useCase.previa(1L, dia15, listOf(restituir(60), restituir(60))).getOrThrow()
        assertEquals(1, previa.movimentos.size)
        assertEquals(660, previa.bancoDepoisMin)
        useCase.aplicar(previa).getOrThrow()
        assertEquals(1, repo.ajustes.ajustes.size)
    }

    @Test fun previa_falha_quando_ha_movimento_de_versao_futura_no_dia() = runTest {
        ctx.dia(dia15, 0, 100)
        repo.datasComMovimentoDesconhecido += dia15
        val r = useCase.previa(1L, dia15, listOf(restituir(10)))
        assertTrue(r.exceptionOrNull()!!.cause is MovimentoConciliacaoDesconhecidoException)
        assertEquals(TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA.texto(), (r.exceptionOrNull() as FalhaDominio).texto)
        assertEquals(
            "Há movimentos de conciliação desta data criados por uma versão mais nova do app; atualize o app antes de conciliar.",
            r.fraseDaFalha()
        )
    }

    @Test fun aplicar_falha_sem_gravar_quando_ha_movimento_de_versao_futura_no_dia() = runTest {
        ctx.dia(dia15, 0, 100)
        val previa = useCase.previa(1L, dia15, listOf(restituir(10))).getOrThrow()
        repo.datasComMovimentoDesconhecido += dia15
        val r = useCase.aplicar(previa)
        assertTrue(r.exceptionOrNull()!!.cause is MovimentoConciliacaoDesconhecidoException)
        assertEquals(TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA.texto(), (r.exceptionOrNull() as FalhaDominio).texto)
        assertEquals(
            "Há movimentos de conciliação desta data criados por uma versão mais nova do app; atualize o app antes de conciliar.",
            r.fraseDaFalha()
        )
        assertTrue(repo.movimentos.isEmpty() && repo.ajustes.ajustes.isEmpty())
    }
}
