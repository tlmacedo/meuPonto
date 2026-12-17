package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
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
        jornada: Int = 480,
        ausencia: TipoAusencia? = null,
        trabalhado: Int = 204,
        abono: Int = 0,
        retido: Int = 0,
        calculando: Boolean = false,
    ) = composeRule.setContent {
        MeuPontoTheme {
            ResumoCard(
                resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = jornada, tipoAusencia = ausencia),
                bancoHoras = BancoHoras(),
                estilo = estilo,
                horasTrabalhadasCalculadasMinutos = trabalhado,
                tempoAbonadoMinutos = abono,
                retidoMinutos = retido,
                isResumoDiaCalculando = calculando,
                isBancoHorasCalculando = calculando,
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
        existe("Trabalhado hoje")
        existe("03:24:11")
        naoExiste("desde 08:02")
        existe("Trabalhado de\u00A008h")
        existe("03h 24min")
        existe("-04h 36min")
        existe("+02h 10min")
        naoExiste("da jornada")
        naoExiste("Resumo do Dia")
        naoExiste("Dia Útil")
    }

    @Test
    fun `jornada com minutos nao se parte no meio`() {
        mostrar(EstiloResumoDia.EXPANDIDO, jornada = 492)
        // Espaços rígidos: o valor da jornada desce inteiro, junto com o "de".
        existe("Trabalhado de\u00A008h\u00A012min")
    }

    @Test
    fun `resumido leva o texto para o rotulo e deixa saldo e banco`() {
        mostrar(EstiloResumoDia.COMPACTO, turnoDesde = data.atTime(8, 2))
        existe("Trabalhado hoje")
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
    fun `folga com turno aberto nao repete o total que ja esta no numero grande`() {
        mostrar(EstiloResumoDia.EXPANDIDO, turnoDesde = data.atTime(8, 2), jornada = 0, classificacao = "Folga Semanal")
        existe("Trabalhado hoje · Folga Semanal")
        existe("03:24:11")
        composeRule.onNodeWithText("Trabalhado").assertDoesNotExist()
    }

    @Test
    fun `ausencia com turno aberto nao repete o total`() {
        mostrar(EstiloResumoDia.EXPANDIDO, turnoDesde = data.atTime(8, 2), jornada = 0, ausencia = TipoAusencia.DayOff)
        existe("03:24:11")
        composeRule.onNodeWithText("Trabalhado").assertDoesNotExist()
    }

    @Test
    fun `folga fechada nao repete o total que ja esta no numero grande`() {
        mostrar(EstiloResumoDia.EXPANDIDO, jornada = 0, classificacao = "Folga Semanal")
        composeRule.onNodeWithText("Trabalhado").assertDoesNotExist()
    }

    @Test
    fun `treinamento mostra as horas trabalhadas`() {
        mostrar(EstiloResumoDia.EXPANDIDO, ausencia = TipoAusencia.DayOff, trabalhado = 480)
        existe("—")
        existe("Trabalhado")
        existe("08h 00min")
    }

    @Test
    fun `abono mostra o total computado no alto e o trabalhado de fato na coluna`() {
        mostrar(EstiloResumoDia.EXPANDIDO, trabalhado = 360, abono = 120)
        existe("Total computado")
        existe("08h 00min")
        existe("Trabalhado de\u00A008h")
        existe("06h 00min")
        existe("Abono de 02h 00min")
    }

    @Test
    fun `abono com turno aberto informa o total na linha do abono`() {
        mostrar(EstiloResumoDia.EXPANDIDO, turnoDesde = data.atTime(8, 2), trabalhado = 204, abono = 120)
        existe("Abono de 02h 00min · total computado 05h 24min")
    }

    @Test
    fun `ferias sem batidas nao tem coluna de trabalhado`() {
        mostrar(EstiloResumoDia.EXPANDIDO, ausencia = TipoAusencia.Ferias, jornada = 0, trabalhado = 0)
        existe("Férias · sem jornada obrigatória")
        naoExiste("Trabalhado")
    }

    @Test
    fun `retido aparece no expandido`() {
        mostrar(EstiloResumoDia.EXPANDIDO, retido = 310)
        existe("Retido 05h 10min · aguardando conciliação")
    }

    @Test
    fun `calculando nao mostra numero provisorio`() {
        mostrar(EstiloResumoDia.EXPANDIDO, calculando = true)
        naoExiste("+02h 10min")
        naoExiste("-04h 36min")
        composeRule.onAllNodesWithText("--h --min").assertCountEquals(4)
    }

    @Test
    fun `os tres icones tem alvo de 48dp em todos os tamanhos`() {
        mostrar(EstiloResumoDia.MINIMIZADO)
        listOf("Fixar o resumo no topo.", "Compartilhar o dia", "Expandir")
            .forEach {
                composeRule.onNodeWithContentDescription(it)
                    .assertWidthIsAtLeast(48.dp)
                    .assertHeightIsAtLeast(48.dp)
            }
    }
}
