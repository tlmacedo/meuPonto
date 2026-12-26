package br.com.tlmacedo.meuponto.presentation.components.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.assinatura.RecursoPremium
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionSurface
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Card usado quando o usuário tenta acessar um recurso premium.
 */
@Composable
fun PremiumGateCard(
    recurso: RecursoPremium,
    modifier: Modifier = Modifier,
    onVerPlanosClick: () -> Unit
) {
    ThemedSectionSurface(
        modifier = modifier.fillMaxWidth(),
        selected = true
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemedIconTile(icon = IconesApp.Privacidade)

            Text(
                text = stringResource(R.string.comp_recurso_premium),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "${recurso.titulo}: ${recurso.descricao}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = onVerPlanosClick
            ) {
                Icon(IconesApp.Sugestao, contentDescription = null)
                Text(stringResource(R.string.comp_ver_planos))
            }
        }
    }
}
