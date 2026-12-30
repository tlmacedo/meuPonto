package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheJornadaExcedida
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HomeViewModelPendenciasGeraisTest {

    @Test
    fun `reconciliar deve substituir pendencia antiga pela versao justificada`() {
        val data = LocalDate.of(2026, 6, 18)

        val antiga = pendencia(
            data = data,
            temJustificativa = false,
            justificativa = null
        )

        val atualizada = pendencia(
            data = data,
            temJustificativa = true,
            justificativa = "Autorizado pelo gestor."
        )

        val resultado = reconciliarPendenciasGeraisHome(
            atuais = listOf(antiga),
            pendenciaAtualizada = atualizada,
            dataAtualizada = data
        )

        assertEquals(1, resultado.size)
        assertEquals(data, resultado.first().data)
        assertEquals(true, resultado.first().temJustificativa)
        assertEquals(StatusDiaPonto.INFO, resultado.first().status)
    }

    @Test
    fun `reconciliar deve remover data quando validacao atual nao retorna pendencia`() {
        val data = LocalDate.of(2026, 6, 18)

        val resultado = reconciliarPendenciasGeraisHome(
            atuais = listOf(
                pendencia(data = data),
                pendencia(data = data.minusDays(1))
            ),
            pendenciaAtualizada = null,
            dataAtualizada = data
        )

        assertEquals(listOf(data.minusDays(1)), resultado.map { it.data })
    }

    @Test
    fun `reconciliar preserva falta sem registro quando validacao do dia nao devolve pendencia`() {
        val data = LocalDate.of(2026, 6, 18)
        val falta = PendenciaDia(
            data = data,
            inconsistencias = listOf(InconsistenciaDetectada(Inconsistencia.FALTA_SEM_JUSTIFICATIVA)),
            quantidadePontos = 0
        )

        val resultado = reconciliarPendenciasGeraisHome(
            atuais = listOf(falta),
            pendenciaAtualizada = null,
            dataAtualizada = data
        )

        assertEquals(listOf(falta), resultado)
        assertEquals(1, HomeUiState(pendenciasGerais = resultado.map { it.copy(data = LocalDate.now().minusDays(1)) }).diasSemRegistro.size)
    }

    @Test
    fun `reconciliar remove a falta quando o dia ganhou ponto e a validacao nao devolve pendencia`() {
        val data = LocalDate.of(2026, 6, 18)
        val falta = PendenciaDia(
            data = data,
            inconsistencias = listOf(InconsistenciaDetectada(Inconsistencia.FALTA_SEM_JUSTIFICATIVA)),
            quantidadePontos = 0
        )

        val resultado = reconciliarPendenciasGeraisHome(
            atuais = listOf(falta),
            pendenciaAtualizada = null,
            dataAtualizada = data,
            diaTemPontos = true
        )

        assertEquals(emptyList<PendenciaDia>(), resultado)
    }

    private fun pendencia(
        data: LocalDate,
        temJustificativa: Boolean = false,
        justificativa: String? = null
    ): PendenciaDia {
        return PendenciaDia(
            data = data,
            inconsistencias = listOf(
                InconsistenciaDetectada(
                    inconsistencia = Inconsistencia.JORNADA_EXCEDIDA_10H,
                    // "Total: 17h 15min | Máximo: 10h 0min"
                    detalhes = detalheJornadaExcedida(1035, 600)
                )
            ),
            quantidadePontos = 6,
            temJustificativa = temJustificativa,
            justificativa = justificativa,
            isHoje = false
        )
    }
}
