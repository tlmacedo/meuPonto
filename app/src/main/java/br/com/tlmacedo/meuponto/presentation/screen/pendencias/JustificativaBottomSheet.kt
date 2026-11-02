// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/JustificativaBottomSheet.kt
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.util.pluralizar

/** Rótulo do botão: texto em branco sobre justificativa existente significa remover. */
internal fun rotuloAcaoJustificativa(textoAtual: String, temJustificativa: Boolean): String =
    if (textoAtual.isBlank() && temJustificativa) "Remover justificativa" else "Salvar"

/** Salvar exige texto; remover só vale quando já existe justificativa. */
internal fun acaoJustificativaHabilitada(textoAtual: String, temJustificativa: Boolean): Boolean =
    textoAtual.isNotBlank() || temJustificativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun JustificativaBottomSheet(
    dialogo: DialogoJustificativaState,
    isSalvando: Boolean,
    onDismiss: () -> Unit,
    onTextoAlterado: (String) -> Unit,
    onSugestaoSelecionada: (String) -> Unit,
    onConfirmar: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ThemedModalBottomSheet(
        onDismissRequest = onDismiss,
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
                text = "Justificar pendências",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Dia ${dialogo.pendencia.data.format(DATE_FORMATTER)} · ${pluralizar(dialogo.pendencia.inconsistencias.size, "inconsistência", "inconsistências")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            Text(
                text = "Sugestões",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SugestoesChips(
                sugestoes = dialogo.sugestoes,
                textoAtual = dialogo.textoAtual,
                onSugestaoSelecionada = onSugestaoSelecionada
            )

            CleanOutlinedTextField(
                value = dialogo.textoAtual,
                onValueChange = onTextoAlterado,
                label = "Justificativa",
                placeholder = "Descreva o motivo da pendência...",
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                shape = MaterialTheme.shapes.small
            )

            /*
             * FlowRow: em tela estreita ou fonte grande o botão desce para a linha de baixo
             * em vez de quebrar o rótulo no meio da palavra.
             */
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss, enabled = !isSalvando) {
                    Text("Cancelar", maxLines = 2)
                }
                Button(
                    onClick = onConfirmar,
                    enabled = acaoJustificativaHabilitada(
                        dialogo.textoAtual,
                        dialogo.pendencia.temJustificativa
                    ) && !isSalvando
                ) {
                    if (isSalvando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = rotuloAcaoJustificativa(
                                dialogo.textoAtual,
                                dialogo.pendencia.temJustificativa
                            ),
                            // Quebra só entre espaços; o botão cresce em altura em vez de cortar o texto.
                            maxLines = 2,
                            softWrap = true,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SugestoesChips(
    sugestoes: List<String>,
    textoAtual: String,
    onSugestaoSelecionada: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        sugestoes.forEach { sugestao ->
            FilterChip(
                selected = textoAtual == sugestao,
                onClick = { onSugestaoSelecionada(sugestao) },
                label = {
                    Text(
                        text = sugestao,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    }
}
