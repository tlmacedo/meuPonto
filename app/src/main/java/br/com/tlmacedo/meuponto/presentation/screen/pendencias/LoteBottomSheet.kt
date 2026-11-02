// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/LoteBottomSheet.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ModoLote
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.screen.settings.comprovantes.DateRangePickerModal
import java.time.LocalDate

/** Ponto único de entrada na tela: mostra o sheet de lote quando há um lote em edição. */
@Composable
internal fun PendenciasLoteHost(state: PendenciasUiState, onEvent: (PendenciasEvent) -> Unit) {
    val lote = state.lote ?: return
    LoteBottomSheet(
        lote = lote,
        isAplicando = state.isAplicandoLote,
        mesReferencia = state.mesReferencia.atDay(1),
        onEvent = onEvent
    )
}

/** Texto do botão de período: pede a escolha ou mostra o intervalo. */
internal fun textoPeriodoLote(inicio: LocalDate?, fim: LocalDate?): String =
    if (inicio == null || fim == null) "Escolher período"
    else "${inicio.format(DATE_FORMATTER)} a ${fim.format(DATE_FORMATTER)}"

/** Confirmar exige período e motivo preenchidos. */
internal fun loteConfirmavel(lote: LoteState): Boolean =
    lote.inicio != null && lote.fim != null && lote.motivo.isNotBlank()

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LoteBottomSheet(
    lote: LoteState,
    isAplicando: Boolean,
    mesReferencia: LocalDate,
    onEvent: (PendenciasEvent) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mostrarPeriodo by rememberSaveable { mutableStateOf(false) }

    ThemedModalBottomSheet(
        onDismissRequest = { onEvent(PendenciasEvent.FecharLote) },
        sheetState = sheetState,
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Resolver dias sem registro em lote",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Só os dias sem registro e sem justificativa do período são resolvidos; os demais são ignorados.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(onClick = { mostrarPeriodo = true }, enabled = !isAplicando) {
                Text(text = textoPeriodoLote(lote.inicio, lote.fim), maxLines = 2, textAlign = TextAlign.Center)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ModoChip("Justificar os dias", ModoLote.JUSTIFICATIVA, lote.modo, onEvent)
                ModoChip("Registrar falta justificada", ModoLote.AUSENCIA, lote.modo, onEvent)
            }

            CleanOutlinedTextField(
                value = lote.motivo,
                onValueChange = { onEvent(PendenciasEvent.AlterarMotivoLote(it)) },
                label = "Motivo",
                placeholder = "Descreva o motivo...",
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.small
            )

            // FlowRow: o botão desce de linha em vez de quebrar o rótulo no meio da palavra.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { onEvent(PendenciasEvent.FecharLote) }, enabled = !isAplicando) {
                    Text("Cancelar", maxLines = 2)
                }
                Button(
                    onClick = { onEvent(PendenciasEvent.ConfirmarLote) },
                    enabled = loteConfirmavel(lote) && !isAplicando
                ) {
                    if (isAplicando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        // Quebra só entre espaços; o botão cresce em altura em vez de cortar o texto.
                        Text("Resolver dias", maxLines = 2, softWrap = true, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }

    if (mostrarPeriodo) {
        DateRangePickerModal(
            initialStartDate = lote.inicio ?: mesReferencia,
            initialEndDate = lote.fim ?: mesReferencia,
            onDismiss = { mostrarPeriodo = false },
            onDateSelected = { ini, fim ->
                mostrarPeriodo = false
                onEvent(PendenciasEvent.AlterarPeriodoLote(ini, fim))
            }
        )
    }
}

@Composable
private fun ModoChip(
    rotulo: String,
    modo: ModoLote,
    atual: ModoLote,
    onEvent: (PendenciasEvent) -> Unit
) {
    FilterChip(
        selected = atual == modo,
        onClick = { onEvent(PendenciasEvent.AlterarModoLote(modo)) },
        label = { Text(text = rotulo, style = MaterialTheme.typography.labelMedium) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}
