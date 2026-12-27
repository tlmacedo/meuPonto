package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da Privacidade redesenhada (cartão neutro com 3 seções recolhíveis, LinhaSwitch, CampoTexto no diálogo):
 * Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×, mais o diálogo de exclusão. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/privacidade/`. Sem Hilt: usa o corpo sem estado.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class PrivacidadeCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravarTela(
        nome: String,
        fonte: Float,
        tema: String,
        estado: PrivacidadeUiState,
        sdk: Int = 35,
        recolher: List<String> = emptyList(),
        mostrar: String? = null,
        tocar: String? = null,
    ) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PrivacidadeCorpo(
                        uiState = estado, alvoBusca = null, alvoDestacado = null,
                        onBiometria = {}, onBloqueioAutomatico = {}, onEscolherTempo = {}, onOcultarRecentes = {}, onBloquearCaptura = {},
                        onExportar = {}, onExcluir = {}, sdk = sdk,
                    )
                }
            }
        }
        // Fecha os outros grupos para o que interessa caber no quadro (o cabeçalho alterna o grupo).
        recolher.forEach { composeRule.onNodeWithText(it).performScrollTo().performClick() }
        // Recolher um grupo rola a tela: volta para a linha que se quer ver.
        mostrar?.let { composeRule.onNodeWithText(it).performScrollTo() }
        val arquivo = "src/test/snapshots/privacidade/$nome.png"
        if (tocar == null) {
            composeRule.onRoot().captureRoboImage(arquivo)
            return
        }
        // O toque abre o menu do campo, que é uma janela à parte: a captura é da tela inteira.
        composeRule.onNodeWithText(tocar).performScrollTo().performClick()
        composeRule.waitForIdle()
        captureScreenRoboImage(arquivo)
    }

    private val comBiometria = PrivacidadeUiState(biometriaHabilitada = true, ocultarRecentes = true)

    @Test fun escuro() = gravarTela("escuro", 1f, "dark", comBiometria)

    @Test fun claro_sem_biometria() = gravarTela("claro_sem_biometria", 1f, "light", PrivacidadeUiState(ocultarRecentes = true))

    @Test fun escuro_fonte2x() = gravarTela("escuro_fonte2x", 2f, "dark", comBiometria)

    @Test fun claro_fonte2x() = gravarTela("claro_fonte2x", 2f, "light", comBiometria)

    private val asDuasChaves = PrivacidadeUiState(ocultarRecentes = true, bloquearCaptura = true)
    private val outrosGrupos = listOf("Proteção do App", "Meus Dados")

    @Test fun visibilidade_escuro() =
        gravarTela("visibilidade_escuro", 1f, "dark", asDuasChaves, recolher = outrosGrupos)

    @Test fun visibilidade_escuro_fonte2x() =
        gravarTela("visibilidade_escuro_fonte2x", 2f, "dark", asDuasChaves, recolher = outrosGrupos)

    /** Android 12: a descrição longa (também bloqueia capturas) é o caso com mais risco de corte. */
    @Test fun visibilidade_android12_fonte2x() =
        gravarTela("visibilidade_android12_fonte2x", 2f, "dark", asDuasChaves, sdk = 32, recolher = outrosGrupos)

    /** Grupo fechado: o resumo cita as duas chaves. */
    @Test fun visibilidade_fechada_fonte2x() = gravarTela(
        "visibilidade_fechada_fonte2x", 2f, "dark", asDuasChaves,
        recolher = outrosGrupos + "Visibilidade",
    )

    private val meusDados = listOf("Meus Dados")

    @Test fun protecao_sem_bloqueio_de_tela() = gravarTela(
        "protecao_sem_bloqueio_de_tela", 1f, "dark",
        PrivacidadeUiState(semBloqueioDeTela = true), recolher = meusDados,
    )

    /** Com a biometria, "Ocultar na tela de recentes" aparece ligada e travada mesmo sem a preferência. */
    @Test fun biometria_ligada_recentes_travada() = gravarTela(
        "biometria_ligada_recentes_travada", 1f, "dark",
        PrivacidadeUiState(biometriaHabilitada = true), recolher = meusDados,
    )

    @Test fun biometria_ligada_claro_fonte2x() = gravarTela(
        "biometria_ligada_claro_fonte2x", 2f, "light",
        PrivacidadeUiState(biometriaHabilitada = true), recolher = meusDados,
        mostrar = "Bloqueio por biometria",
    )

    /** Android 12: a linha da biometria avisa da miniatura; a chave de recentes segue livre. */
    @Test fun biometria_android12_fonte2x() = gravarTela(
        "biometria_android12_fonte2x", 2f, "dark",
        PrivacidadeUiState(biometriaHabilitada = true), sdk = 32, recolher = meusDados,
        mostrar = "Bloqueio por biometria",
    )

    private val comAutomatico =
        PrivacidadeUiState(biometriaHabilitada = true, bloqueioAutomatico = true)
    private val soAProtecao = listOf("Visibilidade", "Meus Dados")

    @Test fun automatico_escuro() =
        gravarTela("automatico_escuro", 1f, "dark", comAutomatico, recolher = soAProtecao)

    @Test fun automatico_escuro_fonte2x() = gravarTela(
        "automatico_escuro_fonte2x", 2f, "dark", comAutomatico, recolher = soAProtecao,
        mostrar = "Bloquear depois de",
    )

    @Test fun automatico_escolha_aberta() = gravarTela(
        "automatico_escolha_aberta", 1f, "dark", comAutomatico, recolher = soAProtecao,
        tocar = "Bloquear depois de",
    )

    @Test fun automatico_escolha_aberta_fonte2x() = gravarTela(
        "automatico_escolha_aberta_fonte2x", 2f, "dark", comAutomatico, recolher = soAProtecao,
        tocar = "Bloquear depois de",
    )

    /** O valor mais longo à direita é o caso que mais aperta o título. */
    @Test fun automatico_imediatamente_claro() = gravarTela(
        "automatico_imediatamente_claro", 1f, "light",
        comAutomatico.copy(tempoParaBloquear = TempoParaBloquear.IMEDIATAMENTE), recolher = soAProtecao,
    )

    /** Grupo fechado: o resumo diz quando o app bloqueia. */
    @Test fun protecao_fechada_fonte2x() = gravarTela(
        "protecao_fechada_fonte2x", 2f, "dark", comAutomatico,
        recolher = soAProtecao + "Proteção do App",
    )
}
