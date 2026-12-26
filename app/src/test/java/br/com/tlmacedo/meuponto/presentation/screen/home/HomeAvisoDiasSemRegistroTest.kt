package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeAvisoDiasSemRegistroTest {

    private fun pendencia(
        data: LocalDate,
        inconsistencia: Inconsistencia = Inconsistencia.FALTA_SEM_JUSTIFICATIVA,
        temJustificativa: Boolean = false
    ) = PendenciaDia(
        data = data,
        inconsistencias = listOf(InconsistenciaDetectada(inconsistencia)),
        quantidadePontos = 0,
        temJustificativa = temJustificativa
    )

    @Test
    fun `diasSemRegistro conta so faltas pendentes ate ontem`() {
        val hoje = LocalDate.now()
        val state = HomeUiState(
            pendenciasGerais = listOf(
                pendencia(hoje.minusDays(1)),
                pendencia(hoje.minusDays(2)),
                pendencia(hoje),
                pendencia(hoje.minusDays(3), temJustificativa = true),
                pendencia(hoje.minusDays(4), Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE)
            )
        )
        assertEquals(
            listOf(hoje.minusDays(1), hoje.minusDays(2)),
            state.diasSemRegistro.map { it.data }
        )
    }

    @Test
    fun `sem faltas a contagem e zero`() {
        assertTrue(HomeUiState().diasSemRegistro.isEmpty())
    }

    @Test
    fun `inconsistenciasHome nao lista falta mas mantem as demais`() {
        val hoje = LocalDate.now()
        val state = HomeUiState(
            dataSelecionada = hoje,
            pendenciasGerais = listOf(
                pendencia(hoje.minusDays(1)),
                pendencia(hoje.minusDays(2), Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE)
            )
        )
        val lista = state.inconsistenciasHome
        assertTrue(lista.none { it.second.inconsistencia == Inconsistencia.FALTA_SEM_JUSTIFICATIVA })
        assertEquals(listOf(hoje.minusDays(2)), lista.map { it.first })
    }

    @Test
    fun `texto do aviso usa singular e plural`() {
        assertEquals("1 dia útil sem registro", textoAvisoDiasSemRegistro(recursos, 1))
        assertEquals("3 dias úteis sem registro", textoAvisoDiasSemRegistro(recursos, 3))
    }

    @Test
    fun `keys da lista incluem o aviso entre erro e inconsistencias`() {
        val hoje = LocalDate.now()
        val state = HomeUiState(
            dataSelecionada = hoje,
            erro = "x",
            pendenciasGerais = listOf(pendencia(hoje.minusDays(1)))
        )
        val inc = listOf(hoje to InconsistenciaDetectada(Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE))
        val keys = itemKeysDaListaDoDia(state, resumoEstaFixo = true, inconsistencias = inc)
        val iErro = keys.indexOf("erro_inline")
        assertEquals("aviso_dias_sem_registro", keys[iErro + 1])
        assertEquals("${hoje}_INTERVALO_MINIMO_INSUFICIENTE", keys[iErro + 2])

        val semFalta = itemKeysDaListaDoDia(HomeUiState(), true, emptyList())
        assertTrue("aviso_dias_sem_registro" !in semFalta)
    }
}
