package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import android.content.ActivityNotFoundException
import android.content.Intent
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FluxosDocumentosFeriasTest {

    @Test
    fun `escaneador indisponivel cai direto na camera comum`() {
        var escaneou = false
        var camera = 0

        FluxosDocumentosFerias.digitalizar(
            escaneadorDisponivel = false,
            iniciarEscaneador = { _ -> escaneou = true },
            abrirCamera = { camera++ }
        )

        assertThat(escaneou).isFalse()
        assertThat(camera).isEqualTo(1)
    }

    @Test
    fun `falha ao iniciar o escaneador cai na camera comum`() {
        var camera = 0

        FluxosDocumentosFerias.digitalizar(
            escaneadorDisponivel = true,
            iniciarEscaneador = { aoFalhar -> aoFalhar() },
            abrirCamera = { camera++ }
        )

        assertThat(camera).isEqualTo(1)
    }

    @Test
    fun `escaneador funcionando nao abre a camera`() {
        var escaneou = false
        var camera = 0

        FluxosDocumentosFerias.digitalizar(
            escaneadorDisponivel = true,
            iniciarEscaneador = { _ -> escaneou = true },
            abrirCamera = { camera++ }
        )

        assertThat(escaneou).isTrue()
        assertThat(camera).isEqualTo(0)
    }

    @Test
    fun `sem aplicativo de PDF avisa em vez de quebrar`() {
        var aviso: Int? = null

        FluxosDocumentosFerias.abrirNoLeitor(
            iniciar = { throw ActivityNotFoundException() },
            intent = Intent(Intent.ACTION_VIEW),
            aoFalhar = { aviso = it }
        )

        assertThat(recursosDeArquivo().getString(aviso!!)).isEqualTo("Nenhum aplicativo de PDF encontrado.")
    }

    @Test
    fun `com aplicativo de PDF inicia a intent e nao avisa`() {
        var iniciada: Intent? = null
        var aviso: Int? = null
        val intent = Intent(Intent.ACTION_VIEW)

        FluxosDocumentosFerias.abrirNoLeitor(
            iniciar = { iniciada = it },
            intent = intent,
            aoFalhar = { aviso = it }
        )

        assertThat(iniciada).isSameInstanceAs(intent)
        assertThat(aviso).isNull()
    }
}
