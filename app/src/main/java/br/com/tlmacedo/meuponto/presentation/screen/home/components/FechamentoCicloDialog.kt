// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/components/FechamentoCicloDialog.kt
package br.com.tlmacedo.meuponto.presentation.screen.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.screen.home.EstadoCiclo
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Dialog de confirmação para fechamento de ciclo do banco de horas.
 *
 * @author Thiago
 * @since 6.2.0
 */
@Composable
fun FechamentoCicloDialog(
    estadoCiclo: EstadoCiclo.Pendente,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Text(
                text = stringResource(R.string.home_fechar_ciclo_do_banco),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_o_ciclo_do_banco_de_horas),
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = stringResource(R.string.home_periodo, estadoCiclo.ciclo.periodoDescricao),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.home_saldo_a_zerar),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = " ${estadoCiclo.ciclo.saldoAtualFormatado}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (estadoCiclo.ciclo.saldoAtualMinutos >= 0) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }

                Text(
                    text = buildString {
                        if (estadoCiclo.ciclo.saldoAtualMinutos > 0) {
                            append(stringResource(R.string.home_voce_tem_horas_positivas))
                            append(stringResource(R.string.home_elas_serao_registradas_no_historico))
                        } else if (estadoCiclo.ciclo.saldoAtualMinutos < 0) {
                            append(stringResource(R.string.home_voce_tem_horas_negativas))
                            append(stringResource(R.string.home_o_debito_sera_registrado_no_historico))
                        } else {
                            append(stringResource(R.string.home_seu_saldo_esta_zerado))
                            append(stringResource(R.string.home_nenhum_ajuste_necessario))
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Text(stringResource(R.string.home_fechar_ciclo))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancelar) {
                Text(stringResource(R.string.home_depois))
            }
        }
    )
}
