package br.com.tlmacedo.meuponto.data.local.restauracao

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** O texto enviado ao suporte (C-122, P27): o bastante para entender a parada, e nada da pessoa. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DiagnosticoRestauracaoTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val pastas = PastasRestauracao.de(context)

    @After
    fun desfazer() = PortaoDaPartida.redefinir()

    @Test
    fun `traz motivo, estado, item, etapa e contagens, sem nada da pessoa`() {
        CenarioRestauracao(temporaria.root, TipoPacote.COMPLETO, pastas = pastas).montar(EstadoRestauracao.CONFERINDO)
        val foto = File(pastas.antigo(EstadoRestauracao.CONFERINDO), "comprovantes/2026/Padaria Aurora joana@exemplo.com.jpg")
        check(foto.parentFile!!.isDirectory || foto.parentFile!!.mkdirs())
        foto.writeBytes(ByteArray(2 * 1024 * 1024))
        PortaoDaPartida.decidir(
            ResultadoDaPartida.Parada(
                MotivoParada.BANCO_NAO_PASSOU, EstadoRestauracao.CONFERINDO, ItemRestaurado.BANCO, "abertura e conferência"
            )
        )

        val texto = diagnosticoDaRestauracao(context)
        assertThat(texto).startsWith(
            "Meu Ponto: diagnóstico da restauração\nmotivo: BANCO_NAO_PASSOU\nestado: conferindo\nitem: banco\n" +
                "etapa: abertura e conferência\n"
        )
        assertThat(texto).containsMatch("comprovantes antigo: \\d+ arquivos?, 2,0 MB")
        assertThat(texto).containsMatch("espaço livre: [\\d,]+ .B")
        assertThat(texto).containsMatch("app: .+ \\(\\d+\\) \\| dados: $VERSAO_DO_BANCO")
        assertThat(texto).contains("Android: 15 (API 35)")
        for (daPessoa in listOf("Padaria", "Aurora", "joana", "@", ".jpg", ".db", context.filesDir.path, "comprovantes/", "2026/")) {
            assertThat(texto).doesNotContain(daPessoa)
        }
    }

    @Test
    fun `sem estado conhecido ainda ha o que enviar`() {
        PortaoDaPartida.decidir(ResultadoDaPartida.Parada(MotivoParada.PASTA_ILEGIVEL, null, null, "AccessDeniedException"))
        val texto = diagnosticoDaRestauracao(context)
        assertThat(texto).contains("motivo: PASTA_ILEGIVEL\nestado: -\nitem: -\netapa: AccessDeniedException\nespaço livre")
    }
}
