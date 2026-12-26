// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciasMes.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

private val FormatoMesAno: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

/**
 * Navegação de mês no padrão da Home: seta Anterior, ícone de calendário + "Dezembro de 2026" e seta Próximo,
 * sem cartão próprio. Com fonte muito grande o ícone cede o lugar ao texto. [onMesAlterado] recebe o delta (±1).
 */
@Composable
internal fun PendenciasMes(
    mesReferencia: YearMonth,
    onMesAlterado: (Long) -> Unit,
    modifier: Modifier = Modifier,
    // Telas que não deixam avançar para meses futuros (ex.: Conciliação) desligam a seta Próximo.
    podeAvancar: Boolean = true
) {
    val muitoGrande = LocalAdaptiveInfo.current.isVeryLargeFont
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { onMesAlterado(-1L) }, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = IconesApp.Anterior,
                contentDescription = stringResource(R.string.pend_mes_anterior),
                modifier = Modifier.size(18.dp),
                tint = acentoSecundario()
            )
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!muitoGrande) {
                Icon(
                    imageVector = IconesApp.Calendario,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = acentoSecundario()
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = mesReferencia.format(FormatoMesAno).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = acentoSecundario(),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
        IconButton(onClick = { onMesAlterado(1L) }, enabled = podeAvancar, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = IconesApp.Avancar,
                contentDescription = stringResource(R.string.pend_proximo_mes),
                modifier = Modifier.size(18.dp),
                // Esmaece a seta quando o avanço está desligado (o tint fixo anularia o estado desabilitado).
                tint = acentoSecundario().copy(alpha = if (podeAvancar) 1f else 0.38f)
            )
        }
    }
}
