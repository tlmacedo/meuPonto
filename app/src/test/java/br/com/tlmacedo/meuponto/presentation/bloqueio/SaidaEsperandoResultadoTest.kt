package br.com.tlmacedo.meuponto.presentation.bloqueio

import android.app.Activity
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** O login da nuvem abre o navegador e volta: a saída precisa estar marcada antes de o app sair (C-100). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SaidaEsperandoResultadoTest {

    @Test
    fun loginDaNuvemMarcaASaidaAntesDeAbrirONavegador() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        var abertasNaHoraDaMarca: Any? = "sem marca"

        abrirLoginDaNuvem(activity, "https://exemplo.invalid/auth") {
            abertasNaHoraDaMarca = shadowOf(activity).peekNextStartedActivity()
        }

        assertThat(abertasNaHoraDaMarca).isNull()
        assertThat(shadowOf(activity).nextStartedActivity.dataString)
            .isEqualTo("https://exemplo.invalid/auth")
    }
}
