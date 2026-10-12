// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Timeline visual de um turno.
 *
 * Este componente não altera regra de negócio:
 * - usa os valores já calculados em IntervaloPonto;
 * - preserva hora real, hora considerada, duração do turno e pausa;
 * - apenas reorganiza a apresentação para formato de linha do tempo.
 */
@Composable
fun IntervaloCard(
    intervalo: IntervaloPonto,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    mostrarContadorTempoReal: Boolean = true,
    mostrarNsr: Boolean = false,
    horaPrevisaoSaida: LocalTime? = null,
    dataHoraInicioIntervalo: LocalDateTime? = null,
    isPrimeiroDaTimeline: Boolean = false,
    isUltimoDaTimeline: Boolean = false,
    estilo: EstiloVisualizacaoTurno = EstiloVisualizacaoTurno.TIMELINE,
    numeroTurno: Int = 1,
    onEditar: (Ponto) -> Unit = {},
    onExcluir: (Ponto) -> Unit = {},
    onVerFoto: (Ponto) -> Unit = {},
    onVerLocalizacao: (Ponto) -> Unit = {}
) {
    when (estilo) {
        EstiloVisualizacaoTurno.TIMELINE -> IntervaloCardTimeline(
            intervalo = intervalo,
            modifier = modifier,
            mostrarContadorTempoReal = mostrarContadorTempoReal,
            mostrarNsr = mostrarNsr,
            horaPrevisaoSaida = horaPrevisaoSaida,
            dataHoraInicioIntervalo = dataHoraInicioIntervalo,
            isPrimeiroDaTimeline = isPrimeiroDaTimeline,
            isUltimoDaTimeline = isUltimoDaTimeline,
            onEditar = onEditar,
            onExcluir = onExcluir,
            onVerFoto = onVerFoto,
            onVerLocalizacao = onVerLocalizacao
        )

        EstiloVisualizacaoTurno.BLOCOS -> IntervaloCardBloco(
            intervalo = intervalo,
            numeroTurno = numeroTurno,
            modifier = modifier,
            mostrarContadorTempoReal = mostrarContadorTempoReal,
            mostrarNsr = mostrarNsr,
            horaPrevisaoSaida = horaPrevisaoSaida,
            dataHoraInicioIntervalo = dataHoraInicioIntervalo,
            onEditar = onEditar,
            onExcluir = onExcluir,
            onVerFoto = onVerFoto,
            onVerLocalizacao = onVerLocalizacao
        )
    }

    // Mantidos na assinatura pública para não quebrar chamadas existentes.
    sharedTransitionScope?.let { }
    animatedVisibilityScope?.let { }
}
