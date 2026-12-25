package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Conteúdo do cartão "Migração de Dados" (importação do Ponto Fácil). */
@Composable
internal fun BackupMigracaoConteudo(onNavigateToImportarPontoFacil: () -> Unit) {
    ThemedOutlinedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Importe pontos e ausências de outro app diretamente para o MeuPonto.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onNavigateToImportarPontoFacil,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Icon(IconesApp.ImportarArquivo, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Importar do Ponto Fácil (.xlsx)",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Conteúdo do cartão "Manutenção" (limpeza de registros antigos). */
@Composable
internal fun BackupManutencaoConteudo(
    uiState: BackupUiState,
    onAction: (BackupAction) -> Unit,
    onLimparAgora: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    ThemedOutlinedSurface(
        modifier = Modifier.fillMaxWidth(),
        accentColor = MaterialTheme.colorScheme.error
    ) {
        Column(modifier = Modifier.padding(adaptive.cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    IconesApp.LimparTudo,
                    null,
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Limpar Dados Antigos",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        "Remover registros de ponto anteriores a uma data específica",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            if (adaptive.isStackedLayout) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Manter últimos",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (uiState.mesesParaLimpeza > 1) {
                                    onAction(
                                        BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza - 1)
                                    )
                                }
                            },
                            enabled = uiState.mesesParaLimpeza > 1
                        ) {
                            Text(
                                "-",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                        Text(
                            "${uiState.mesesParaLimpeza} meses",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = {
                                onAction(
                                    BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza + 1)
                                )
                            }
                        ) {
                            Text(
                                "+",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Manter últimos",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = {
                                if (uiState.mesesParaLimpeza > 1) {
                                    onAction(
                                        BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza - 1)
                                    )
                                }
                            },
                            enabled = uiState.mesesParaLimpeza > 1
                        ) {
                            Text(
                                "-",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                        Text(
                            "${uiState.mesesParaLimpeza} meses",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = {
                                onAction(
                                    BackupAction.AlterarMesesLimpeza(uiState.mesesParaLimpeza + 1)
                                )
                            }
                        ) {
                            Text(
                                "+",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { onLimparAgora() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Icon(IconesApp.LimparTudo, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Limpar Dados Agora",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
