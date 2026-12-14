package br.com.tlmacedo.meuponto.presentation.navigation

import android.annotation.SuppressLint
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** C-64: tocar numa aba mostra a tela da aba, mesmo que outra tela tenha sido guardada por cima. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NavegarParaAbaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var navegacao: NavHostController

    @Before
    fun montar() {
        composeRule.setContent {
            navegacao = rememberNavController()
            // Mesma raiz do app (RootNavGraph): a rota-base, sem o argumento da data.
            NavHost(navegacao, startDestination = MeuPontoDestinations.HOME_BASE) {
                composable(MeuPontoDestinations.HOME) { Text("home") }
                composable(MeuPontoDestinations.HISTORY) { Text("historico") }
                composable(MeuPontoDestinations.SETTINGS) { Text("configuracoes") }
            }
        }
    }

    private fun tocar(aba: String) = composeRule.runOnIdle { navegarParaAba(navegacao, aba) }

    private fun abrir(rota: String) = composeRule.runOnIdle { navegacao.navigate(rota) }

    private fun abrirDiaPeloHistorico() {
        tocar(MeuPontoDestinations.HISTORY_BASE)
        abrir(MeuPontoDestinations.homeComData("2026-12-10"))
    }

    /** Confere a pilha inteira (sem o grafo), para não passar com telas acumuladas por baixo. */
    @SuppressLint("RestrictedApi")
    private fun conferirPilha(vararg esperadas: String) = composeRule.runOnIdle {
        assertEquals(
            esperadas.toList(),
            navegacao.currentBackStack.value.mapNotNull { it.destination.route }
        )
    }

    @Test
    fun `Historico com um dia aberto por cima volta ao calendario`() {
        abrirDiaPeloHistorico()
        tocar(MeuPontoDestinations.HISTORY_BASE)
        conferirPilha(MeuPontoDestinations.HISTORY)
    }

    @Test
    fun `sequencia do aparelho - Configuracoes, Inicio e Historico`() {
        abrirDiaPeloHistorico()
        tocar(MeuPontoDestinations.SETTINGS)
        conferirPilha(MeuPontoDestinations.SETTINGS)
        tocar(MeuPontoDestinations.HOME_BASE)
        conferirPilha(MeuPontoDestinations.HOME)
        tocar(MeuPontoDestinations.HISTORY_BASE)
        conferirPilha(MeuPontoDestinations.HISTORY)
    }

    @Test
    fun `Inicio depois de abrir o Historico por dentro da Home mostra a Home`() {
        abrir(MeuPontoDestinations.HISTORY_BASE)
        tocar(MeuPontoDestinations.HOME_BASE)
        conferirPilha(MeuPontoDestinations.HOME)
    }

    @Test
    fun `Configuracoes continua abrindo e voltando`() {
        tocar(MeuPontoDestinations.SETTINGS)
        conferirPilha(MeuPontoDestinations.SETTINGS)
        tocar(MeuPontoDestinations.HOME_BASE)
        tocar(MeuPontoDestinations.SETTINGS)
        conferirPilha(MeuPontoDestinations.SETTINGS)
    }
}
