package br.com.tlmacedo.meuponto.chamados

import android.content.Context
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoDeviceInfoCollector
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageService
import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.util.logging.AppLogCollector
import br.com.tlmacedo.meuponto.util.security.ChamadoSyncHasher
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import org.junit.Before
import org.junit.Test

class ChamadoPackageServiceNomeArquivoTest {

    private lateinit var service: ChamadoPackageService

    @Before
    fun setup() {
        service = ChamadoPackageService(
            context = mockk<Context>(relaxed = true),
            syncHasher = mockk<ChamadoSyncHasher>(relaxed = true),
            appLogCollector = mockk<AppLogCollector>(relaxed = true),
            deviceInfoCollector = mockk<ChamadoDeviceInfoCollector>(relaxed = true),
            textosPtBr = mockk<Textos>(relaxed = true)
        )
    }

    @Test
    fun `sequencia 1 deve gerar nome sem sufixo rev`() {
        val nome = invocarNomeArquivoZip(
            identificador = "CHM-20260523-92595894",
            titulo = "play store não atualiza",
            sequencia = 1
        )

        assertThat(nome).isEqualTo("CHM-20260523-92595894_play_store_nao_atualiza.zip")
    }

    @Test
    fun `sequencia 2 deve gerar nome com rev02`() {
        val nome = invocarNomeArquivoZip(
            identificador = "CHM-20260523-92595894",
            titulo = "play store não atualiza",
            sequencia = 2
        )

        assertThat(nome).isEqualTo("CHM-20260523-92595894_play_store_nao_atualiza_rev02.zip")
    }

    @Test
    fun `sequencia 4 deve gerar nome com rev04`() {
        val nome = invocarNomeArquivoZip(
            identificador = "CHM-20260523-92595894",
            titulo = "play store não atualiza",
            sequencia = 4
        )

        assertThat(nome).isEqualTo("CHM-20260523-92595894_play_store_nao_atualiza_rev04.zip")
    }

    @Test
    fun `nome gerado nao deve usar prefixos antigos`() {
        val nome = invocarNomeArquivoZip(
            identificador = "CHM-20260523-92595894",
            titulo = "play store não atualiza",
            sequencia = 3
        )

        assertThat(nome.startsWith("chamado_")).isFalse()
        assertThat(nome.startsWith("retorno_")).isFalse()
        assertThat(nome.startsWith("resposta_")).isFalse()
        assertThat(nome).isEqualTo("CHM-20260523-92595894_play_store_nao_atualiza_rev03.zip")
    }

    private fun invocarNomeArquivoZip(
        identificador: String,
        titulo: String,
        sequencia: Int
    ): String {
        val metodo = service::class.java.getDeclaredMethod(
            "nomeArquivoZip",
            String::class.java,
            String::class.java,
            Int::class.javaPrimitiveType
        )
        metodo.isAccessible = true
        return metodo.invoke(service, identificador, titulo, sequencia) as String
    }
}
