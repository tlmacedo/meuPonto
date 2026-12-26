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
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.annotation.StringRes

/** Rótulo do botão: texto em branco sobre justificativa existente significa remover. */
@StringRes
internal fun rotuloAcaoJustificativa(textoAtual: String, temJustificativa: Boolean): Int =
    if (textoAtual.isBlank() && temJustificativa) R.string.pend_remover_justificativa else R.string.btn_salvar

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
                text = stringResource(R.string.pend_justificar_titulo),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(
                    R.string.pend_dia_inconsistencias,
                    dialogo.pendencia.data.format(DATE_FORMATTER),
                    pluralStringResource(R.plurals.pend_inconsistencias, formaPlural(dialogo.pendencia.inconsistencias.size), dialogo.pendencia.inconsistencias.size)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            Text(
                text = stringResource(R.string.pend_sugestoes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SugestoesChips(
                sugestoes = dialogo.sugestoes,
                textoAtual = dialogo.textoAtual,
                onSugestaoSelecionada = onSugestaoSelecionada
            )

            CampoTexto(
                valor = dialogo.textoAtual,
                onValorChange = onTextoAlterado,
                rotulo = stringResource(R.string.pend_justificativa),
                dica = stringResource(R.string.pend_justificativa_dica),
                modifier = Modifier.fillMaxWidth(),
                maxLinhas = 6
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
                    Text(stringResource(R.string.btn_cancelar), maxLines = 2)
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
                            text = stringResource(
                                rotuloAcaoJustificativa(dialogo.textoAtual, dialogo.pendencia.temJustificativa)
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
