package br.com.tlmacedo.meuponto.presentation.startup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConditionalSplashResolverTest {

    private val resolver = ConditionalSplashResolver()

    @Test
    fun `deve exibir splash para qualquer usuario quando preferencia estiver ativa`() {
        assertTrue(
            resolver.shouldShow(
                deviceSerial = "qualquer-serial",
                userNickname = "qualquer-usuario",
                splashAtivo = true
            )
        )
    }

    @Test
    fun `nao deve exibir splash quando usuario desativar preferencia`() {
        assertFalse(
            resolver.shouldShow(
                deviceSerial = "RXGL20862QW",
                userNickname = "thiagoss",
                splashAtivo = false
            )
        )
    }
}
