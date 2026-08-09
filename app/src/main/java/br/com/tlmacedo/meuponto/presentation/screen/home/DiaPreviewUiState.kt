// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/DiaPreviewUiState.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import java.time.LocalDate

/**
 * Estado enxuto para o preview de um dia vizinho (anterior/posterior) exibido
 * enquanto o usuário arrasta o carrossel de dias na Home (CHM-20260808-DEC2531B).
 *
 * Diferente de HomeUiState (que carrega pontos, banco de horas e fechamento de
 * ciclo completos), este preview traz só o essencial para uma prévia rápida,
 * evitando repetir o carregamento pesado usado pelo dia oficialmente selecionado.
 */
data class DiaPreviewUiState(
    val data: LocalDate,
    val carregando: Boolean = true,
    val temPontos: Boolean = false,
    val horasTrabalhadasMinutos: Int = 0,
    val saldoDiaMinutos: Int = 0,
    val tipoAusencia: TipoAusencia? = null,
    val isFeriado: Boolean = false
)
