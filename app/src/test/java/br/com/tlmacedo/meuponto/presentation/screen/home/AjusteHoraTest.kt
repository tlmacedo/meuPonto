package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import io.mockk.coEvery
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Ajuste de hora no modal de registro: aritmética de relógio e preservação dos demais campos. */
@OptIn(ExperimentalCoroutinesApi::class)
class AjusteHoraTest {

    private val emprego = Emprego(id = 5, nome = "Empresa")
    private val hoje = LocalDate.now()
    private val fixture = HomeViewModelFixture(
        empregoAtivo = emprego,
        configuracao = ConfiguracaoEmprego(empregoId = 5, comentarioObrigatorioHoraExtra = true)
    )

    @After
    fun tearDown() = fixture.encerrar()

    private val modal get() = fixture.estado.registrarPontoModal!!

    private fun abrirEm(hora: LocalTime) {
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirRegistrarPontoModal(LocalDateTime.of(hoje, hora)))
    }

    private fun em(hora: Int, minuto: Int, segundo: Int = 0) = LocalDateTime.of(hoje, LocalTime.of(hora, minuto, segundo))

    @Test
    fun `somar e subtrair param na meia-noite`() {
        val agora = em(12, 0)
        assertEquals(LocalTime.of(23, 59), aplicarAjuste(em(23, 58), AjusteHora.Minutos(5), agora))
        assertEquals(LocalTime.of(0, 0), aplicarAjuste(em(0, 2), AjusteHora.Minutos(-5), agora))
        assertEquals(LocalTime.of(17, 26), aplicarAjuste(em(17, 31), AjusteHora.Minutos(-5), agora))
    }

    @Test
    fun `agora descarta os segundos`() {
        assertEquals(LocalTime.of(17, 31), aplicarAjuste(em(8, 0), AjusteHora.Agora, em(17, 31, 42)))
    }

    @Test
    fun `agora nao vale quando a batida e de outro dia`() {
        assertNull(aplicarAjuste(em(8, 0), AjusteHora.Agora, em(0, 30).plusDays(1)))
    }

    @Test
    fun `somar no fim do dia nao volta para o comeco`() {
        abrirEm(LocalTime.of(23, 58))
        val diaDaBatida = modal.dataHora.toLocalDate()

        fixture.agir(HomeAction.AjustarHoraRegistroModal(AjusteHora.Minutos(5)))

        assertEquals(LocalDateTime.of(diaDaBatida, LocalTime.of(23, 59)), modal.dataHora)
    }

    @Test
    fun `agora em batida de outro dia mantem a hora e avisa`() {
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirRegistrarPontoModal(em(8, 0).minusDays(1)))

        fixture.agir(HomeAction.AjustarHoraRegistroModal(AjusteHora.Agora))

        assertEquals(LocalTime.of(8, 0), modal.dataHora.toLocalTime())
        assertTrue(fixture.eventos.any { it is HomeUiEvent.MostrarErro })
    }

    @Test
    fun `hora ajustada a mao apaga a marca do comprovante e mantem o dia seguinte`() {
        val lido = RegistrarPontoModalState(
            dataHora = LocalDateTime.of(hoje.plusDays(1), LocalTime.of(0, 40)),
            dataCompetencia = hoje,
            horaAutoFilled = true,
            showTimePicker = true
        )

        val ajustado = lido.comHora(LocalTime.of(0, 45))

        assertEquals(LocalDateTime.of(hoje.plusDays(1), LocalTime.of(0, 45)), ajustado.dataHora)
        assertFalse(ajustado.horaAutoFilled)
        assertFalse(ajustado.showTimePicker)
    }

    @Test
    fun `o que muda durante a consulta da jornada nao e sobrescrito`() {
        abrirEm(LocalTime.of(8, 0))
        val consulta = CompletableDeferred<Unit>()
        coEvery { fixture.versaoJornadaRepository.buscarPorEmpregoEData(any(), any()) } coAnswers {
            consulta.await()
            null
        }

        fixture.agir(HomeAction.AjustarHoraRegistroModal(AjusteHora.Minutos(1)))
        fixture.agir(HomeAction.AtualizarNsrRegistroModal("123"))
        fixture.agir(HomeAction.AtualizarObservacaoRegistroModal("atraso"))
        consulta.complete(Unit)
        fixture.rodar()

        assertEquals(LocalTime.of(8, 1), modal.dataHora.toLocalTime())
        assertEquals("123", modal.nsr)
        assertEquals("atraso", modal.observacao)
    }

    @Test
    fun `ajuste durante o salvamento e ignorado`() {
        abrirEm(LocalTime.of(8, 0))
        val consulta = CompletableDeferred<Unit>()
        coEvery { fixture.horarioDiaSemanaRepository.buscarPorEmpregoEDia(any(), any()) } coAnswers {
            consulta.await()
            null
        }

        fixture.agir(HomeAction.ConfirmarRegistroPontoModal)
        fixture.agir(HomeAction.AjustarHoraRegistroModal(AjusteHora.Minutos(1)))

        assertEquals(LocalTime.of(8, 0), modal.dataHora.toLocalTime())
        consulta.complete(Unit)
        fixture.rodar()
    }
}
