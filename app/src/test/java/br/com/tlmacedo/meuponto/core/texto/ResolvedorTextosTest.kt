package br.com.tlmacedo.meuponto.core.texto

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.di.TextosModule
import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.plural
import br.com.tlmacedo.meuponto.domain.texto.texto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Resolvedor de textos do domínio (C-88). As chaves são de teste e apontam para recursos que o app já tem:
 * o teste de unidade não tem pasta de recursos própria.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class ResolvedorTextosTest {

    private enum class TextoTeste : ChaveTexto { SIMPLES, DOIS_ARGUMENTOS, UM_ARGUMENTO, DIAS, DO_SISTEMA }

    /** Enum de modelo que é a própria chave (caso do rótulo que sai da tela). */
    private enum class TipoTeste : ChaveTexto { EXCLUIDO }

    private enum class TextoSemTabela : ChaveTexto { ORFA }

    private object TabelaTeste : TabelaTextos<TextoTeste>(TextoTeste::class) {
        override fun recurso(chave: TextoTeste): Int = when (chave) {
            TextoTeste.SIMPLES -> R.string.config_ajuste_excluido
            TextoTeste.DOIS_ARGUMENTOS -> R.string.home_comprovante_invalido_este_comprovante_pertence_a_2
            TextoTeste.UM_ARGUMENTO -> R.string.config_erro_ao_salvar
            TextoTeste.DIAS -> R.plurals.ausencia_dias
            TextoTeste.DO_SISTEMA -> android.R.string.cancel
        }
    }

    private object TabelaTipoTeste : TabelaTextos<TipoTeste>(TipoTeste::class) {
        override fun recurso(chave: TipoTeste): Int = when (chave) {
            TipoTeste.EXCLUIDO -> R.string.config_ajuste_excluido
        }
    }

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val tabelas: Set<TabelaTextos<*>> = setOf(TabelaTeste, TabelaTipoTeste)
    private val textos = ResolvedorTextos(context, tabelas)

    @Test
    fun `resolve texto sem argumento`() {
        assertEquals("Ajuste excluído", textos.de(TextoTeste.SIMPLES.texto()))
    }

    @Test
    fun `resolve texto com dois argumentos na ordem`() {
        assertEquals(
            "COMPROVANTE INVÁLIDO\n\nEste comprovante pertence a Acme (CNPJ: 12).",
            textos.de(TextoTeste.DOIS_ARGUMENTOS.texto("Acme", "12"))
        )
    }

    @Test
    fun `resolve o TextoDominio aninhado antes de formatar`() {
        assertEquals(
            "Erro ao salvar: Ajuste excluído",
            textos.de(TextoTeste.UM_ARGUMENTO.texto(TextoTeste.SIMPLES.texto()))
        )
    }

    @Test
    fun `resolve plural de 1 e de 2`() {
        assertEquals("1 dia", textos.de(TextoTeste.DIAS.plural(1, 1)))
        assertEquals("2 dias", textos.de(TextoTeste.DIAS.plural(2, 2)))
    }

    @Test
    fun `plural de zero usa a forma do plural`() {
        assertEquals("0 dias", textos.de(TextoTeste.DIAS.plural(0, 0)))
    }

    @Test
    fun `resolve enum que e a propria chave`() {
        assertEquals("Ajuste excluído", textos.de(TipoTeste.EXCLUIDO.texto()))
    }

    @Test
    fun `chave sem tabela devolve a frase generica, sem a chave tecnica, e nao lanca`() {
        assertEquals("Erro inesperado", textos.de(TextoSemTabela.ORFA.texto(7)))
    }

    @Test
    fun `mensagem de FalhaDominio resolve a chave`() {
        val erro = FalhaDominio(TextoTeste.SIMPLES.texto())

        assertEquals("Ajuste excluído", textos.mensagem(erro, R.string.config_ajuste_nao_encontrado))
    }

    @Test
    fun `mensagem de outra excecao devolve a mensagem crua`() {
        assertEquals("x", textos.mensagem(Exception("x"), R.string.config_ajuste_nao_encontrado))
    }

    @Test
    fun `mensagem de excecao sem mensagem devolve o recurso de reserva`() {
        assertEquals(
            context.getString(R.string.config_ajuste_nao_encontrado),
            textos.mensagem(Exception(), R.string.config_ajuste_nao_encontrado)
        )
    }

    @Test
    fun `deFalha devolve a mensagem crua, a frase da FalhaDominio ou nulo`() {
        assertEquals("x", textos.deFalha(Exception("x")))
        assertEquals("Ajuste excluído", textos.deFalha(FalhaDominio(TextoTeste.SIMPLES.texto())))
        assertNull(textos.deFalha(Exception()))
    }

    @Test
    @Config(sdk = [35], qualifiers = "en")
    fun `resolvedor pt-BR fixo devolve a frase de values com o aparelho em ingles`() {
        val ptBr = TextosModule.ptBrFixo(context, tabelas)

        assertEquals("Ajuste excluído", ptBr.de(TextoTeste.SIMPLES.texto()))
        // Recurso do sistema: prova que o contexto fixo muda mesmo o idioma (o app ainda não tem values-en).
        assertEquals("Cancel", textos.de(TextoTeste.DO_SISTEMA.texto()))
        assertEquals("Cancelar", ptBr.de(TextoTeste.DO_SISTEMA.texto()))
    }
}
