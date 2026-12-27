package br.com.tlmacedo.meuponto.domain.usecase.privacidade

import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoVisibilidade
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class RegraDeVisibilidadeTest {

    private data class Caso(
        val sdk: Int,
        val ocultar: Boolean,
        val captura: Boolean,
        val biometria: Boolean,
        val flagSecure: Boolean,
        val miniatura: Boolean
    )

    @Test
    fun `tabela de sdk, chaves e biometria`() {
        listOf(
            //   sdk  ocultar captura biometria | flagSecure miniatura
            Caso(32, false, false, false, false, true),
            Caso(32, false, false, true, false, true),
            Caso(32, false, true, false, true, true),
            Caso(32, false, true, true, true, true),
            Caso(32, true, false, false, true, true),
            Caso(32, true, false, true, true, true),
            Caso(32, true, true, false, true, true),
            Caso(32, true, true, true, true, true),
            Caso(33, false, false, false, false, true),
            Caso(33, false, false, true, false, false),
            Caso(33, false, true, false, true, true),
            Caso(33, false, true, true, true, false),
            Caso(33, true, false, false, false, false),
            Caso(33, true, false, true, false, false),
            Caso(33, true, true, false, true, false),
            Caso(33, true, true, true, true, false),
        ).forEach { caso ->
            val resultado = RegraDeVisibilidade.calcular(
                sdk = caso.sdk,
                config = ConfiguracaoVisibilidade(caso.ocultar, caso.captura),
                biometriaLigada = caso.biometria
            )
            assertWithMessage(caso.toString()).that(resultado)
                .isEqualTo(VisibilidadeDaJanela(caso.flagSecure, caso.miniatura))
        }
    }
}
