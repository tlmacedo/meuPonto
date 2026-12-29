package br.com.tlmacedo.meuponto.core.texto

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.TextoAjuste
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * O resolvedor entregue aos testes de ViewModel e worker segue a regra de fronteira com os textos reais do
 * app em pt-BR (C-88, PR 2): se devolvesse o que um mock devolve, os testes do funil não provariam nada.
 */
class ResolvedorTextosDeTesteTest {

    private val textos = resolvedorDeTeste()

    @Test
    fun `FalhaDominio vira a frase da chave, nunca a chave tecnica`() {
        val falha = FalhaDominio(TextoAjuste.EXCLUSAO_FALHOU.texto())

        assertEquals("Não foi possível excluir o ajuste. Tente novamente.", textos.deFalha(falha))
        assertEquals(
            "Não foi possível excluir o ajuste. Tente novamente.",
            textos.mensagem(falha, R.string.backup_nuvem_erro_desconhecido)
        )
    }

    @Test
    fun `excecao comum continua com a mensagem crua, a reserva ou nulo, como antes do funil`() {
        assertEquals("disco cheio", textos.deFalha(IllegalStateException("disco cheio")))
        assertEquals("disco cheio", textos.mensagem(IllegalStateException("disco cheio"), R.string.backup_nuvem_erro_desconhecido))
        assertNull(textos.deFalha(IllegalStateException()))
        assertEquals("Erro desconhecido", textos.mensagem(IllegalStateException(), R.string.backup_nuvem_erro_desconhecido))
    }
}
