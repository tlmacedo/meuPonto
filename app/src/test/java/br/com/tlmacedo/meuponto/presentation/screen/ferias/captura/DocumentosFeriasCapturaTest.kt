package br.com.tlmacedo.meuponto.presentation.screen.ferias.captura

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import br.com.tlmacedo.meuponto.presentation.components.AusenciaBanner
import br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos.DocumentoPdfPreview
import br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos.FontePaginasPdf
import br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos.DocumentoPendente
import br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos.DocumentosFeriasContent
import br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos.DocumentosFeriasUiState
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.HomeConfig
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Capturas da janela de documentos das férias (vazia, lista, diálogo de tipo/nome, erro de PDF grande,
 * pré-visualização de PDF) e do cartão da Home com o ícone e o contador, nas 4 configurações do harness.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class DocumentosFeriasCapturaTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun doc(id: Long, tipo: TipoDocumentoFerias, nome: String?, pdf: Boolean, minutos: Long) = DocumentoFerias(
        id = id, ausenciaId = 7, tipo = tipo, nome = nome,
        arquivoPath = "ausencias/documentos_ferias/emprego_1/ausencia_7/$id.${if (pdf) "pdf" else "jpg"}",
        mimeType = if (pdf) "application/pdf" else "image/jpeg",
        tamanhoBytes = 482_000, hash = null,
        criadoEm = LocalDateTime.of(2026, 10, 12, 9, 30).minusMinutes(minutos),
    )

    private val tres = listOf(
        doc(3, TipoDocumentoFerias.OUTRO, "Comprovante de depósito do adiantamento do 13º", false, 0),
        doc(2, TipoDocumentoFerias.RECIBO_FERIAS, null, false, 60),
        doc(1, TipoDocumentoFerias.AVISO_FERIAS, null, true, 120),
    )

    private fun ausenciaFerias() = Ausencia(
        id = 7, empregoId = 1, tipo = TipoAusencia.Ferias,
        dataInicio = LocalDate.of(2026, 10, 12), dataFim = LocalDate.of(2026, 10, 31),
    )

    private fun capturar(
        nome: String,
        config: HomeConfig,
        tema: String,
        dialogo: Boolean = false,
        congelarRelogio: Boolean = false,
        conteudo: @Composable () -> Unit,
    ) {
        RuntimeEnvironment.setQualifiers(config.qualifiers)
        RuntimeEnvironment.setFontScale(config.fonte)
        composeRule.mainClock.autoAdvance = !congelarRelogio
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema, estiloVisualForcado = "material3") {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (config.comCascaDoAparelho) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.widthIn(max = 840.dp).fillMaxSize()) { conteudo() }
                        }
                    } else {
                        conteudo()
                    }
                }
            }
        }
        if (congelarRelogio) composeRule.mainClock.advanceTimeBy(600)
        val arquivo = "$DIRETORIO/docs_${nome}_${config.rotulo}${if (tema == "dark") "_escuro" else ""}.png"
        if (dialogo) composeRule.onNode(isDialog()).captureRoboImage(arquivo) else composeRule.onRoot().captureRoboImage(arquivo)
    }

    private fun janela(nome: String, estado: DocumentosFeriasUiState, config: HomeConfig, tema: String = "light", dialogo: Boolean = false) =
        capturar(nome, config, tema, dialogo, congelarRelogio = estado.mensagem != null) {
            DocumentosFeriasContent(
                uiState = estado, aoEscolherOrigem = {}, aoConfirmarTipo = { _, _ -> }, aoCancelarTipo = {},
                aoAbrirDocumento = {}, aoExcluirDocumento = {}, aoConsumirMensagem = {},
            )
        }

    private fun cartao(nome: String, quantidade: Int, config: HomeConfig, tema: String = "light") =
        capturar(nome, config, tema) {
            Box(Modifier.padding(16.dp)) {
                AusenciaBanner(ausencia = ausenciaFerias(), quantidadeDocumentos = quantidade, onAbrirDocumentos = {})
            }
        }

    private fun pdf(): File {
        val f = File.createTempFile("aviso", ".pdf")
        f.writeText(
            "%PDF-1.1\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n" +
                "3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 200 280]>>endobj\ntrailer<</Root 1 0 R>>\n%%EOF",
        )
        return f
    }

    /** Página A4 branca com linhas cinzas que imitam texto (o PdfRenderer real não roda na JVM). */
    private val PaginaFalsa = object : FontePaginasPdf<Bitmap> {
        override val quantidade = 1
        override fun renderizar(indice: Int, larguraPx: Int): Bitmap {
            val altura = larguraPx * 297 / 210
            val bmp = Bitmap.createBitmap(larguraPx, altura, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            val c = Canvas(bmp)
            val tinta = Paint().apply { color = android.graphics.Color.LTGRAY }
            for (i in 0 until 18) c.drawRect(larguraPx * 0.1f, altura * (0.08f + i * 0.045f), larguraPx * (0.9f - (i % 4) * 0.1f), altura * (0.08f + i * 0.045f) + 12f, tinta)
            return bmp
        }
        override fun close() = Unit
    }

    private fun previa(config: HomeConfig, tema: String = "light") =
        capturar("pdf_previa", config, tema, dialogo = true) {
            DocumentoPdfPreview(
                titulo = "Aviso de férias", subtitulo = "PDF · 12/10/2026", arquivo = pdf(),
                aoCompartilhar = {}, aoAbrirNoLeitor = {}, aoFechar = {}, abrirFonte = { PaginaFalsa },
            )
        }

    private val vazia = DocumentosFeriasUiState(carregando = false, ausenciaId = 7)
    private val lista = vazia.copy(documentos = tres)
    private val dialogoTipo = lista.copy(pendente = DocumentoPendente("content://x/1".toUri(), TipoDocumentoFerias.AVISO_FERIAS))
    private val erro = lista.copy(mensagem = "O arquivo tem mais de 25 MB. Escolha um arquivo menor.")

    // Janela vazia
    @Test fun vazia_telefone() = janela("vazia", vazia, HomeConfig.TELEFONE)
    @Test fun vazia_telefoneEscuro() = janela("vazia", vazia, HomeConfig.TELEFONE, "dark")
    @Test fun vazia_fonte2x() = janela("vazia", vazia, HomeConfig.FONTE_GRANDE)
    @Test fun vazia_tabletRetrato() = janela("vazia", vazia, HomeConfig.TABLET_RETRATO)
    @Test fun vazia_tabletPaisagem() = janela("vazia", vazia, HomeConfig.TABLET_PAISAGEM)

    // Lista
    @Test fun lista_telefone() = janela("lista", lista, HomeConfig.TELEFONE)
    @Test fun lista_telefoneEscuro() = janela("lista", lista, HomeConfig.TELEFONE, "dark")
    @Test fun lista_fonte2x() = janela("lista", lista, HomeConfig.FONTE_GRANDE)
    @Test fun lista_tabletRetrato() = janela("lista", lista, HomeConfig.TABLET_RETRATO)
    @Test fun lista_tabletPaisagem() = janela("lista", lista, HomeConfig.TABLET_PAISAGEM)

    // Diálogo de tipo e nome
    // Só em telas largas: no Robolectric qualquer AlertDialog com campo de texto não fica ocioso em janelas
    // abaixo de 600dp (reproduzido com um AlertDialog puro do Material, sem código do app).
    @Test fun dialogoTipo_tabletRetratoEscuro() = janela("dialogo_tipo", dialogoTipo, HomeConfig.TABLET_RETRATO, "dark", dialogo = true)
    @Test fun dialogoTipo_tabletPaisagemFonte2x() = janela("dialogo_tipo", dialogoTipo, HomeConfig.TABLET_PAISAGEM_FONTE_GRANDE, dialogo = true)
    @Test fun dialogoTipo_tabletRetrato() = janela("dialogo_tipo", dialogoTipo, HomeConfig.TABLET_RETRATO, dialogo = true)
    @Test fun dialogoTipo_tabletPaisagem() = janela("dialogo_tipo", dialogoTipo, HomeConfig.TABLET_PAISAGEM, dialogo = true)

    // Erro de PDF grande
    @Test fun erroGrande_telefone() = janela("erro_pdf_grande", erro, HomeConfig.TELEFONE)
    @Test fun erroGrande_telefoneEscuro() = janela("erro_pdf_grande", erro, HomeConfig.TELEFONE, "dark")
    @Test fun erroGrande_fonte2x() = janela("erro_pdf_grande", erro, HomeConfig.FONTE_GRANDE)
    @Test fun erroGrande_tabletRetrato() = janela("erro_pdf_grande", erro, HomeConfig.TABLET_RETRATO)
    @Test fun erroGrande_tabletPaisagem() = janela("erro_pdf_grande", erro, HomeConfig.TABLET_PAISAGEM)

    // Pré-visualização de PDF
    @Test fun previa_telefone() = previa(HomeConfig.TELEFONE)
    @Test fun previa_telefoneEscuro() = previa(HomeConfig.TELEFONE, "dark")
    @Test fun previa_fonte2x() = previa(HomeConfig.FONTE_GRANDE)
    @Test fun previa_tabletRetrato() = previa(HomeConfig.TABLET_RETRATO)
    @Test fun previa_tabletPaisagem() = previa(HomeConfig.TABLET_PAISAGEM)

    // Cartão da férias com ícone e contador
    @Test fun cartao1_telefone() = cartao("cartao_1", 1, HomeConfig.TELEFONE)
    @Test fun cartao1_telefoneEscuro() = cartao("cartao_1", 1, HomeConfig.TELEFONE, "dark")
    @Test fun cartao1_fonte2x() = cartao("cartao_1", 1, HomeConfig.FONTE_GRANDE)
    @Test fun cartao1_tabletRetrato() = cartao("cartao_1", 1, HomeConfig.TABLET_RETRATO)
    @Test fun cartao1_tabletPaisagem() = cartao("cartao_1", 1, HomeConfig.TABLET_PAISAGEM)
    @Test fun cartao3_telefone() = cartao("cartao_3", 3, HomeConfig.TELEFONE)
    @Test fun cartao3_telefoneEscuro() = cartao("cartao_3", 3, HomeConfig.TELEFONE, "dark")
    @Test fun cartao3_fonte2x() = cartao("cartao_3", 3, HomeConfig.FONTE_GRANDE)
    @Test fun cartao3_tabletRetrato() = cartao("cartao_3", 3, HomeConfig.TABLET_RETRATO)
    @Test fun cartao3_tabletPaisagem() = cartao("cartao_3", 3, HomeConfig.TABLET_PAISAGEM)

    private companion object {
        const val DIRETORIO = "src/test/snapshots/ferias"
    }
}
