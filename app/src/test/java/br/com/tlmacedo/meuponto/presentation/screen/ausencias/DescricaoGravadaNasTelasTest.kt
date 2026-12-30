package br.com.tlmacedo.meuponto.presentation.screen.ausencias

import android.content.Context
import android.content.res.Resources
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.presentation.components.AusenciaBanner
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.LinhaDaAusencia
import br.com.tlmacedo.meuponto.presentation.screen.home.search.DiaSearchCategory
import br.com.tlmacedo.meuponto.presentation.screen.home.search.buildDiaSearchDocuments
import br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao.formatarPeriodoAusencia
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import io.mockk.every
import io.mockk.spyk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Compatibilidade com dado ANTIGO (C-88, PR 15): ausência gravada antes desta mudança tem em
 * `ausencias.descricao` a descrição padrão do tipo, em português ("Férias", "Treinamento", "Folga (Day-off)"…).
 * As quatro telas que comparam o texto gravado com a descrição do tipo continuam reconhecendo esse valor e não
 * repetem o título; descrição escrita pela pessoa continua aparecendo. Os valores gravados aqui são literais.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class DescricaoGravadaNasTelasTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources
    private val dia = LocalDate.of(2026, 7, 9)

    private fun ausencia(tipo: TipoAusencia, descricao: String?, folga: TipoFolga? = null) = Ausencia(
        id = 3, empregoId = 7, tipo = tipo, tipoFolga = folga, dataInicio = dia, dataFim = dia, descricao = descricao
    )

    // ------------------------------------------------------------------ lista de ausências (LinhaDaAusencia)

    private fun mostrarLinha(ausencia: Ausencia) {
        composeRule.setContent {
            MeuPontoTheme { LinhaDaAusencia(ausencia = ausencia, onEditar = {}, onClick = {}) }
        }
    }

    @Test
    fun `linha da lista nao repete a descricao padrao gravada`() {
        // O título da linha para Treinamento é outro texto: se "Treinamento" aparecer, veio da descrição gravada.
        mostrarLinha(ausencia(TipoAusencia.Treinamento, "Treinamento"))

        composeRule.onAllNodesWithText("Treinamento").assertCountEquals(0)
    }

    @Test
    fun `linha da lista ignora maiusculas ao comparar com a descricao padrao gravada`() {
        mostrarLinha(ausencia(TipoAusencia.Treinamento, "TREINAMENTO"))

        composeRule.onAllNodesWithText("TREINAMENTO").assertCountEquals(0)
    }

    @Test
    fun `linha da lista mostra a descricao escrita pela pessoa`() {
        mostrarLinha(ausencia(TipoAusencia.Treinamento, "Curso de primeiros socorros"))

        composeRule.onAllNodesWithText("Curso de primeiros socorros").assertCountEquals(1)
    }

    // ------------------------------------------------------------------ banner da Home (AusenciaBanner)

    private fun mostrarBannerAberto(ausencia: Ausencia) {
        composeRule.setContent { MeuPontoTheme { AusenciaBanner(ausencia = ausencia) } }
        composeRule.onNodeWithContentDescription("Expandir").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `banner aberto nao repete a descricao padrao gravada`() {
        composeRule.setContent { MeuPontoTheme { AusenciaBanner(ausencia = ausencia(TipoAusencia.Treinamento, "Treinamento")) } }
        val fechado = composeRule.onAllNodesWithText("Treinamento").fetchSemanticsNodes().size
        composeRule.onNodeWithContentDescription("Expandir").performClick()
        composeRule.waitForIdle()

        // Aberto, o nome do tipo aparece as mesmas vezes que fechado: a descrição gravada não virou linha nova.
        composeRule.onAllNodesWithText("Treinamento").assertCountEquals(fechado)
    }

    @Test
    fun `banner aberto mostra a descricao escrita pela pessoa`() {
        mostrarBannerAberto(ausencia(TipoAusencia.Treinamento, "Curso de primeiros socorros"))

        composeRule.onAllNodesWithText("Curso de primeiros socorros").assertCountEquals(1)
    }

    // ------------------------------------------------------------------ busca da Home (DiaSearchIndex)

    private fun valorNaBusca(ausencia: Ausencia, res: Resources = recursos): String =
        buildDiaSearchDocuments(
            res, resolvedorDeTeste(),
            emprego = Emprego(id = 7, nome = "Empresa", dataInicioTrabalho = LocalDate.of(2026, 7, 1)),
            pontos = emptyList(),
            ausencias = listOf(ausencia),
            feriados = emptyList(),
            pendencias = emptyList(),
            today = dia
        ).single { it.category == DiaSearchCategory.AUSENCIA }.value

    @Test
    fun `busca nao repete a descricao padrao gravada`() {
        assertEquals("Férias", valorNaBusca(ausencia(TipoAusencia.Ferias, "Férias")))
        assertEquals("Diminuir banco de horas", valorNaBusca(ausencia(TipoAusencia.CompensacaoBanco, "Diminuir banco de horas")))
        // Folga com subtipo: o gravado antigo é a forma completa.
        assertEquals("Folga (Day-off)", valorNaBusca(ausencia(TipoAusencia.Folga, "Folga (Day-off)", TipoFolga.DAY_OFF)))
        assertEquals(
            "Folga (Compensação)",
            valorNaBusca(ausencia(TipoAusencia.Folga, "Folga (Compensação)", TipoFolga.COMPENSACAO))
        )
    }

    @Test
    fun `busca compara com o gravado em portugues mesmo com o rotulo de tela em outro idioma`() {
        // Simula o app em outro idioma: o rótulo de Férias vira "Vacation". O "Férias" gravado continua
        // reconhecido como descrição padrão (não aparece ao lado do rótulo).
        val emIngles = spyk(recursos)
        every { emIngles.getString(R.string.dom_ausencia_tipo_ferias) } returns "Vacation"

        assertEquals("Vacation", valorNaBusca(ausencia(TipoAusencia.Ferias, "Férias"), emIngles))
        assertEquals("Vacation • Viagem", valorNaBusca(ausencia(TipoAusencia.Ferias, "Viagem"), emIngles))
    }

    @Test
    fun `busca mostra a descricao escrita pela pessoa`() {
        assertEquals("Férias • Viagem", valorNaBusca(ausencia(TipoAusencia.Ferias, "Viagem")))
    }

    // ------------------------------------------------------------------ revisão da importação (ImportarFormatacao)

    @Test
    fun `revisao da importacao nao repete a descricao padrao gravada`() {
        TipoAusencia.todos.forEach { tipo ->
            // tipo.descricao aqui é só o laço; os valores em si são travados em TextoGravadoAusenciaTest.
            val linhas = formatarPeriodoAusencia(ausencia(tipo, tipo.descricao), recursos)
            assertFalse(tipo.name, linhas.any { it.startsWith("Descrição:") })
        }
        val maiusculas = formatarPeriodoAusencia(ausencia(TipoAusencia.Atestado, "ATESTADO"), recursos)
        assertFalse(maiusculas.any { it.startsWith("Descrição:") })
        val literal = formatarPeriodoAusencia(ausencia(TipoAusencia.Falta.Justificada, "Falta justificada"), recursos)
        assertFalse(literal.any { it.startsWith("Descrição:") })
    }

    @Test
    fun `revisao da importacao mostra a descricao escrita pela pessoa`() {
        val linhas = formatarPeriodoAusencia(ausencia(TipoAusencia.Atestado, "Repouso de 3 dias"), recursos)

        assertTrue(linhas.contains("Descrição: Repouso de 3 dias"))
    }
}
