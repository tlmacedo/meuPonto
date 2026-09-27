// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/calendario/CalendarioModoLista.kt
package br.com.tlmacedo.meuponto.presentation.screen.calendario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.AusenciaCard
import br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.components.FeriadoCard
import java.time.LocalDate

/** Item unificado usado para ordenar feriados e ausências na visualização em lista. */
private sealed class ItemCalendarioLista {
    abstract val data: LocalDate

    data class DeFeriado(val feriado: Feriado, override val data: LocalDate) : ItemCalendarioLista()
    data class DeAusencia(val ausencia: Ausencia, override val data: LocalDate) : ItemCalendarioLista()
}

/**
 * Modo lista da tela Calendário unificada: reaproveita [FeriadoCard] e [AusenciaCard]
 * já existentes, filtrando pelas camadas ativas em [uiState] e ordenando por data
 * (mais recente primeiro).
 *
 * @author Thiago
 * @since 1.3.0
 */
@Composable
fun CalendarioModoLista(
    uiState: CalendarioUiState,
    onEditarFeriado: (Long) -> Unit,
    onEditarAusencia: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val mostrarFeriados = uiState.camadasAtivas.contains(CamadaCalendario.TODOS) ||
        uiState.camadasAtivas.contains(CamadaCalendario.FERIADOS)
    val mostrarAusencias = uiState.camadasAtivas.contains(CamadaCalendario.TODOS) ||
        uiState.camadasAtivas.contains(CamadaCalendario.AUSENCIAS)

    val itens = buildList {
        if (mostrarFeriados) {
            uiState.feriados.forEach { feriado ->
                feriado.getDataParaAno(LocalDate.now().year)?.let { data ->
                    add(ItemCalendarioLista.DeFeriado(feriado, data))
                }
            }
        }
        if (mostrarAusencias) {
            uiState.ausencias.forEach { ausencia ->
                add(ItemCalendarioLista.DeAusencia(ausencia, ausencia.dataInicio))
            }
        }
    }.sortedByDescending { it.data }

    if (itens.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (!mostrarFeriados && !mostrarAusencias) {
                    "Dias letivos não têm itens de lista — veja no modo Calendário"
                } else {
                    "Nada por aqui ainda"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(itens, key = {
            when (it) {
                is ItemCalendarioLista.DeFeriado -> "feriado_${it.feriado.id}"
                is ItemCalendarioLista.DeAusencia -> "ausencia_${it.ausencia.id}"
            }
        }) { item ->
            when (item) {
                is ItemCalendarioLista.DeFeriado -> FeriadoCard(
                    feriado = item.feriado,
                    onEditar = { onEditarFeriado(item.feriado.id) },
                    onExcluir = {},
                    onToggleAtivo = {},
                    onClick = { onEditarFeriado(item.feriado.id) }
                )

                is ItemCalendarioLista.DeAusencia -> AusenciaCard(
                    ausencia = item.ausencia,
                    onEditar = { onEditarAusencia(item.ausencia.id) },
                    onExcluir = {},
                    onClick = { onEditarAusencia(item.ausencia.id) }
                )
            }
        }
    }
}
