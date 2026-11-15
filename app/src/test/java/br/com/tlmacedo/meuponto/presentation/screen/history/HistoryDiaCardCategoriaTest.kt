package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.components.CONTRASTE_ALVO_ROTULO
import br.com.tlmacedo.meuponto.presentation.components.CONTRASTE_MINIMO_TEXTO
import br.com.tlmacedo.meuponto.presentation.components.corSobreFundoDaCategoria
import br.com.tlmacedo.meuponto.presentation.components.corTextoDaCategoria
import br.com.tlmacedo.meuponto.presentation.components.fundoTingidoDaCategoria
import br.com.tlmacedo.meuponto.presentation.components.razaoContraste
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Cartão da Lista do Histórico: texto da categoria, frase do leitor, barra do período e contraste. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HistoryDiaCardCategoriaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val data = LocalDate.of(2026, 10, 20)

    private fun dia(
        ausencias: List<Ausencia> = emptyList(),
        feriado: Feriado? = null,
        comPontos: Boolean = false
    ): InfoDiaHistorico {
        val pontos = if (comPontos) {
            listOf(Ponto(empregoId = 1L, dataHora = LocalDateTime.of(data, LocalTime.of(8, 0)), horaConsiderada = LocalTime.of(8, 0)))
        } else emptyList()
        return InfoDiaHistorico(
            resumoCompleto = ResumoDiaCompleto(
                data = data,
                resumoDia = ResumoDia(data = data),
                pontos = pontos,
                ausencias = ausencias,
                feriado = feriado
            )
        )
    }

    private fun feriado(nome: String = "Tiradentes", tipo: TipoFeriado = TipoFeriado.NACIONAL) = Feriado(nome = nome, tipo = tipo)

    private fun ausencia(tipo: TipoAusencia, inicio: LocalDate = data, fim: LocalDate = inicio) =
        Ausencia(empregoId = 1L, tipo = tipo, dataInicio = inicio, dataFim = fim)

    // --- textoDaCategoriaNaLista ---

    @Test
    fun `feriado nacional mostra nome completo e sigla`() {
        val info = dia(feriado = feriado())
        assertEquals("Feriado · Tiradentes (Nac.)", textoDaCategoriaNaLista(info, CategoriaDia.FERIADO))
    }

    @Test
    fun `feriado municipal usa a sigla municipal`() {
        val info = dia(feriado = feriado("Aniversário da Cidade", TipoFeriado.MUNICIPAL))
        assertEquals("Feriado · Aniversário da Cidade (Mun.)", textoDaCategoriaNaLista(info, CategoriaDia.FERIADO))
    }

    @Test
    fun `feriado sem objeto Feriado mostra so o tipo`() {
        val info = dia(ausencias = listOf(ausencia(TipoAusencia.Feriado.Oficial)))
        assertEquals("Feriado", textoDaCategoriaNaLista(info, CategoriaDia.FERIADO))
    }

    @Test
    fun `ferias no dia do meio mostra posicao sobre o total`() {
        val info = dia(ausencias = listOf(ausencia(TipoAusencia.Ferias, data.minusDays(2), data.plusDays(17))))
        assertEquals("Férias · 3/20 dias", textoDaCategoriaNaLista(info, CategoriaDia.FERIAS))
    }

    @Test
    fun `falta injustificada e justificada`() {
        assertEquals("Falta", textoDaCategoriaNaLista(dia(ausencias = listOf(ausencia(TipoAusencia.Falta.Injustificada))), CategoriaDia.FALTA))
        assertEquals(
            "Falta justificada",
            textoDaCategoriaNaLista(dia(ausencias = listOf(ausencia(TipoAusencia.Falta.Justificada))), CategoriaDia.FALTA)
        )
    }

    // --- descreverDiaDaLista ---

    @Test
    fun `frase de ferias nao duplica a palavra Ferias`() {
        val info = dia(ausencias = listOf(ausencia(TipoAusencia.Ferias, data.minusDays(2), data.plusDays(17))))
        val frase = descreverDiaDaLista(info, CategoriaDia.FERIAS, MarcaPeriodo.NENHUMA)
        assertEquals("dia 3 de 20 de férias", frase)
        assertEquals(1, Regex("férias", RegexOption.IGNORE_CASE).findAll(frase).count())
    }

    @Test
    fun `frase inclui feriado e periodo do resumo`() {
        val info = dia(feriado = feriado())
        assertEquals(
            "Feriado, Tiradentes, dentro do período do resumo",
            descreverDiaDaLista(info, CategoriaDia.FERIADO, MarcaPeriodo.DENTRO)
        )
    }

    @Test
    fun `frase sem categoria e sem periodo e vazia`() {
        assertEquals("", descreverDiaDaLista(dia(), null, MarcaPeriodo.NENHUMA))
        assertEquals("dentro do período do resumo", descreverDiaDaLista(dia(), null, MarcaPeriodo.ULTIMO))
    }

    // --- DiaCard ---

    private fun comCartao(info: InfoDiaHistorico, marca: MarcaPeriodo = MarcaPeriodo.NENHUMA, tema: String = "light") {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) { DiaCard(infoDia = info, onAbrirDia = {}, marcaPeriodo = marca) }
        }
    }

    @Test
    fun `feriado com pontos mostra categoria e horas`() {
        comCartao(dia(feriado = feriado(), comPontos = true))
        composeRule.onNodeWithText("Feriado · Tiradentes (Nac.)").assertIsDisplayed()
        composeRule.onNodeWithText("1 turno", substring = true, ignoreCase = true).assertExists()
    }

    @Test
    fun `feriado sem pontos mostra o texto da categoria uma vez`() {
        comCartao(dia(feriado = feriado()))
        composeRule.onAllNodesWithText("Feriado · Tiradentes (Nac.)").assertCountEquals(1)
        // O nome do feriado não aparece repetido como descrição curta.
        composeRule.onAllNodesWithText("Tiradentes").assertCountEquals(0)
    }

    @Test
    fun `dia sem categoria nao mostra texto de categoria`() {
        comCartao(dia(comPontos = true))
        listOf("Feriado", "Férias", "Falta").forEach {
            composeRule.onAllNodesWithText(it, substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun `barra do periodo aparece so com marca`() {
        comCartao(dia(), MarcaPeriodo.DENTRO)
        composeRule.onAllNodesWithTag(TAG_BARRA_PERIODO_DIA, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `sem marca nao ha barra do periodo`() {
        comCartao(dia(), MarcaPeriodo.NENHUMA)
        composeRule.onAllNodesWithTag(TAG_BARRA_PERIODO_DIA, useUnmergedTree = true).assertCountEquals(0)
    }

    // --- Contraste ---

    private fun medir(tema: String) {
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                CategoriaDia.entries.forEach { cat ->
                    val fundo = fundoTingidoDaCategoria(cat)
                    val cores = MaterialTheme.colorScheme
                    val tipo = razaoContraste(corTextoDaCategoria(cat), fundo)
                    assertTrue("$tema/$cat tipo $tipo", tipo >= CONTRASTE_ALVO_ROTULO)
                    mapOf(
                        "onSurface" to cores.onSurface,
                        "onSurfaceVariant bruto" to cores.onSurfaceVariant
                    ).forEach { (nome, cor) ->
                        val r = razaoContraste(cor, fundo)
                        println("CARTAO $tema/$cat/$nome=${"%.2f".format(r)}")
                    }
                    assertTrue("$tema/$cat onSurface", razaoContraste(cores.onSurface, fundo) >= CONTRASTE_MINIMO_TEXTO)
                    // O cartão usa a cor de apoio ajustada (onSurfaceVariant levada até 4,5:1).
                    val apoio = corSobreFundoDaCategoria(cores.onSurfaceVariant, cat, true)
                    assertTrue("$tema/$cat apoio", razaoContraste(apoio, fundo) >= CONTRASTE_MINIMO_TEXTO)
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `contraste do cartao no tema claro`() = medir("light")

    @Test
    fun `contraste do cartao no tema escuro`() = medir("dark")
}
