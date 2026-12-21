package br.com.tlmacedo.meuponto.presentation.screen.home.captura

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.RegistrarPhotoPickerCard
import br.com.tlmacedo.meuponto.presentation.components.foto.FotoSourceConteudo
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Capturas da folha "Adicionar comprovante" e do cartão "Comprovante" do modal de registro (escuro, 360dp). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class ComprovanteRegistroCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun capturar(nome: String, fonte: Float, conteudo: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(modifier = Modifier.padding(20.dp)) { conteudo() }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/$nome.png")
    }

    @Composable
    private fun Cartao(foto: Boolean, falhou: Boolean = false) = RegistrarPhotoPickerCard(
        fotoUri = if (foto) Uri.parse("content://teste/comprovante") else null,
        isProcessingOcr = false,
        ocrFalhou = falhou,
        ocrHabilitado = true,
        nsrHabilitado = true,
        accentColor = MaterialTheme.colorScheme.error,
        onCapturarFoto = {},
        onReprocessarOcr = {},
        onRemoverFoto = {}
    )

    @Composable
    private fun Folha() = FotoSourceConteudo(
        onDismiss = {}, onCameraSelected = {}, onGallerySelected = {}, ocrHabilitado = true
    )

    @Test
    fun folhaDeOrigem() = capturar("foto_source_folha", 1f) { Folha() }

    @Test
    fun folhaDeOrigem_fonteGrande() = capturar("foto_source_folha_fonte2", 2f) { Folha() }

    @Test
    fun cartaoSemFoto() = capturar("registro_comprovante_sem_foto", 1f) { Cartao(foto = false) }

    @Test
    fun cartaoSemFoto_fonteGrande() = capturar("registro_comprovante_sem_foto_fonte2", 2f) { Cartao(foto = false) }

    @Test
    fun cartaoComFoto() = capturar("registro_comprovante_com_foto", 1f) { Cartao(foto = true, falhou = true) }

    @Test
    fun cartaoComFoto_fonteGrande() =
        capturar("registro_comprovante_com_foto_fonte2", 2f) { Cartao(foto = true, falhou = true) }
}
