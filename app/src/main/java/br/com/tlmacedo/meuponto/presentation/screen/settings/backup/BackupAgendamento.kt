package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.BackupPeriodo
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionHeader
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalTime

/**
 * Configuração global do agendamento do backup automático (período + horário), aplicada
 * a todos os destinos automáticos ativos (local e/ou nuvem). O toggle de backup local é
 * independente dos toggles de nuvem (cada card de provedor tem o seu próprio).
 */
@Composable
internal fun AgendamentoBackupSection(
    backupAutomaticoLocalAtivo: Boolean,
    backupPeriodo: BackupPeriodo,
    backupHora: Int,
    backupMinuto: Int,
    onToggleBackupLocal: (Boolean) -> Unit,
    onAlterarAgendamento: (periodo: BackupPeriodo, hora: Int, minuto: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTimePicker by remember { mutableStateOf(false) }

    if (showTimePicker) {
        TimePickerDialog(
            titulo = "Horário do backup automático",
            horaInicial = LocalTime.of(backupHora, backupMinuto),
            onConfirm = { hora ->
                onAlterarAgendamento(backupPeriodo, hora.hour, hora.minute)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    ThemedOutlinedSurface(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Backup local automático",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Salva um pacote no dispositivo, sem precisar de nuvem",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = backupAutomaticoLocalAtivo, onCheckedChange = onToggleBackupLocal)
            }

            HorizontalDivider()

            Text(
                "Período e horário valem para o backup local e para os provedores de nuvem com backup automático ativo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BackupPeriodo.entries.forEach { periodo ->
                    val selecionado = periodo == backupPeriodo
                    OutlinedButton(
                        onClick = { onAlterarAgendamento(periodo, backupHora, backupMinuto) },
                        modifier = Modifier.weight(1f),
                        colors = if (selecionado) {
                            ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            ButtonDefaults.outlinedButtonColors()
                        }
                    ) {
                        Text(periodo.descricao, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            OutlinedButton(
                onClick = { showTimePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(IconesApp.Historico, null)
                Spacer(Modifier.width(8.dp))
                Text("Horário: %02d:%02d".format(backupHora, backupMinuto))
            }
        }
    }
}

@Composable
internal fun BackupChevronIndicator(
    expanded: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(24.dp)) {
        val strokeWidth = 3.2.dp.toPx()

        val left = Offset(
            x = size.width * 0.24f,
            y = if (expanded) size.height * 0.62f else size.height * 0.38f
        )
        val center = Offset(
            x = size.width * 0.50f,
            y = if (expanded) size.height * 0.38f else size.height * 0.62f
        )
        val right = Offset(
            x = size.width * 0.76f,
            y = if (expanded) size.height * 0.62f else size.height * 0.38f
        )

        drawLine(
            color = color,
            start = left,
            end = center,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = center,
            end = right,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun CollapsibleBackupSectionCard(
    title: String,
    summary: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        accentColor = accentColor
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle, role = Role.Button)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.11f)
                ) {
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
                ) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BackupChevronIndicator(
                            expanded = expanded,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (expanded) {
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
internal fun SectionHeader(title: String, icon: ImageVector, modifier: Modifier = Modifier) {
    ThemedSectionHeader(title = title, icon = icon, modifier = modifier)
}

/**
 * Estado vazio da seção "Backups Internos": convida o usuário a escolher a
 * pasta pública onde os backups ficam (ex.: Download/MeuPonto). Sem essa
 * concessão, o Android não permite ao app listar arquivos que ele não criou.
 */
@Composable
internal fun EscolherPastaBackupsCard(
    pastaConfigurada: Boolean,
    onEscolherPasta: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedOutlinedSurface(
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (pastaConfigurada) {
                    "Nenhum backup encontrado na pasta configurada."
                } else {
                    "Seus backups podem estar na pasta Download/MeuPonto deste aparelho. " +
                            "No seletor que vai abrir, NÃO selecione a pasta Download " +
                            "diretamente — o Android bloqueia esse acesso desde a versão 11 " +
                            "(mensagem \"Para proteger sua privacidade, escolha outra " +
                            "pasta\"). Se a pasta MeuPonto já existe dentro de Download, " +
                            "apenas toque para ABRIR/ENTRAR nela e então toque em \"Usar " +
                            "esta pasta\" (não selecione pelo checkbox/seleção múltipla de " +
                            "fora — é preciso estar com ela aberta, como se fosse navegar " +
                            "para dentro). Se ainda não existir, toque em \"Criar nova " +
                            "pasta\", nomeie como \"MeuPonto\", entre nela e então toque em " +
                            "\"Usar esta pasta\"."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onEscolherPasta) {
                Icon(
                    imageVector = IconesApp.ImportarArquivo,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (pastaConfigurada) "Alterar pasta de backups"
                    else "Escolher pasta de backups (Download/MeuPonto)"
                )
            }
        }
    }
}
