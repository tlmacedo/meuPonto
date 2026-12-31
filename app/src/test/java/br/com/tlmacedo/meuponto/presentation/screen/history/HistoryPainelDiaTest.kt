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
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
        val subtitulo = subtituloDoPainel(recursosHistorico, diaUtilCompleto())

        assertNotEquals("Sem registros neste dia", subtitulo)
        assertEquals("Jornada completa · 2 turnos", subtitulo)
    }

    @Test
    fun `dia sem pontos continua dizendo Sem registros`() {
        assertEquals("Sem registros neste dia", subtituloDoPainel(recursosHistorico, null))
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

    private val hoje = LocalDate.now()

    private fun ausenciaEm(data: LocalDate) = Ausencia(
        id = 5L, empregoId = 1L, tipo = TipoAusencia.Ferias, dataInicio = data, dataFim = data
    )

    private fun feriadoEm(data: LocalDate) = Feriado(
        id = 7L, nome = "Feriado teste", tipo = TipoFeriado.NACIONAL,
        recorrencia = RecorrenciaFeriado.UNICO, dataEspecifica = data, anoReferencia = data.year
    )

    /** Dia com um único ponto (jornada incompleta, sem inconsistência marcada). */
    private fun diaComUmPonto(data: LocalDate, ausencia: Ausencia? = null) = InfoDiaHistorico(
        resumoCompleto = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480),
            pontos = listOf(ponto(data, LocalTime.of(8, 0))),
            ausencias = listOfNotNull(ausencia),
            horarioDiaSemana = horario(data),
            jornadaConsideradaMinutosCalculada = 480
        )
    )

    private fun diaFuturoCom(ausencia: Ausencia? = null, feriado: Feriado? = null, jornada: Int = 480) =
        InfoDiaHistorico(
            resumoCompleto = ResumoDiaCompleto(
                data = futuro,
                resumoDia = ResumoDia(data = futuro, jornadaPrevistaMinutos = jornada),
                ausencias = listOfNotNull(ausencia),
                feriado = feriado,
                horarioDiaSemana = horario(futuro),
                jornadaConsideradaMinutosCalculada = jornada
            )
        )

    @Test
    fun `feriado so na lista do dia ainda mostra o nome digitado`() {
        // Estado que o modelo aceita: lista preenchida e `feriado` nulo. Não pode cair na palavra genérica.
        val base = diaFuturoCom()
        val info = base.copy(
            resumoCompleto = base.resumoCompleto.copy(feriado = null, feriadosDoDia = listOf(feriadoEm(futuro)))
        )
        assertEquals("Feriado teste", info.descricaoCurta(recursosHistorico))
    }

    @Test
    fun `hoje com pontos impares diz Em andamento`() {
        assertEquals("Em andamento · 1 turno", subtituloDoPainel(recursosHistorico, diaComUmPonto(hoje)))
    }

    @Test
    fun `dia futuro sem ausencia diz Dia futuro`() {
        assertEquals("Dia futuro", subtituloDoPainel(recursosHistorico, diaUtilFuturo()))
    }

    @Test
    fun `ausencia com pontos prevalece no subtitulo`() {
        val info = diaComUmPonto(passado, ausenciaEm(passado))
        assertEquals(info.descricaoCurta(recursosHistorico), subtituloDoPainel(recursosHistorico, info))
        assertNotEquals("Em andamento · 1 turno", subtituloDoPainel(recursosHistorico, info))
    }

    @Test
    fun `futuro com ausencia mostra a ausencia e nao Dia futuro`() {
        val info = diaFuturoCom(ausencia = ausenciaEm(futuro))
        assertEquals(info.descricaoCurta(recursosHistorico), subtituloDoPainel(recursosHistorico, info))
        assertNotEquals("Dia futuro", subtituloDoPainel(recursosHistorico, info))
    }

    @Test
    fun `dia passado incompleto sem inconsistencia usa texto neutro e nao Em andamento`() {
        val subtitulo = subtituloDoPainel(recursosHistorico, diaComUmPonto(passado))
        assertNotEquals("Em andamento · 1 turno", subtitulo)
        assertEquals("1 turno registrado", subtitulo)
    }

    @Test
    fun `previsto so existe no futuro util sem ausencia feriado e com valor positivo`() {
        assertEquals(480, previstoDoPainel(diaUtilFuturo()))
        assertNull(previstoDoPainel(diaFuturoCom(ausencia = ausenciaEm(futuro))))
        assertNull(previstoDoPainel(diaFuturoCom(feriado = feriadoEm(futuro))))
        assertNull(previstoDoPainel(diaFuturoCom(jornada = 0)))
        assertNull(previstoDoPainel(diaUtilCompleto()))
    }

    @Test
    fun `painel de futuro com feriado nao mostra Previsto 00h 00min`() {
        val info = diaFuturoCom(feriado = feriadoEm(futuro), jornada = 0)
        composeRule.setContent {
            MeuPontoTheme {
                HistoryPainelDia(futuro, info, saldoAcumulado = 0, acoes = emptyList(), onAcao = {}, onDismiss = {})
            }
        }

        composeRule.onNodeWithText("Previsto").assertDoesNotExist()
        composeRule.onAllNodes(hasText("Feriado teste", substring = true) and hasAnyAncestor(isDialog()))
            .fetchSemanticsNodes().let { assertTrue("feriado ausente", it.isNotEmpty()) }
    }

    /** Dia passado útil (carga 8h) sem ponto e sem ausência. */
    private fun diaPassadoSemRegistro(feriado: Feriado? = null) = InfoDiaHistorico(
        resumoCompleto = ResumoDiaCompleto(
            data = passado,
            resumoDia = ResumoDia(data = passado, jornadaPrevistaMinutos = 480),
            feriado = feriado,
            horarioDiaSemana = horario(passado),
            jornadaConsideradaMinutosCalculada = 480
        )
    )

    @Test
    fun `painel de dia passado sem registro nao mostra saldo do dia`() {
        assertEquals(false, mostrarSaldoDoPainel(diaPassadoSemRegistro()))
    }

    @Test
    fun `painel de dia com ponto mostra saldo`() {
        assertEquals(true, mostrarSaldoDoPainel(diaUtilCompleto()))
    }

    @Test
    fun `painel de feriado passado sem ponto mostra saldo`() {
        assertEquals(true, mostrarSaldoDoPainel(diaPassadoSemRegistro(feriadoEm(passado))))
    }

    private fun diaSemPontoCom(data: LocalDate, tipo: TipoAusencia, ausencia: Ausencia? = null) = InfoDiaHistorico(
        resumoCompleto = ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480, tipoAusencia = tipo),
            ausencias = listOfNotNull(ausencia),
            tipoAusencia = tipo,
            horarioDiaSemana = horario(data),
            jornadaConsideradaMinutosCalculada = 480
        )
    )

    @Test
    fun `painel de declaracao passada sem ponto mostra saldo`() {
        val declaracao = ausenciaEm(passado).copy(tipo = TipoAusencia.Declaracao)
        assertEquals(true, mostrarSaldoDoPainel(diaSemPontoCom(passado, TipoAusencia.Declaracao, declaracao)))
    }

    @Test
    fun `painel de falta injustificada passada sem ponto mostra saldo`() {
        val falta = ausenciaEm(passado).copy(tipo = TipoAusencia.Falta.Injustificada)
        assertEquals(true, mostrarSaldoDoPainel(diaSemPontoCom(passado, TipoAusencia.Falta.Injustificada, falta)))
    }

    @Test
    fun `painel de ferias passadas sem ponto mostra saldo`() {
        val ferias = ausenciaEm(passado).copy(tipo = TipoAusencia.Ferias)
        assertEquals(true, mostrarSaldoDoPainel(diaSemPontoCom(passado, TipoAusencia.Ferias, ferias)))
    }

    @Test
    fun `painel de hoje sem ponto mostra saldo`() {
        val hoje = LocalDate.now()
        val info = InfoDiaHistorico(
            resumoCompleto = ResumoDiaCompleto(
                data = hoje,
                resumoDia = ResumoDia(data = hoje, jornadaPrevistaMinutos = 480),
                horarioDiaSemana = horario(hoje),
                jornadaConsideradaMinutosCalculada = 480
            )
        )
        assertEquals(true, mostrarSaldoDoPainel(info))
    }

    @Test
    fun `painel de dia passado sem registro nao tem o texto Saldo do dia e dia com ponto tem`() {
        composeRule.setContent {
            MeuPontoTheme {
                HistoryPainelDia(passado, diaPassadoSemRegistro(), saldoAcumulado = 0, acoes = emptyList(), onAcao = {}, onDismiss = {})
            }
        }
        composeRule.onNodeWithText("Saldo do dia").assertDoesNotExist()
    }

    @Test
    fun `painel de dia com ponto mostra o texto Saldo do dia`() {
        composeRule.setContent {
            MeuPontoTheme {
                HistoryPainelDia(passado, diaUtilCompleto(), saldoAcumulado = 0, acoes = emptyList(), onAcao = {}, onDismiss = {})
            }
        }
        composeRule.onNodeWithText("Saldo do dia").assertExists()
    }

    @Test
    fun `painel com saldo acumulado nulo nao mostra o bloco Banco de horas`() {
        composeRule.setContent {
            MeuPontoTheme {
                HistoryPainelDia(passado, diaUtilCompleto(), saldoAcumulado = null, acoes = emptyList(), onAcao = {}, onDismiss = {})
            }
        }
        composeRule.onNodeWithText("Banco de horas").assertDoesNotExist()
    }
}
