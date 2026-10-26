package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Painel do dia (Task 11b, fix round 3): dia útil completo com pontos não pode dizer "Sem registros
 * neste dia" (regressão vista no aparelho, 22/10 e 23/09), e dia futuro mostra a jornada prevista
 * em vez de um saldo negativo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HistoryPainelDiaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val passado = LocalDate.now().minusDays(7)
    private val futuro = LocalDate.now().plusDays(7)

    /** Horário de dia útil (8h de carga), como o MontarDiasHistorico preenche no app. */
    private fun horario(data: LocalDate) = HorarioDiaSemana(
        empregoId = 1L, diaSemana = DiaSemana.fromDayOfWeek(data.dayOfWeek), cargaHorariaMinutos = 480
    )

    private fun ponto(data: LocalDate, hora: LocalTime) =
        Ponto(empregoId = 1L, dataHora = LocalDateTime.of(data, hora), horaConsiderada = hora)

    /** Dia útil completo, com 4 pontos e saldo zero: descricaoCurta é nula para ele. */
    private fun diaUtilCompleto(): InfoDiaHistorico {
        val horas = listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(13, 0), LocalTime.of(17, 0))
        return InfoDiaHistorico(
            resumoCompleto = ResumoDiaCompleto(
                data = passado,
                resumoDia = ResumoDia(
                    data = passado, entrada = horas[0], saidaAlmoco = horas[1], voltaAlmoco = horas[2],
                    saida = horas[3], jornadaPrevistaMinutos = 480
                ),
                pontos = horas.map { ponto(passado, it) },
                horarioDiaSemana = horario(passado),
                jornadaConsideradaMinutosCalculada = 480,
                saldoDiaMinutosCalculado = 0
            )
        )
    }

    private fun diaUtilFuturo(): InfoDiaHistorico = InfoDiaHistorico(
        resumoCompleto = ResumoDiaCompleto(
            data = futuro,
            resumoDia = ResumoDia(data = futuro, jornadaPrevistaMinutos = 480),
            horarioDiaSemana = horario(futuro),
            jornadaConsideradaMinutosCalculada = 480,
            saldoDiaMinutosCalculado = -480
        )
    )

    @Test
    fun `dia util completo com pontos nao diz Sem registros`() {
        val subtitulo = subtituloDoPainel(diaUtilCompleto())

        assertNotEquals("Sem registros neste dia", subtitulo)
        assertEquals("Jornada completa · 2 turnos", subtitulo)
    }

    @Test
    fun `dia sem pontos continua dizendo Sem registros`() {
        assertEquals("Sem registros neste dia", subtituloDoPainel(null))
    }

    @Test
    fun `painel de dia futuro mostra o previsto e nao o saldo negativo`() {
        val info = diaUtilFuturo()
        composeRule.setContent {
            MeuPontoTheme {
                HistoryPainelDia(futuro, info, saldoAcumulado = 0, acoes = emptyList(), onAcao = {}, onDismiss = {})
            }
        }

        composeRule.onNode(hasText("Previsto") and hasAnyAncestor(isDialog())).assertExists()
        composeRule.onNodeWithText("-08h 00min", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Saldo do dia").assertDoesNotExist()
    }
}
