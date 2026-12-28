package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HistoricoCargo
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar.EditarEmpregoContent
import br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar.EditarEmpregoUiState
import br.com.tlmacedo.meuponto.presentation.components.campos.TemaDeCaptura
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Capturas dos Detalhes do emprego (cartão neutro e seções no padrão de Configurações) e de Dados da empresa
 * (Editar emprego sem as seções repetidas): Escuro 1 (tema "dark"), 360dp, fonte 1.0× e 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/emprego-detalhe/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h2400dp-xxhdpi")
class EmpregoDetalheCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val emprego = Emprego(
        id = 1, nome = "SIDIA Instituto de Ciência e Tecnologia", apelido = "SIDIA",
        dataInicioTrabalho = LocalDate.of(2021, 11, 10),
    )

    private val detalhe = EmpregoSettingsDetailUiState(
        isLoading = false, empregoId = 1, emprego = emprego, empregoEmUsoId = 1,
        totalVersoes = 7, versaoVigenteDescricao = "Versão 2 · Jornada 2026",
        cargos = listOf(
            HistoricoCargo(
                empregoId = 1, funcao = "Dev SW IV", salarioInicial = 8000.0, dataInicio = LocalDate.of(2021, 11, 10),
            )
        ),
        cargoAtual = "Dev SW IV",
        configuracao = ConfiguracaoEmprego(
            empregoId = 1, habilitarNsr = true, habilitarLocalizacao = true, fotoHabilitada = true,
        ),
    )

    private fun gravar(nome: String, fonte: Float, conteudo: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent { TemaDeCaptura("dark", conteudo) }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/emprego-detalhe/$nome.png")
    }

    @Composable
    private fun detalhes(ui: EmpregoSettingsDetailUiState) = EmpregoSettingsDetailContent(
        uiState = ui, initialSearchTarget = null, onNavigateToEditar = {}, onNavigateToCargos = {},
        onNavigateToVersoes = {}, onNavigateToAusencias = {}, onNavigateToFerias = {},
        onNavigateToAjustesSaldo = {}, onNavigateToOpcoesRegistro = {},
    )

    @Test fun detalhes() = gravar("detalhes", 1f) { detalhes(detalhe) }

    @Test fun detalhes_fonte2x() = gravar("detalhes_fonte2x", 2f) { detalhes(detalhe) }

    @Test fun detalhes_sem_uso() = gravar("detalhes_sem_uso", 1f) { detalhes(detalhe.copy(empregoEmUsoId = 2)) }

    private val dados = EditarEmpregoUiState(
        isLoading = false, isNovoEmprego = false, nome = "SIDIA Instituto de Ciência e Tecnologia", apelido = "SIDIA",
        endereco = "Avenida Darcy Vargas, 654", dataInicioTrabalho = LocalDate.of(2021, 11, 10),
        originalNome = "SIDIA Instituto de Ciência e Tecnologia", originalApelido = "SIDIA",
        originalEndereco = "Avenida Darcy Vargas, 654", originalDataInicioTrabalho = LocalDate.of(2021, 11, 10),
    )

    @Test fun dados_da_empresa() = gravar("dados_da_empresa", 1f) { EditarEmpregoContent(uiState = dados, onAction = {}) }

    @Test fun dados_da_empresa_fonte2x() = gravar("dados_da_empresa_fonte2x", 2f) {
        EditarEmpregoContent(uiState = dados, onAction = {})
    }

    // C-113: com logotipo escolhido e ainda não salvo aparecem "Trocar", "Remover" e a marca "antes sem logotipo".
    // O arquivo não existe de propósito: a miniatura fica vazia, o que interessa é a linha.
    private val dadosComLogotipo = dados.copy(logo = "logo-inexistente.png", originalLogo = null)

    @Test fun dados_da_empresa_com_logotipo() = gravar("dados_da_empresa_com_logotipo", 1f) {
        EditarEmpregoContent(uiState = dadosComLogotipo, onAction = {})
    }

    @Test fun dados_da_empresa_com_logotipo_fonte2x() = gravar("dados_da_empresa_com_logotipo_fonte2x", 2f) {
        EditarEmpregoContent(uiState = dadosComLogotipo, onAction = {})
    }
}
