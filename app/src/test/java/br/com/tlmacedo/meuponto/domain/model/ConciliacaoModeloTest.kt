package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.repository.MovimentoParaAplicar
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DecisaoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.fraseDaFalha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Invariantes do modelo de conciliação: enum, validações do init, regra tipo x ajuste e chave. */
class ConciliacaoModeloTest {
    private val dia = LocalDate.of(2026, 10, 15)

    private fun movimento(
        tipo: TipoMovimentoConciliacao = TipoMovimentoConciliacao.PAGO,
        categoria: CategoriaHora = CategoriaHora.DIURNA,
        minutos: Int = 10
    ) = ConciliacaoMovimento(
        empregoId = 1, dataReferencia = dia, categoria = categoria, tipo = tipo, minutos = minutos,
        chaveIdempotencia = "k", extratoEventoId = null, competencia = null, justificativa = "j",
        ajusteSaldoId = null, criadoEm = LocalDateTime.of(2026, 10, 15, 8, 0), revertidoEm = null
    )

    private fun ajuste(minutos: Int, tipo: TipoAjusteSaldo = TipoAjusteSaldo.CONCILIACAO_EXCEDENTE) =
        AjusteSaldo(empregoId = 1, data = dia, minutos = minutos, tipo = tipo, justificativa = "j")

    /** Invariante do modelo: mensagem técnica da IllegalArgumentException. Recusa com frase: a frase resolvida. */
    private fun mensagem(bloco: () -> Unit): String? =
        try { bloco(); null } catch (e: IllegalArgumentException) { e.message } catch (e: FalhaDominio) { e.fraseDaFalha() }

    // ---- enum ----

    @Test fun consomeRetido_so_para_pago_e_restituido() {
        assertTrue(TipoMovimentoConciliacao.PAGO.consomeRetido)
        assertTrue(TipoMovimentoConciliacao.RESTITUIDO.consomeRetido)
        assertFalse(TipoMovimentoConciliacao.PENDENTE.consomeRetido)
        assertFalse(TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA.consomeRetido)
    }

    @Test fun deltaSaldo_restituido_soma_tolerancia_subtrai_e_demais_sao_zero() {
        assertEquals(30, TipoMovimentoConciliacao.RESTITUIDO.deltaSaldo(30))
        assertEquals(-30, TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA.deltaSaldo(30))
        assertEquals(0, TipoMovimentoConciliacao.PAGO.deltaSaldo(30))
        assertEquals(0, TipoMovimentoConciliacao.PENDENTE.deltaSaldo(30))
    }

    @Test fun tolerancia_revertida_so_aceita_a_categoria_tolerancia() {
        CategoriaHora.entries.forEach { c ->
            assertEquals(c == CategoriaHora.TOLERANCIA, TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA.aceitaCategoria(c))
            assertTrue(TipoMovimentoConciliacao.PAGO.aceitaCategoria(c))
            assertTrue(TipoMovimentoConciliacao.RESTITUIDO.aceitaCategoria(c))
            assertTrue(TipoMovimentoConciliacao.PENDENTE.aceitaCategoria(c))
        }
    }

    // ---- ConciliacaoMovimento ----

    @Test fun movimento_recusa_minutos_nao_positivos_e_combinacao_invalida() {
        assertEquals("Os minutos do movimento devem ser maiores que zero.", mensagem { movimento(minutos = 0) })
        assertEquals("Os minutos do movimento devem ser maiores que zero.", mensagem { movimento(minutos = -3) })
        assertEquals(
            "Combinação inválida: TOLERANCIA_REVERTIDA não admite a categoria DIURNA.",
            mensagem { movimento(tipo = TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, categoria = CategoriaHora.DIURNA) }
        )
        movimento(tipo = TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, categoria = CategoriaHora.TOLERANCIA)
    }

    // ---- DecisaoConciliacao ----

    @Test fun decisao_recusa_competencia_com_separador_ou_sufixo_de_reversao() {
        val invalida = "A competência informada é inválida."
        listOf("a|b", "#rev5", "2026-10#REV7", "x#rev").forEach { c ->
            assertEquals(invalida, mensagem {
                DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.PAGO, 10, "j", c)
            })
        }
        DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.PAGO, 10, "j", "2026-10")
    }

    @Test fun decisao_recusa_tolerancia_revertida_fora_da_categoria_tolerancia() {
        assertEquals(
            "A tolerância revertida só vale para a categoria de tolerância.",
            mensagem { DecisaoConciliacao(CategoriaHora.NOTURNA, TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, 10, "j") }
        )
    }

    // ---- ChaveConciliacao ----

    @Test fun chave_tem_o_formato_documentado() {
        val chave = ChaveConciliacao.montar(1, dia, CategoriaHora.DIURNA, TipoMovimentoConciliacao.RESTITUIDO, "2026-10", 108)
        assertEquals("1|2026-10-15|DIURNA|RESTITUIDO|2026-10:108", chave)
        assertEquals(
            "1|2026-10-15|NOTURNA|PAGO|sem-competencia:5",
            ChaveConciliacao.montar(1, dia, CategoriaHora.NOTURNA, TipoMovimentoConciliacao.PAGO, null, 5)
        )
        assertEquals("$chave#rev42", ChaveConciliacao.revertida(chave, 42))
    }

    @Test fun chave_de_decisao_nunca_termina_em_rev_n() {
        val sufixoRev = Regex("#rev\\d+$")
        for (tipo in TipoMovimentoConciliacao.entries) for (c in CategoriaHora.entries) for (comp in listOf(null, "2026-10", "rev", "#re")) {
            if (!tipo.aceitaCategoria(c)) continue
            for (min in listOf(1, 10, 108, 99999)) {
                val chave = ChaveConciliacao.montar(1, dia, c, tipo, comp, min)
                assertFalse(chave, sufixoRev.containsMatchIn(chave))
            }
        }
    }

    @Test fun montar_recusa_competencia_invalida() {
        assertThrows(IllegalArgumentException::class.java) {
            ChaveConciliacao.montar(1, dia, CategoriaHora.DIURNA, TipoMovimentoConciliacao.PAGO, "a|b", 1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            ChaveConciliacao.montar(1, dia, CategoriaHora.DIURNA, TipoMovimentoConciliacao.PAGO, "x#rev9", 1)
        }
    }

    // ---- MovimentoParaAplicar (regra tipo x ajuste) ----

    @Test fun ajuste_existe_se_e_somente_se_o_tipo_gera_delta() {
        // Combinações válidas.
        MovimentoParaAplicar(movimento(TipoMovimentoConciliacao.PAGO), null)
        MovimentoParaAplicar(movimento(TipoMovimentoConciliacao.PENDENTE), null)
        MovimentoParaAplicar(movimento(TipoMovimentoConciliacao.RESTITUIDO, minutos = 10), ajuste(10))
        MovimentoParaAplicar(
            movimento(TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, CategoriaHora.TOLERANCIA, 10), ajuste(-10)
        )
        // Inválidas.
        assertEquals("Movimento PAGO não admite ajuste de saldo.", mensagem { MovimentoParaAplicar(movimento(), ajuste(10)) })
        assertEquals(
            "Movimento RESTITUIDO exige ajuste de saldo.",
            mensagem { MovimentoParaAplicar(movimento(TipoMovimentoConciliacao.RESTITUIDO), null) }
        )
        assertEquals(
            "O ajuste do movimento RESTITUIDO deve ser CONCILIACAO_EXCEDENTE de 10 min.",
            mensagem { MovimentoParaAplicar(movimento(TipoMovimentoConciliacao.RESTITUIDO), ajuste(-10)) }
        )
        assertEquals(
            "O ajuste do movimento RESTITUIDO deve ser CONCILIACAO_EXCEDENTE de 10 min.",
            mensagem { MovimentoParaAplicar(movimento(TipoMovimentoConciliacao.RESTITUIDO), ajuste(10, TipoAjusteSaldo.MANUAL)) }
        )
    }
}
