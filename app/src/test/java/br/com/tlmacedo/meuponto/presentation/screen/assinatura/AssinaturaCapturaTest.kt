package br.com.tlmacedo.meuponto.presentation.screen.assinatura

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaUsuario
import br.com.tlmacedo.meuponto.domain.model.assinatura.EstadoCompraAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.PeriodoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ProdutoAssinatura
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da Assinatura redesenhada: sem assinatura com planos, Premium ativo, erro de compra e carregando.
 * Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com `-Proborazzi.test.record=true`; saída em
 * `src/test/snapshots/assinatura/`. Sem Hilt: usa [AssinaturaCorpo]. Os planos abaixo são dados de exemplo
 * só do teste (na tela vêm do Google Play).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class AssinaturaCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val planos = listOf(
        ProdutoAssinatura("mensal_teste", "Plano mensal", "Cobrança todo mês.", "R$ 0,00", PeriodoAssinatura.MENSAL),
        ProdutoAssinatura("anual_teste", "Plano anual", "Cobrança uma vez por ano.", "R$ 0,00", PeriodoAssinatura.ANUAL, destaque = true),
    )

    private val semAssinatura = AssinaturaUiState(produtos = planos, estadoCompra = EstadoCompraAssinatura.Idle)
    private val premium = AssinaturaUiState(
        assinatura = AssinaturaUsuario(usuarioId = "teste", plano = PlanoAssinatura.values().first { it.isPago }),
        produtos = planos,
    )
    private val erro = semAssinatura.copy(estadoCompra = EstadoCompraAssinatura.Erro("Não foi possível concluir a compra. Tente novamente."))
    private val carregando = AssinaturaUiState(estadoCompra = EstadoCompraAssinatura.Carregando)

    private fun gravar(nome: String, fonte: Float, tema: String, estado: AssinaturaUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AssinaturaCorpo(
                        uiState = estado,
                        comprarHabilitado = !estado.isPremiumAtivo,
                        onComprar = {},
                        onRestaurar = {},
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/assinatura/$nome.png")
    }

    @Test fun planos_escuro() = gravar("planos_escuro", 1f, "dark", semAssinatura)
    @Test fun planos_claro() = gravar("planos_claro", 1f, "light", semAssinatura)
    @Test fun planos_escuro_fonte2x() = gravar("planos_escuro_fonte2x", 2f, "dark", semAssinatura)
    @Test fun planos_claro_fonte2x() = gravar("planos_claro_fonte2x", 2f, "light", semAssinatura)

    @Test fun premium_escuro() = gravar("premium_escuro", 1f, "dark", premium)
    @Test fun premium_claro() = gravar("premium_claro", 1f, "light", premium)
    @Test fun premium_escuro_fonte2x() = gravar("premium_escuro_fonte2x", 2f, "dark", premium)
    @Test fun premium_claro_fonte2x() = gravar("premium_claro_fonte2x", 2f, "light", premium)

    @Test fun erro_escuro() = gravar("erro_escuro", 1f, "dark", erro)
    @Test fun erro_claro() = gravar("erro_claro", 1f, "light", erro)
    @Test fun erro_escuro_fonte2x() = gravar("erro_escuro_fonte2x", 2f, "dark", erro)
    @Test fun erro_claro_fonte2x() = gravar("erro_claro_fonte2x", 2f, "light", erro)

    @Test fun carregando_escuro() = gravar("carregando_escuro", 1f, "dark", carregando)
    @Test fun carregando_claro() = gravar("carregando_claro", 1f, "light", carregando)
    @Test fun carregando_escuro_fonte2x() = gravar("carregando_escuro_fonte2x", 2f, "dark", carregando)
    @Test fun carregando_claro_fonte2x() = gravar("carregando_claro_fonte2x", 2f, "light", carregando)
}
