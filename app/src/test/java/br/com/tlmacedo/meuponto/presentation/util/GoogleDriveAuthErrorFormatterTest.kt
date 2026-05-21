package br.com.tlmacedo.meuponto.presentation.util

import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GoogleDriveAuthErrorFormatterTest {

    @Test
    fun `cancelamento usa mensagem amigavel sem detalhe tecnico fora do releaseDebug`() {
        val mensagem = mensagemErroAutenticacaoGoogleDrive(
            causa = ApiException(Status(CommonStatusCodes.CANCELED)),
            incluirDetalhesTecnicos = false
        )

        assertThat(mensagem).isEqualTo("Login cancelado")
    }

    @Test
    fun `erro de rede usa mensagem amigavel`() {
        val mensagem = mensagemErroAutenticacaoGoogleDrive(
            causa = ApiException(Status(CommonStatusCodes.NETWORK_ERROR)),
            incluirDetalhesTecnicos = false
        )

        assertThat(mensagem).isEqualTo("Erro de rede. Verifique sua conexão")
    }

    @Test
    fun `erro generico nao expoe detalhe tecnico fora do releaseDebug`() {
        val mensagem = mensagemErroAutenticacaoGoogleDrive(
            causa = IllegalStateException("segredo tecnico"),
            incluirDetalhesTecnicos = false
        )

        assertThat(mensagem).isEqualTo("Não foi possível confirmar a conexão com Google Drive")
        assertThat(mensagem).doesNotContain("IllegalStateException")
        assertThat(mensagem).doesNotContain("segredo tecnico")
    }

    @Test
    fun `releaseDebug inclui detalhe tecnico truncado`() {
        val mensagem = mensagemErroAutenticacaoGoogleDrive(
            causa = ApiException(Status(10, "OAuth mal configurado")),
            incluirDetalhesTecnicos = true
        )

        assertThat(mensagem).startsWith("Não foi possível confirmar a conexão com Google Drive")
        assertThat(mensagem).contains("ApiException")
        assertThat(mensagem).contains("status=10")
    }
}
