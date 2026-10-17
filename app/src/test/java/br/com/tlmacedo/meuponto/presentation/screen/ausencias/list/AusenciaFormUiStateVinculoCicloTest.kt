package br.com.tlmacedo.meuponto.presentation.screen.ausencias.list

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

/** Garante que editar pelo formulário preserva o vínculo da férias com o ciclo (periodoAquisitivoId). */
class AusenciaFormUiStateVinculoCicloTest {

    private fun feriasVinculada(cicloId: Long?) = Ausencia(
        id = 7,
        empregoId = 1,
        tipo = TipoAusencia.Ferias,
        dataInicio = LocalDate.of(2025, 1, 10),
        dataFim = LocalDate.of(2025, 1, 24),
        periodoAquisitivoId = cicloId
    )

    @Test
    fun edicaoDeFerias_preservaVinculoComOCiclo() {
        val estado = AusenciaFormUiState.fromAusencia(feriasVinculada(42L))

        assertThat(estado.toAusencia().periodoAquisitivoId).isEqualTo(42L)
    }

    @Test
    fun edicaoDeFeriasSemCiclo_continuaSemVinculo() {
        val estado = AusenciaFormUiState.fromAusencia(feriasVinculada(null))

        assertThat(estado.toAusencia().periodoAquisitivoId).isNull()
    }

    @Test
    fun novaAusencia_naoTemVinculo() {
        assertThat(AusenciaFormUiState().toAusencia().periodoAquisitivoId).isNull()
    }
}
