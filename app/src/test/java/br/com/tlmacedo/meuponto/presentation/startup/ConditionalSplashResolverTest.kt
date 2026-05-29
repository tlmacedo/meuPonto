package br.com.tlmacedo.meuponto.presentation.startup

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ConditionalSplashResolverTest {

    private val resolver = ConditionalSplashResolver()

    @Test
    fun `deve mostrar splash quando serial e apelido combinam`() {
        val shouldShow = resolver.shouldShow(
            deviceSerial = "RXGL20862QW",
            userNickname = "Thiago"
        )

        assertThat(shouldShow).isTrue()
    }

    @Test
    fun `deve ignorar maiusculas minusculas e espacos extras`() {
        val shouldShow = resolver.shouldShow(
            deviceSerial = "  rxgl20862qw  ",
            userNickname = "  tHiAgO  "
        )

        assertThat(shouldShow).isTrue()
    }

    @Test
    fun `nao deve mostrar splash quando serial for diferente`() {
        val shouldShow = resolver.shouldShow(
            deviceSerial = "ABC123",
            userNickname = "Thiago"
        )

        assertThat(shouldShow).isFalse()
    }

    @Test
    fun `nao deve mostrar splash quando apelido for diferente`() {
        val shouldShow = resolver.shouldShow(
            deviceSerial = "RXGL20862QW",
            userNickname = "ciclano"
        )

        assertThat(shouldShow).isFalse()
    }

    @Test
    fun `nao deve mostrar splash quando apelido for nulo ou vazio`() {
        assertThat(resolver.shouldShow("RXGL20862QW", null)).isFalse()
        assertThat(resolver.shouldShow("RXGL20862QW", "   ")).isFalse()
    }

    @Test
    fun `nao deve mostrar splash quando serial for nulo ou vazio`() {
        assertThat(resolver.shouldShow(null, "Thiago")).isFalse()
        assertThat(resolver.shouldShow("   ", "Thiago")).isFalse()
    }
}
