// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainCards.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Cartão do topo de Configurações (Proposta A): emprego ativo em cima e, abaixo, uma linha com
 * "Saldo no mês" e "Último backup" dentro do mesmo cartão. Com fonte grande a linha empilha;
 * com fonte muito grande (≥ 1,6×) o logo some para o nome do emprego respirar.
 */
@Composable
internal fun EmpregoResumoCard(
    nomeEmprego: String,
    logoUri: String?,
    versaoVigente: String,
    saldoMensal: String,
    ultimoBackup: String,
    onEmpregoClick: () -> Unit,
    onBackupClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val adaptive = LocalAdaptiveInfo.current
    ThemedOutlinedSurface(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            EmpregoAtivoLinha(
                nomeEmprego = nomeEmprego,
                logoUri = logoUri,
                versaoVigente = versaoVigente,
                onClick = onEmpregoClick,
            )
            Divisor()
            // Lado a lado no celular; empilha só com fonte grande (≥ 1,3×), quando os dois não cabem.
            if (adaptive.isLargeFont) {
                SaldoCelula(saldoMensal, Modifier.fillMaxWidth())
                Divisor()
                BackupCelula(ultimoBackup, onBackupClick, Modifier.fillMaxWidth())
            } else {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    SaldoCelula(saldoMensal, Modifier.weight(1f).fillMaxHeight())
                    VerticalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )
                    BackupCelula(ultimoBackup, onBackupClick, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun EmpregoAtivoLinha(
    nomeEmprego: String,
    logoUri: String?,
    versaoVigente: String,
    onClick: () -> Unit,
) {
    val adaptive = LocalAdaptiveInfo.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (!adaptive.isVeryLargeFont) {
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (logoUri != null) {
                    LocalImage(
                        imagePath = logoUri,
                        contentDescription = stringResource(R.string.config_logo_da_empresa),
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    ThemedIconTile(
                        icon = IconesApp.Empresa,
                        tint = acentoSecundario(),
                        size = 48.dp,
                        iconSize = 24.dp,
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.config_emprego_ativo),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = nomeEmprego,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (adaptive.isVeryLargeFont) 4 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = versaoVigente,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Seta()
    }
}

/** Saldo do mês: vermelho se negativo, neutro se zerado, verde-água (secundário) se positivo. */
@Composable
private fun SaldoCelula(saldoMensal: String, modifier: Modifier) {
    val cor: Color = when {
        saldoMensal.startsWith("-") -> MaterialTheme.colorScheme.error
        saldoMensal.contains("00:00") -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.secondary
    }
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.config_saldo_no_mes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = saldoMensal,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = cor,
        )
    }
}

@Composable
private fun BackupCelula(ultimoBackup: String, onClick: () -> Unit, modifier: Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.config_ultimo_backup),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = ultimoBackup,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Seta()
    }
}

@Composable
private fun Seta() {
    Icon(
        imageVector = IconesApp.Avancar,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(TAMANHO_SETA),
    )
}

@Composable
private fun Divisor() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}
