package br.com.tlmacedo.meuponto.presentation.screen.home

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TextoNoDiaTest {
    private val hoje = LocalDate.of(2026, 10, 12)

    @Test
    fun `dia passado diz para qual dia o registro vai`() {
        assertThat(textoNoDia(recursos, LocalDate.of(2026, 10, 9), hoje)).isEqualTo("no dia 09/10")
    }

    @Test
    fun `de outro ano leva o ano`() {
        assertThat(textoNoDia(recursos, LocalDate.of(2025, 12, 14), hoje)).isEqualTo("no dia 14/12/2025")
    }

    @Test
    fun `hoje e futuro mostram o relogio`() {
        assertThat(textoNoDia(recursos, hoje, hoje)).isNull()
        assertThat(textoNoDia(recursos, hoje.plusDays(1), hoje)).isNull()
    }
}
