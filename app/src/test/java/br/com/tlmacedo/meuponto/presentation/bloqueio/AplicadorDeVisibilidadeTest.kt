package br.com.tlmacedo.meuponto.presentation.bloqueio

import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoBloqueio
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoVisibilidade
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.privacidade.RegraDeVisibilidade
import br.com.tlmacedo.meuponto.domain.usecase.privacidade.VisibilidadeDaJanela
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AplicadorDeVisibilidadeTest {

    private val controlador: ActivityController<ComponentActivity> =
        Robolectric.buildActivity(ComponentActivity::class.java).create()
    private val activity = controlador.get()

    private fun segura() =
        activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0

    private fun preferenciasCom(
        fluxo: Flow<ConfiguracaoVisibilidade>,
        bloqueio: Flow<ConfiguracaoBloqueio> = MutableStateFlow(ConfiguracaoBloqueio()),
    ) = mockk<PreferenciasRepository> {
        every { observarConfiguracaoVisibilidade() } returns fluxo
        every { observarConfiguracaoBloqueio() } returns bloqueio
    }

    private fun iniciar() {
        controlador.start().resume()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `aplicar liga e limpa o FLAG_SECURE`() {
        AplicadorDeVisibilidade.aplicar(activity, VisibilidadeDaJanela(true, false))
        assertThat(segura()).isTrue()

        AplicadorDeVisibilidade.aplicar(activity, VisibilidadeDaJanela(false, true))
        assertThat(segura()).isFalse()
    }

    @Test
    fun `janela fica protegida enquanto a preferencia nao chegou`() {
        val fluxo = MutableSharedFlow<ConfiguracaoVisibilidade>(extraBufferCapacity = 4)

        AplicadorDeVisibilidade.acompanhar(activity, preferenciasCom(fluxo))
        assertThat(segura()).isTrue()

        iniciar()
        assertThat(segura()).isTrue()

        fluxo.tryEmit(ConfiguracaoVisibilidade())
        shadowOf(Looper.getMainLooper()).idle()
        assertThat(segura()).isFalse()

        fluxo.tryEmit(ConfiguracaoVisibilidade(bloquearCaptura = true))
        shadowOf(Looper.getMainLooper()).idle()
        assertThat(segura()).isTrue()
    }

    @Test
    fun `falha ao ler a preferencia mantem a janela protegida sem derrubar a tela`() {
        // Falha de corrotina sem tratamento só chega ao handler da thread: sem capturá-la, o teste passaria.
        val semTratamento = mutableListOf<Throwable>()
        val anterior = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, erro -> semTratamento += erro }
        try {
            AplicadorDeVisibilidade.acompanhar(activity, preferenciasCom(flow { throw IOException("x") }))
            iniciar()
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(anterior)
        }

        assertThat(semTratamento).isEmpty()
        assertThat(segura()).isTrue()
    }

    @Test
    fun `falha de leitura seguida de sucesso libera a janela`() {
        var tentativas = 0
        val fluxo = flow {
            if (tentativas++ == 0) throw IOException("x")
            emit(ConfiguracaoVisibilidade())
        }

        AplicadorDeVisibilidade.acompanhar(activity, preferenciasCom(fluxo))
        iniciar()
        assertThat(segura()).isTrue()

        // A nova tentativa espera no relógio do looper principal.
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2))
        assertThat(tentativas).isEqualTo(2)
        assertThat(segura()).isFalse()
    }

    @Test
    fun `a biometria ligada entra na regra e acompanha a mudanca`() {
        mockkObject(RegraDeVisibilidade)
        try {
            val bloqueio = MutableStateFlow(ConfiguracaoBloqueio())
            val visibilidade = ConfiguracaoVisibilidade()
            AplicadorDeVisibilidade.acompanhar(activity, preferenciasCom(MutableStateFlow(visibilidade), bloqueio))
            iniciar()
            verify { RegraDeVisibilidade.calcular(35, visibilidade, false) }

            bloqueio.value = ConfiguracaoBloqueio(biometria = true)
            shadowOf(Looper.getMainLooper()).idle()

            verify { RegraDeVisibilidade.calcular(35, visibilidade, true) }
        } finally {
            unmockkObject(RegraDeVisibilidade)
        }
    }
}
