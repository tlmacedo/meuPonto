package br.com.tlmacedo.meuponto.data.service

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.util.security.SecureTokenStorage
import com.google.common.truth.Truth.assertThat
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class LimpezaDadosUsuarioTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val preferencias = mockk<PreferenciasRepository>(relaxed = true)
    private val globais = mockk<PreferenciasGlobaisDataStore>(relaxed = true)
    private val notificacoes = mockk<NotificacaoDiaRepository>(relaxed = true)
    private val tokens = mockk<SecureTokenStorage>(relaxed = true)
    private val chamados = mockk<ChamadoSyncPreferences>(relaxed = true)

    private val limpeza = LimpezaDadosUsuario(
        context, preferencias, globais, mockk(relaxed = true), notificacoes,
        tokens, chamados, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true)
    )

    private fun arquivo(base: File, caminho: String) =
        File(base, caminho).apply {
            parentFile?.mkdirs()
            writeText(CONTEUDO)
        }

    @Test
    fun `apagarDados remove arquivos, preferencias e tokens`() = runBlocking {
        val apagados = listOf("comprovantes/1/a.jpg", ".trash/b.jpg", "logos/c.png", "chamados/X/d.json")
            .map { arquivo(context.filesDir, it) } + arquivo(context.cacheDir, "temp_camera/e.jpg")
        val log = arquivo(context.filesDir, "logs/app.log")
        val catalogoRemoto = arquivo(context.filesDir, "notificacoes/catalogo.json")

        val falhas = limpeza.apagarDados()

        assertThat(falhas).isEmpty()
        assertThat(apagados.filter { it.exists() }).isEmpty()
        // O logger segue ativo e pode recriar o arquivo; o que importa é o conteúdo antigo sumir.
        assertThat(log.exists() && CONTEUDO in log.readText()).isFalse()
        assertThat(catalogoRemoto.exists()).isTrue()
        coVerify { preferencias.limparTudo() }
        coVerify { globais.limparTudo() }
        coVerify { notificacoes.limparTudo() }
        verify { tokens.clearAll() }
        verify { chamados.resetarEstadoSync() }
    }

    @Test
    fun `apagarDados informa a pasta que nao pode ser apagada e segue com as demais`() = runBlocking {
        val preso = arquivo(context.filesDir, "comprovantes/1/a.jpg")
        val logo = arquivo(context.filesDir, "logos/c.png")
        preso.parentFile!!.setWritable(false)

        try {
            val falhas = limpeza.apagarDados()

            assertThat(falhas).contains("pasta:comprovantes")
            assertThat(logo.exists()).isFalse()
        } finally {
            preso.parentFile!!.setWritable(true)
        }
    }

    private companion object {
        const val CONTEUDO = "registro-anterior-do-usuario"
    }
}
