package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

// ── Componentes reutilizáveis ────────────────────────────────────────────────

@Composable
internal fun CloudProviderCard(
    isAutenticado: Boolean,
    verificando: Boolean,
    conta: String?,
    ultimoBackup: Long?,
    backupAtivo: Boolean,
    isProcessando: Boolean,
    operacaoAtual: String?,
    operacaoBackup: String,
    operacaoAutenticar: String,
    labelConectar: String,
    descricaoServico: String,
    agendamentoResumo: String,
    onAutenticar: () -> Unit,
    onDeslogar: () -> Unit,
    onBackupAgora: () -> Unit,
    onToggleAutomatico: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    // Quando já existe token salvo (isAutenticado vem do cache local, sem rede), mostra
    // o card "conectado" IMEDIATAMENTE em vez de esperar a validação de rede terminar —
    // a revalidação (verificando) roda em segundo plano e só aparece como um aviso
    // discreto dentro do próprio card. Isso evita o spinner de tela cheia demorado que
    // dava a falsa impressão de estar desconectado logo ao abrir a tela.
    if (verificando && !isAutenticado) {
        ThemedOutlinedSurface(
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .padding(adaptive.cardPadding)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Verificando conexão…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else if (!isAutenticado) {
        ThemedOutlinedSurface(
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(adaptive.cardPadding)) {
                Text(
                    descricaoServico,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAutenticar,
                    // Só desabilita este botão enquanto a autenticação DESTE provedor
                    // está em andamento — isProcessando é uma flag única compartilhada
                    // pela tela toda (exportar, restaurar, autenticar em qualquer
                    // nuvem...), então usá-la sozinha aqui travava o botão de um
                    // provedor enquanto outro estava processando algo sem relação.
                    enabled = !(isProcessando && operacaoAtual == operacaoAutenticar),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isProcessando && operacaoAtual == operacaoAutenticar) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(IconesApp.Pessoa, null)
                    Spacer(Modifier.width(8.dp))
                    Text(labelConectar)
                }
            }
        }
    } else {
        ThemedOutlinedSurface(modifier = modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(adaptive.cardPadding)) {
                if (verificando) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Confirmando sessão em segundo plano…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        IconesApp.Pessoa,
                        null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Conectado como",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            conta ?: "Usuário conectado",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = if (adaptive.isLargeFont) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!adaptive.isVeryLargeFont) {
                        TextButton(onClick = onDeslogar) {
                            Text(
                                "Sair",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                if (adaptive.isVeryLargeFont) {
                    TextButton(onClick = onDeslogar) {
                        Text(
                            "Sair",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Backup Automático",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            agendamentoResumo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = backupAtivo, onCheckedChange = onToggleAutomatico)
                }

                ultimoBackup?.let { ts ->
                    Spacer(Modifier.height(8.dp))
                    val data =
                        LocalDateTime.ofInstant(Instant.ofEpochMilli(ts), ZoneId.systemDefault())
                            .format(DateFormatters.DATA_HORA)
                    Text(
                        "Último backup: $data",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = onBackupAgora,
                    enabled = !(isProcessando && operacaoAtual == operacaoBackup),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isProcessando && operacaoAtual == operacaoBackup) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(
                        IconesApp.Reiniciar,
                        null
                    ); Spacer(Modifier.width(8.dp)); Text("Fazer Backup Agora")
                }
            }
        }
    }
}
