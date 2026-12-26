package br.com.tlmacedo.meuponto.data.service

import android.content.Context
import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MarcadorExclusaoContaTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private fun marcador() =
        MarcadorExclusaoConta(mockk<Context> { every { noBackupFilesDir } returns pasta.root })

    @Test
    fun `sem gravacao nao ha marcador`() {
        assertThat(marcador().existe()).isFalse()
        assertThat(marcador().ler()).isNull()
    }

    @Test
    fun `fases e resultado sobrevivem a uma nova instancia`() {
        marcador().marcarInicio()
        assertThat(marcador().ler()).isEqualTo(EstadoExclusaoConta())

        marcador().registrarBancoApagado()
        assertThat(marcador().ler()).isEqualTo(EstadoExclusaoConta(bancoApagado = true))

        listOf(false to false, true to false, false to true, true to true).forEach { (conta, limpeza) ->
            val resultado = ResultadoExclusaoConta(conta, limpeza)
            marcador().registrarResultado(resultado)
            assertThat(marcador().ler()).isEqualTo(EstadoExclusaoConta(true, resultado))
        }
    }

    @Test
    fun `limpar remove o marcador`() {
        val marcador = marcador()
        marcador.marcarInicio()

        marcador.limpar()

        assertThat(marcador.existe()).isFalse()
        assertThat(pasta.root.listFiles()).isEmpty()
    }

    @Test
    fun `conteudo desconhecido obriga a conferir o banco`() {
        marcador().marcarInicio()
        File(pasta.root, "exclusao_conta_em_andamento").writeText("???")

        assertThat(marcador().ler()).isEqualTo(EstadoExclusaoConta(bancoApagado = false))
    }

    @Test
    fun `resultado truncado nao vale como sem pendencias e obriga a conferir o banco`() {
        val arquivo = File(pasta.root, "exclusao_conta_em_andamento")
        listOf("resultado", "resultado\ntrue", "resultado\ntrue\nxyz").forEach { conteudo ->
            arquivo.writeText(conteudo)

            assertThat(marcador().ler()).isEqualTo(EstadoExclusaoConta(bancoApagado = false))
        }
    }

    @Test
    fun `marcador encerrado que ficou no disco conta como ausente`() {
        File(pasta.root, "exclusao_conta_em_andamento").writeText("encerrada")

        assertThat(marcador().existe()).isFalse()
        assertThat(marcador().ler()).isNull()
    }
}
