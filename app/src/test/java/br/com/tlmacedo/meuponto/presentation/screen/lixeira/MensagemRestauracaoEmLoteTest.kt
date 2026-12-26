package br.com.tlmacedo.meuponto.presentation.screen.lixeira

import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResultadoRestauracao
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import org.junit.Assert.assertEquals
import org.junit.Test

/** C-65: o lote avisa o que ficou na lixeira (textos aprovados pelo dono). */
class MensagemRestauracaoEmLoteTest {

    private val recursos = recursosDeArquivo()

    private fun mensagem(restaurados: Int, emConflito: Int) =
        mensagemDeConflitoNoLote(ResultadoRestauracao(restaurados, emConflito), recursos)

    @Test
    fun `plural e singular`() {
        assertEquals(
            "2 restaurados. 1 ficou na lixeira: há outro ponto a menos de 5 min.",
            mensagem(2, 1)
        )
        assertEquals(
            "1 restaurado. 2 ficaram na lixeira: há outro ponto a menos de 5 min.",
            mensagem(1, 2)
        )
    }

    @Test
    fun `nenhum restaurado`() {
        assertEquals(
            "Nenhum restaurado. 1 ficou na lixeira: há outro ponto a menos de 5 min.",
            mensagem(0, 1)
        )
    }
}
