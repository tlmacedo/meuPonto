package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import io.mockk.coEvery
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun `somar e subtrair dao a volta na meia-noite`() {
        val agora = LocalTime.NOON
        assertEquals(LocalTime.of(0, 3), aplicarAjuste(LocalTime.of(23, 58), AjusteHora.Minutos(5), agora))
        assertEquals(LocalTime.of(23, 57), aplicarAjuste(LocalTime.of(0, 2), AjusteHora.Minutos(-5), agora))
    }

    @Test
    fun `agora descarta os segundos`() {
        assertEquals(
            LocalTime.of(17, 31),
            aplicarAjuste(LocalTime.of(8, 0), AjusteHora.Agora, LocalTime.of(17, 31, 42))
        )
    }

    @Test
    fun `ajuste passando da meia-noite nao muda o dia do registro`() {
        abrirEm(LocalTime.of(23, 58))
        val competencia = modal.dataCompetencia
        val diaDaBatida = modal.dataHora.toLocalDate()

        fixture.agir(HomeAction.AjustarHoraRegistroModal(AjusteHora.Minutos(5)))

        assertEquals(LocalTime.of(0, 3), modal.dataHora.toLocalTime())
        assertEquals(diaDaBatida, modal.dataHora.toLocalDate())
        assertEquals(competencia, modal.dataCompetencia)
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
