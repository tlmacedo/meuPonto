package br.com.tlmacedo.meuponto.data.local.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.util.security.SecureTokenStorage
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ChamadoSyncPreferencesExclusaoTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val tokens = mockk<SecureTokenStorage>(relaxed = true)

    @Test
    fun `limpeza da exclusao apaga tambem instalacao, url e erro`() {
        val preferencias = ChamadoSyncPreferences(context, tokens)
        val instalacao = preferencias.installationId
        preferencias.syncCursor = 7L
        preferencias.bootstrapConcluido = true
        preferencias.ultimaBaseUrlOk = "https://exemplo"
        preferencias.registrarTentativa("ERRO", "falhou")

        preferencias.limparParaExclusaoConta()

        assertThat(preferencias.diagnostico.value.baseUrl).isNull()
        assertThat(preferencias.diagnostico.value.ultimoErro).isNull()
        assertThat(preferencias.diagnostico.value.ultimaTentativa).isNull()
        assertThat(preferencias.syncCursor).isEqualTo(0L)
        assertThat(preferencias.bootstrapConcluido).isFalse()
        assertThat(preferencias.installationId).isNotEqualTo(instalacao)
        verify { tokens.setToken(ChamadoSyncPreferences.KEY_CHAMADO_ACCESS_TOKEN, null) }
    }

    @Test
    fun `resetar o estado de sync continua preservando a instalacao`() {
        val preferencias = ChamadoSyncPreferences(context, tokens)
        val instalacao = preferencias.installationId

        preferencias.resetarEstadoSync()

        assertThat(preferencias.installationId).isEqualTo(instalacao)
    }
}
