package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.TextoEmprego
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos de emprego e cargo (C-88, PR 22): cada frase resolvida é igual, caractere a
 * caractere, ao literal que estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosEmpregoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosEmprego))

    /** A frase de antes era `"… : ${e.message}"`; a causa entra do mesmo jeito, por `comoArgumento()`. */
    private fun frase(chave: TextoEmprego, causa: Throwable = RuntimeException("Falha de banco")): String =
        textos.de(chave.texto(causa.comoArgumento()))

    @Test
    fun `erros de TextoEmprego`() {
        assertEquals("Erro ao arquivar emprego: Falha de banco", frase(TextoEmprego.ARQUIVAR_FALHOU))
        assertEquals("Erro ao desarquivar emprego: Falha de banco", frase(TextoEmprego.DESARQUIVAR_FALHOU))
        assertEquals("Erro ao atualizar emprego: Falha de banco", frase(TextoEmprego.ATUALIZAR_FALHOU))
        assertEquals("Erro ao criar emprego: Falha de banco", frase(TextoEmprego.CRIAR_FALHOU))
        assertEquals("Erro ao excluir emprego: Falha de banco", frase(TextoEmprego.EXCLUIR_FALHOU))
        assertEquals("Erro ao obter emprego ativo: Falha de banco", frase(TextoEmprego.OBTER_ATIVO_FALHOU))
        assertEquals("Erro ao obter emprego: Falha de banco", frase(TextoEmprego.OBTER_FALHOU))
        assertEquals("Erro ao trocar emprego ativo: Falha de banco", frase(TextoEmprego.TROCAR_ATIVO_FALHOU))
    }

    @Test
    fun `excecao sem mensagem continua saindo como null, igual ao template antigo`() {
        assertEquals("Erro ao excluir emprego: null", frase(TextoEmprego.EXCLUIR_FALHOU, RuntimeException()))
    }

    @Test
    fun `a frase que sai do caso de uso e a de antes`() = runBlocking {
        val preferencias = mockk<PreferenciasRepository>()
        coEvery { preferencias.obterEmpregoAtivoId() } throws IllegalStateException("Banco indisponível")
        val resultado = ObterEmpregoAtivoUseCase(preferencias, mockk<EmpregoRepository>())()

        assertEquals(
            "Erro ao obter emprego ativo: Banco indisponível",
            textos.de((resultado as ObterEmpregoAtivoUseCase.Resultado.Erro).texto)
        )
    }

    @Test
    fun `rotulos de TipoAjusteSalarial`() {
        assertEquals("Aumento", context.getString(TipoAjusteSalarial.AUMENTO.rotuloRes()))
        assertEquals("Ajuste", context.getString(TipoAjusteSalarial.AJUSTE.rotuloRes()))
        assertEquals("Premiação", context.getString(TipoAjusteSalarial.PREMIACAO.rotuloRes()))
        assertEquals("Dissídio", context.getString(TipoAjusteSalarial.DISSIDIO.rotuloRes()))
    }
}
