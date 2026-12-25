package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.screen.settings.main.components.CampoBuscaConfiguracoes
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da Busca de Configurações redesenhada (campo padrão, cartões neutros com linhas finas, botão secundário):
 * início com sugestões, com resultados e sem resultado; Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/busca_config/`. O campo é capturado com o foco
 * automático desligado (ele trava o Robolectric).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class BuscaConfiguracoesCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun item(
        titulo: String, subtitulo: String, grupo: String, tela: String, icone: androidx.compose.ui.graphics.vector.ImageVector,
        secao: String? = null,
    ) = SettingsSearchResult(
        title = titulo, subtitle = subtitulo, group = grupo, icon = icone, screen = tela, section = secao, onClick = {},
    )

    private val indice = listOf(
        item("Gerenciar Dados", "Exporte, importe e organize seus dados", "Backups e Dados", "Gerenciar Dados", IconesApp.Dados),
        item("Configuração de Jornada", "Padrões de carga horária e tolerâncias", "Configurações Gerais", "Configuração de Jornada", IconesApp.Jornada),
        item("Notificações", "Lembretes e alertas de ponto", "Configurações Gerais", "Notificações", IconesApp.Notificacoes),
        item("Espelho de Ponto", "Gerar PDF ou CSV mensal", "Relatórios", "Espelho de Ponto", IconesApp.EspelhoPonto),
        item("Chamados e Suporte", "Abra chamados e acompanhe solicitações de suporte", "Sobre", "Chamados e Suporte", IconesApp.Chamados),
        item("Carga Horária Diária", "Abrir diretamente este ajuste de jornada", "Configurações Gerais", "Configuração de Jornada", IconesApp.Jornada, "Carga Horária Diária"),
        item("Tolerância Geral", "Abrir diretamente este ajuste de jornada", "Configurações Gerais", "Configuração de Jornada", IconesApp.Jornada, "Tolerância Geral"),
        item("Jornadas e Registros", "Versões de jornada, ausências e ajustes de saldo", "Gestão de Empregos", "Emprego ativo", IconesApp.Historico, "Jornadas e Registros"),
    )

    private fun gravar(nome: String, fonte: Float, tema: String, consulta: String, corpo: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column {
                        CampoBuscaConfiguracoes(
                            query = consulta, onQueryChange = {}, onClose = {}, focoAutomatico = false,
                        )
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) { corpo() }
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/busca_config/$nome.png")
    }

    private fun inicio(nome: String, fonte: Float, tema: String) =
        gravar(nome, fonte, tema, "") { SettingsSearchSuggestionsSection(results = indice) }

    private fun resultados(nome: String, fonte: Float, tema: String) =
        gravar(nome, fonte, tema, "jornada") {
            SettingsSearchResultsSection(query = "jornada", results = indice, onClear = {})
        }

    private fun vazio(nome: String, fonte: Float, tema: String) =
        gravar(nome, fonte, tema, "xyz") {
            SettingsSearchResultsSection(query = "xyz", results = indice, onClear = {})
        }

    @Test fun inicio_escuro() = inicio("inicio_escuro", 1f, "dark")
    @Test fun inicio_claro() = inicio("inicio_claro", 1f, "light")
    @Test fun inicio_escuro_fonte2x() = inicio("inicio_escuro_fonte2x", 2f, "dark")
    @Test fun inicio_claro_fonte2x() = inicio("inicio_claro_fonte2x", 2f, "light")

    @Test fun resultados_escuro() = resultados("resultados_escuro", 1f, "dark")
    @Test fun resultados_claro() = resultados("resultados_claro", 1f, "light")
    @Test fun resultados_escuro_fonte2x() = resultados("resultados_escuro_fonte2x", 2f, "dark")
    @Test fun resultados_claro_fonte2x() = resultados("resultados_claro_fonte2x", 2f, "light")

    @Test fun vazio_escuro() = vazio("vazio_escuro", 1f, "dark")
    @Test fun vazio_claro() = vazio("vazio_claro", 1f, "light")
    @Test fun vazio_escuro_fonte2x() = vazio("vazio_escuro_fonte2x", 2f, "dark")
    @Test fun vazio_claro_fonte2x() = vazio("vazio_claro_fonte2x", 2f, "light")
}
