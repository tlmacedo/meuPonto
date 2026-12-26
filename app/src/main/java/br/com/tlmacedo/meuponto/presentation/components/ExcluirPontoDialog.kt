// app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ExcluirPontoDialog.kt

package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionSurface
import java.time.format.DateTimeFormatter
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Dialog de confirmação para exclusão de registro de ponto.
 *
 * Exige um motivo obrigatório para auditoria.
 *
 * @param ponto Ponto a ser excluído
 * @param tipoDescricao Descrição do tipo (Entrada/Saída) - calculada dinamicamente pelo índice
 * @param onDismiss Callback ao fechar/cancelar
 * @param onConfirmar Callback ao confirmar exclusão (recebe o motivo)
 * @param isDeleting Se está processando a exclusão
 *
 * @author Thiago
 * @since 7.2.0
 */
@Composable
fun ExclusaoModal(
    ponto: Ponto,
    tipoDescricao: String,
    onDismiss: () -> Unit,
    onConfirmar: (motivo: String) -> Unit,
    isDeleting: Boolean = false
) {
    var motivo by remember { mutableStateOf("") }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    val motivoValido = motivo.trim().length >= 5
    val podeConfirmar = motivoValido && !isDeleting

    ThemedAlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        icon = {
            Icon(
                imageVector = IconesApp.Lixeira,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(48.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.comp_mover_para_a_lixeira),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Informações do ponto
                ThemedSectionSurface(
                    selected = true,
                    accentColor = MaterialTheme.colorScheme.error
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tipoDescricao,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = ponto.hora.format(timeFormatter),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = ponto.dataHora.format(dateFormatter),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.comp_voce_pode_restaurar_este_registro_pela),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Campo de motivo obrigatório
                CleanOutlinedTextField(
                    value = motivo,
                    onValueChange = { motivo = it },
                    label = stringResource(R.string.comp_motivo_da_exclusao),
                    placeholder = stringResource(R.string.comp_descreva_o_motivo_min_5_caracteres),
                    required = true,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    isError = motivo.isNotEmpty() && !motivoValido,
                    supportingText = {
                        Text(stringResource(R.string.comp_minimo_de_5_caracteres_5, motivo.length))
                    },
                    enabled = !isDeleting
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(motivo.trim()) },
                enabled = podeConfirmar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Icon(
                    imageVector = IconesApp.Lixeira,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.comp_mover))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting
            ) {
                Text(stringResource(R.string.comp_cancelar))
            }
        }
    )
}
