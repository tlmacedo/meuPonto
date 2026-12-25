package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

@Composable
internal fun BackupsValidacaoTooltipDialog(
    onDismiss: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                IconesApp.UsarItem,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Validação guiada do backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Antes de confiar no backup para troca de aparelho, valide este fluxo:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                BackupCheckItem(
                    icon = IconesApp.Documento,
                    text = "1. Exporte o pacote e confirme que o arquivo foi criado como ZIP."
                )

                BackupCheckItem(
                    icon = IconesApp.Informacao,
                    text = "2. Use \"Verificar\" no menu ⋮ do backup para validar se ele está íntegro."
                )

                BackupCheckItem(
                    icon = IconesApp.Restaurar,
                    text = "3. Restaure somente após confirmar que os dados atuais podem ser substituídos."
                )

                BackupCheckItem(
                    icon = IconesApp.UsarItem,
                    text = "4. Em outro aparelho, reconecte serviços externos que exigirem novo login."
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Entendi")
            }
        }
    )
}

@Composable
internal fun BackupCheckItem(
    icon: ImageVector,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(999.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }

        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
