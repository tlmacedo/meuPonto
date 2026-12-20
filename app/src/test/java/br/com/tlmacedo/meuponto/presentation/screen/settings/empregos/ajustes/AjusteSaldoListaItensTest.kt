package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class AjusteSaldoListaItensTest {

    private fun ajuste(id: Long, tipo: TipoAjusteSaldo) = AjusteSaldo(
        id = id, empregoId = 1, data = LocalDate.of(2026, 1, 1), minutos = 60, tipo = tipo, justificativa = "justificativa de teste",
    )

    @Test
    fun `separa reinicios automaticos e legados dos ajustes do usuario mantendo a ordem`() {
        val lista = listOf(
            ajuste(1, TipoAjusteSaldo.MANUAL),
            ajuste(2, TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO),
            ajuste(3, TipoAjusteSaldo.DESCONTO),
            ajuste(4, TipoAjusteSaldo.ZERAR_BANCO),
        )
        val (usuario, reinicios) = lista.separarReiniciosAutomaticos()
        assertThat(usuario.map { it.id }).containsExactly(1L, 3L).inOrder()
        assertThat(reinicios.map { it.id }).containsExactly(2L, 4L).inOrder()
    }

    @Test
    fun `zerar banco manual continua entre os ajustes do usuario`() {
        val (usuario, reinicios) = listOf(ajuste(1, TipoAjusteSaldo.ZERAR_BANCO_MANUAL)).separarReiniciosAutomaticos()
        assertThat(usuario).hasSize(1)
        assertThat(reinicios).isEmpty()
    }
}
