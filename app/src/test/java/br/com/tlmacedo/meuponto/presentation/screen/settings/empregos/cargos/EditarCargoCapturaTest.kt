package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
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
 * Capturas de Editar cargo (3 cartões neutros, barra de salvar C-92, marcas de alterado): editar com 2 alterações,
 * novo vazio e novo com erros; Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/cargo_editar/`. Sem Hilt: usa [EditarCargoContent].
 * Não captura diálogos nem campos com foco automático (travam o Robolectric).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class EditarCargoCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun gravar(nome: String, fonte: Float, tema: String, estado: EditarCargoUiState) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                EditarCargoContent(
                    uiState = estado,
                    onAction = {},
                    snackbarHostState = remember { SnackbarHostState() },
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/cargo_editar/$nome.png")
    }

    private val aumento1 = AjusteFormItem(
        id = 1L,
        tipo = TipoAjusteSalarial.AUMENTO,
        dataAjuste = LocalDate.of(2023, 7, 1),
        valorCentavos = 550000L,
        percentual = 10.0,
        baseVigente = 5000.0,
    )

    private val aumento2 = AjusteFormItem(
        id = 0L,
        tipo = TipoAjusteSalarial.AUMENTO,
        dataAjuste = LocalDate.of(2026, 7, 1),
        valorCentavos = 560000L,
        percentual = 10.0,
        baseVigente = 5500.0,
        divergencia = CalculosSalariais.DivergenciaCascata(
            base = 5500.0, percentual = 0.10, esperado = 5500.0, gravado = 5600.0,
        ),
    )

    /** Edição com 2 alterações: função mudou e um ajuste novo (com divergência). */
    private val editando = EditarCargoUiState(
        isLoading = false, isNovoCargo = false, nomeEmprego = "Empresa Exemplo",
        funcao = "Desenvolvedor Android Sênior", salarioInicialCentavos = 500000L,
        dataInicio = LocalDate.of(2023, 1, 1), isCargoAtual = true,
        ajustes = listOf(aumento1, aumento2), formularioValido = true,
        salvo = CargoSalvo(
            funcao = "Desenvolvedor Android", salarioInicialCentavos = 500000L,
            dataInicio = LocalDate.of(2023, 1, 1), dataFim = null, isCargoAtual = true,
            ajustes = listOf(aumento1),
        ),
    )

    private val novoVazio = EditarCargoUiState(
        isLoading = false, isNovoCargo = true, nomeEmprego = "Empresa Exemplo",
        dataInicio = LocalDate.of(2026, 12, 24), isCargoAtual = true,
    )

    private val novoComErros = novoVazio.copy(
        funcaoErro = "Informe a função/cargo", salarioErro = "Informe um salário válido", formularioValido = true,
    )

    @Test fun editar_escuro() = gravar("editar_escuro", 1f, "dark", editando)
    @Test fun editar_claro() = gravar("editar_claro", 1f, "light", editando)
    @Test fun editar_escuro_fonte2x() = gravar("editar_escuro_fonte2x", 2f, "dark", editando)
    @Test fun editar_claro_fonte2x() = gravar("editar_claro_fonte2x", 2f, "light", editando)

    @Test fun novo_escuro() = gravar("novo_escuro", 1f, "dark", novoVazio)
    @Test fun novo_claro() = gravar("novo_claro", 1f, "light", novoVazio)
    @Test fun novo_escuro_fonte2x() = gravar("novo_escuro_fonte2x", 2f, "dark", novoVazio)

    @Test fun erros_escuro() = gravar("erros_escuro", 1f, "dark", novoComErros)
    @Test fun erros_claro() = gravar("erros_claro", 1f, "light", novoComErros)
    @Test fun erros_claro_fonte2x() = gravar("erros_claro_fonte2x", 2f, "light", novoComErros)
}
