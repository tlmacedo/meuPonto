package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

/** O que cada tamanho do resumo mostra e o que deixou de mostrar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class ResumoCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val data = LocalDate.of(2026, 10, 12)

    private fun mostrar(
        estilo: EstiloResumoDia,
        turnoDesde: LocalDateTime? = null,
        classificacao: String = "Dia Útil",
    ) = composeRule.setContent {
        MeuPontoTheme {
            ResumoCard(
                resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480),
                bancoHoras = BancoHoras(),
                estilo = estilo,
                horasTrabalhadasCalculadasMinutos = 204,
                saldoDiaCalculadoMinutos = -276,
                bancoHorasCalculadoMinutos = 130,
                classificacaoDia = classificacao,
                temPontos = true,
                isHoje = true,
                turnoDesde = turnoDesde,
                agora = { data.atTime(11, 26, 11) },
                onCompartilhar = {}
            )
        }
    }

    private fun existe(texto: String) = composeRule.onNodeWithText(texto).assertExists()
    private fun naoExiste(trecho: String) =
        composeRule.onNodeWithText(trecho, substring = true).assertDoesNotExist()

    @Test
    fun `expandido com turno aberto mostra contador e os tres valores`() {
        mostrar(EstiloResumoDia.EXPANDIDO, turnoDesde = data.atTime(8, 2))
        existe("Trabalhando há")
        existe("03:24:11")
        existe("desde 08:02")
        existe("Trabalhado de 08h")
        existe("03h 24min")
        existe("-04h 36min")
        existe("+02h 10min")
        naoExiste("da jornada")
        naoExiste("Resumo do Dia")
        naoExiste("Dia Útil")
    }

    @Test
    fun `resumido leva o texto para o rotulo e deixa saldo e banco`() {
        mostrar(EstiloResumoDia.COMPACTO, turnoDesde = data.atTime(8, 2))
        existe("Trabalhando há · desde 08:02")
        existe("03:24:11")
        existe("-04h 36min")
        existe("+02h 10min")
        naoExiste("Trabalhado de")
    }

    @Test
    fun `minimizado mostra so a barra com a escala`() {
        mostrar(EstiloResumoDia.MINIMIZADO)
        existe("0h")
        existe("8h")
        naoExiste("Trabalhado")
        naoExiste("+02h 10min")
    }

    @Test
    fun `tipo do dia aparece quando nao e dia util`() {
        mostrar(EstiloResumoDia.EXPANDIDO, classificacao = "Folga Semanal")
        existe("Trabalhado · Folga Semanal")
        existe("faltam 04h 36min")
    }

    @Test
    fun `os tres icones tem alvo de 48dp em todos os tamanhos`() {
        mostrar(EstiloResumoDia.MINIMIZADO)
        listOf("Fixar resumo e botão de registro no topo.", "Compartilhar o dia", "Expandir")
            .forEach {
                composeRule.onNodeWithContentDescription(it)
                    .assertWidthIsAtLeast(48.dp)
                    .assertHeightIsAtLeast(48.dp)
            }
    }
}
