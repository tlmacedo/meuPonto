package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

/** Folha de localização: endereço só quando gravado, coordenadas com ponto decimal e endereço do mapa. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class LocalizacaoModalTest {

    @get:Rule
    val compose = createComposeRule()

    private val localeOriginal = Locale.getDefault()

    /** O idioma do aparelho da maioria dos usuários: nele o separador decimal padrão é vírgula. */
    @Before
    fun usarPortugues() = Locale.setDefault(Locale.forLanguageTag("pt-BR"))

    @After
    fun devolverIdioma() = Locale.setDefault(localeOriginal)

    private fun ponto(endereco: String?, latitude: Double? = -3.119028) = Ponto(
        id = 7,
        empregoId = 5,
        dataHora = LocalDateTime.of(2026, 10, 12, 8, 2),
        horaConsiderada = LocalTime.of(8, 2),
        latitude = latitude,
        longitude = -60.021731,
        endereco = endereco
    )

    private fun abrir(ponto: Ponto, tipo: TipoPonto = TipoPonto.ENTRADA, aoFechar: () -> Unit = {}) =
        compose.setContent {
            MeuPontoTheme(temaForcado = "light") { LocalizacaoConteudo(ponto, tipo, onDismiss = aoFechar) }
        }

    @Test
    fun `endereco gravado aparece, com as coordenadas em ponto decimal`() {
        abrir(ponto("Avenida Exemplo, Centro"))

        compose.onNodeWithText("Localização da entrada").assertExists()
        compose.onNodeWithText("Endereço").assertExists()
        compose.onNodeWithText("Avenida Exemplo, Centro").assertExists()
        compose.onNodeWithText("-3.119028").assertExists()
        compose.onNodeWithText("-60.021731").assertExists()
    }

    @Test
    fun `endereco nulo nao mostra a linha`() {
        abrir(ponto(null), TipoPonto.SAIDA)

        compose.onNodeWithText("Localização da saída").assertExists()
        compose.onNodeWithText("Endereço").assertDoesNotExist()
        compose.onNodeWithText("Latitude").assertExists()
    }

    @Test
    fun `endereco em branco nao mostra a linha`() {
        abrir(ponto("  "))

        compose.onNodeWithText("Endereço").assertDoesNotExist()
    }

    @Test
    fun `sem coordenadas mostra o aviso e nao oferece o mapa`() {
        abrir(ponto(null, latitude = null))

        compose.onNodeWithText("Localização não disponível").assertExists()
        compose.onNodeWithText("Abrir no Google Maps").assertDoesNotExist()
    }

    @Test
    fun `so o X fecha, sem botao Fechar no rodape`() {
        var fechou = 0
        abrir(ponto(null), aoFechar = { fechou++ })

        compose.onNodeWithText("Fechar").assertDoesNotExist()
        compose.onNodeWithContentDescription("Fechar").assertHasClickAction().performClick()

        assertEquals(1, fechou)
    }

    @Test
    fun `coordenada usa ponto decimal mesmo em portugues`() {
        assertEquals("-3.119028", formatarCoordenada(-3.1190281))
    }

    @Test
    fun `endereco do mapa leva as coordenadas e o rotulo codificado`() {
        assertEquals(
            "geo:-3.500000,-60.250000?q=-3.500000,-60.250000(Ponto)",
            uriDoMapa(-3.5, -60.25, "Ponto").toString()
        )
        assertEquals(
            "geo:-3.500000,-60.250000?q=-3.500000,-60.250000(Batida%20de%20sa%C3%ADda)",
            uriDoMapa(-3.5, -60.25, "Batida de saída").toString()
        )
    }

    @Test
    fun `parenteses do rotulo nao fecham o marcador antes da hora`() {
        assertEquals(
            "geo:-3.500000,-60.250000?q=-3.500000,-60.250000(Ponto%20%28sede%29)",
            uriDoMapa(-3.5, -60.25, "Ponto (sede)").toString()
        )
    }

    @Test
    fun `coordenada perto de zero nao vira notacao cientifica nos enderecos`() {
        assertEquals(
            "geo:0.000500,-0.000250?q=0.000500,-0.000250(Ponto)",
            uriDoMapa(0.0005, -0.00025, "Ponto").toString()
        )
        assertEquals(
            "https://www.google.com/maps?q=0.000500,-0.000250",
            uriDoNavegador(0.0005, -0.00025).toString()
        )
    }
}
