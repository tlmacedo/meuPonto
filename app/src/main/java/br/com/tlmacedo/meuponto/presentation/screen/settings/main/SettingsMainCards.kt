// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainCards.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo

@Composable
internal fun SystemStatusCard(
    saldoMensal: String,
    ultimoBackup: String,
    onBackupClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    val stacked = adaptive.isStackedLayout
    val containerModifier = modifier.fillMaxWidth()

    val content: @Composable (Modifier) -> Unit = { itemModifier ->
        ThemedOutlinedSurface(
            modifier = itemModifier.heightIn(min = 78.dp),
            accentColor = when {
                saldoMensal.startsWith("-") -> MaterialTheme.colorScheme.error
                saldoMensal.contains("00:00") -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.secondary
            }
        ) {
            Row(
                modifier = Modifier
                    .padding(if (adaptive.isLargeFont) 14.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Saldo no Mês",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = saldoMensal,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = when {
                            saldoMensal.startsWith("-") -> MaterialTheme.colorScheme.error
                            saldoMensal.contains("00:00") -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.secondary
                        },
                        maxLines = if (adaptive.isLargeFont) 2 else 1
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = when {
                        saldoMensal.startsWith("-") -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                        saldoMensal.contains("00:00") -> MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = 0.6f
                        )

                        else -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        ThemedOutlinedSurface(
            onClick = onBackupClick,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = itemModifier.heightIn(min = 78.dp)
        ) {
            Row(
                modifier = Modifier
                    .padding(if (adaptive.isLargeFont) 14.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Último Backup",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = ultimoBackup,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (adaptive.isLargeFont) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.CloudSync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (stacked) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = containerModifier
        ) {
            content(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = containerModifier.height(IntrinsicSize.Min)
        ) {
            content(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
internal fun ActiveEmploymentCard(
    nomeEmprego: String,
    logoUri: String?,
    versaoVigente: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        accentColor = MaterialTheme.colorScheme.primary,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (adaptive.isLargeFont) 14.dp else 16.dp,
                    vertical = if (adaptive.isLargeFont) 12.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(if (adaptive.isLargeFont) 48.dp else 56.dp),
                contentAlignment = Alignment.Center
            ) {
                if (logoUri != null) {
                    LocalImage(
                        imagePath = logoUri,
                        contentDescription = "Logo da empresa",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    ThemedIconTile(
                        icon = Icons.Outlined.Business,
                        tint = MaterialTheme.colorScheme.primary,
                        size = if (adaptive.isLargeFont) 48.dp else 56.dp,
                        iconSize = if (adaptive.isLargeFont) 24.dp else 28.dp
                    )
                }
            }

            Spacer(modifier = Modifier.width(if (adaptive.isLargeFont) 12.dp else 14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Emprego Ativo",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = nomeEmprego,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = if (adaptive.isLargeFont) 24.sp else 22.sp,
                    maxLines = if (adaptive.isVeryLargeFont) 4 else 3,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.EventNote,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = versaoVigente,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
