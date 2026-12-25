package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.assertIsDisplayed
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Tela principal de Configurações na Proposta A (aprovada em 2026-12-16): um só cartão com as seções
 * recolhíveis, resumo dos itens na seção fechada e, com fonte 2.0×, sem ícones, logo nem resumo.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h1400dp-xxhdpi")
class SettingsMainCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val empregos = listOf(
        Emprego(id = 1, nome = "Empresa Exemplo Ltda", apelido = "Empresa Exemplo"),
        Emprego(id = 2, nome = "Outra Empresa", apelido = "Outra"),
    )

    private fun estado(abertas: Set<String>) = SettingsMainUiState(
        isLoading = false,
        empregoAtual = empregos.first(),
        empregosDisponiveis = empregos,
        versaoVigenteDescricao = "Jornada padrão · desde 01/03",
        saldoAtualTexto = "+04:53",
        dataUltimoBackup = "15/12 22:10",
        secoesExpandidas = abertas,
    )

    private fun mostrar(abertas: Set<String>, fonte: Float = 1f) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "dark") {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SettingsMainContent(
                        uiState = estado(abertas),
                        onNavigateToEmpregoEdit = {}, onNavigateToGerenciarEmpregos = {},
                        onNavigateToEmpregoSettings = {}, onNavigateToEmpregoSearchTarget = { _, _ -> },
                        onNavigateToIniciosCiclo = {}, onNavigateToAparencia = {},
                        onNavigateToNotificacoes = {}, onNavigateToPrivacidade = {},
                        onNavigateToBackup = {}, onNavigateToSobre = {},
                        onNavigateToAtualizacaoSoftware = {}, onNavigateToAjuda = {},
                        onNavigateToHistoricoAlteracoes = {}, onNavigateToLixeira = {},
                        onNavigateToAuditoria = {}, onNavigateToPendencias = {},
                        onNavigateToRelatorios = {}, onNavigateToGraficos = {},
                        onNavigateToComprovantes = {}, onNavigateToOpcoesRegistro = {},
                        onNavigateToOpcoesRegistroSearchTarget = { _, _ -> },
                        onNavigateToJornada = {}, onNavigateToChamados = {},
                        onNavigateToSettingsSearchTarget = { _, _ -> },
                        buscaAtiva = false, textoBuscaConfiguracoes = "",
                        onAbrirBusca = {}, onAtualizarTextoBusca = {}, onFecharBusca = {},
                        onTrocarEmprego = {}, onAlternarSecao = {},
                    )
                }
            }
        }
    }

    private fun gravar(nome: String) {
        composeRule.onRoot().captureRoboImage("src/test/snapshots/configuracoes/$nome.png")
    }

    @Test
    fun secoesFechadas_mostramResumoDosItens() {
        mostrar(emptySet())
        composeRule.onNodeWithText("Meus Empregos · Trocar Emprego Ativo · Calculadora de Salário")
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("Meus Empregos").assertCountEquals(0)
        gravar("config_fechadas")
    }

    @Test
    fun secaoAberta_mostraItensSemResumo() {
        mostrar(setOf("Empregos"))
        composeRule.onNodeWithText("Meus Empregos").assertIsDisplayed()
        composeRule.onNodeWithText("Calculadora de Salário").assertIsDisplayed()
        composeRule.onAllNodesWithText("Meus Empregos · Trocar Emprego Ativo · Calculadora de Salário")
            .assertCountEquals(0)
        gravar("config_empregos_aberta")
    }

    @Test
    fun fonteGrande_escondeResumo() {
        mostrar(emptySet(), fonte = 2f)
        composeRule.onAllNodesWithText("Meus Empregos · Trocar Emprego Ativo · Calculadora de Salário")
            .assertCountEquals(0)
        composeRule.onNodeWithText("Gestão de Empregos").assertIsDisplayed()
        gravar("config_fechadas_fonte2")
    }

    @Test
    fun fonteGrande_secaoAberta() {
        mostrar(setOf("Empregos"), fonte = 2f)
        composeRule.onNodeWithText("Meus Empregos").assertIsDisplayed()
        gravar("config_empregos_aberta_fonte2")
    }

    @Test
    fun listaMantemOs24ItensEAsChavesSalvas() {
        val nada = {}
        val secoes = configSecoes(
            RuntimeEnvironment.getApplication().resources,
            possuiMaisDeUmEmprego = true,
            nada, nada, nada, nada, nada, nada, nada, nada, nada, nada, nada, nada,
            nada, nada, nada, nada, nada, nada, nada, nada, nada, nada, nada, nada,
        )
        assertEquals(24, secoes.sumOf { it.itens.size })
        // Chaves gravadas em `secoesExpandidas`: mudar apaga o estado salvo do usuário.
        assertEquals(
            listOf("Empregos", "Calendario", "Relatorios", "ConfiguracoesGerais", "Dados", "Sobre"),
            secoes.map { it.chave },
        )
        assertEquals(listOf(3, 2, 6, 4, 4, 5), secoes.map { it.itens.size })
    }

    @Test
    fun comUmEmprego_semTrocarEmpregoAtivo() {
        val nada = {}
        val secoes = configSecoes(
            RuntimeEnvironment.getApplication().resources,
            possuiMaisDeUmEmprego = false,
            nada, nada, nada, nada, nada, nada, nada, nada, nada, nada, nada, nada,
            nada, nada, nada, nada, nada, nada, nada, nada, nada, nada, nada, nada,
        )
        assertEquals(listOf("Meus Empregos", "Calculadora de Salário"), secoes.first().itens.map { it.titulo })
    }
}
