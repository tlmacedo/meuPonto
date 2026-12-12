package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.screen.history.DiaCard
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Prova a ligação do retido no ResumoCard (Home) e no DiaCard (Histórico). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class RetidoLigacaoTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val data = LocalDate.of(2026, 4, 21)
    private val texto = "Retido 05h 10min · aguardando conciliação"

    private fun resumoCard(estilo: EstiloResumoDia, retido: Int) = composeRule.setContent {
        MeuPontoTheme {
            ResumoCard(
                resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480),
                bancoHoras = BancoHoras(),
                estilo = estilo,
                retidoMinutos = retido
            )
        }
    }

    private fun diaCard(retido: Int) = composeRule.setContent {
        val info = InfoDiaHistorico(
            resumoCompleto = ResumoDiaCompleto(
                data = data,
                resumoDia = ResumoDia(data = data),
                retidoMinutosCalculado = retido
            )
        )
        MeuPontoTheme { DiaCard(infoDia = info, onAbrirDia = {}) }
    }

    @Test
    fun `ResumoCard expandido com retido mostra a linha`() {
        resumoCard(EstiloResumoDia.EXPANDIDO, 310)
        composeRule.onNodeWithText(texto).assertExists()
    }

    @Test
    fun `ResumoCard compacto com retido mostra a linha`() {
        resumoCard(EstiloResumoDia.COMPACTO, 310)
        composeRule.onNodeWithText(texto).assertExists()
    }

    @Test
    fun `ResumoCard minimizado nao mostra mesmo com retido`() {
        resumoCard(EstiloResumoDia.MINIMIZADO, 310)
        composeRule.onNodeWithText("aguardando conciliação", substring = true).assertDoesNotExist()
    }

    @Test
    fun `ResumoCard sem retido nao mostra`() {
        resumoCard(EstiloResumoDia.EXPANDIDO, 0)
        composeRule.onNodeWithText("aguardando conciliação", substring = true).assertDoesNotExist()
    }

    @Test
    fun `DiaCard com retido mostra a linha`() {
        diaCard(310)
        composeRule.onNodeWithText(texto).assertExists()
    }

    @Test
    fun `DiaCard sem retido nao mostra`() {
        diaCard(0)
        composeRule.onNodeWithText("aguardando conciliação", substring = true).assertDoesNotExist()
    }
}
