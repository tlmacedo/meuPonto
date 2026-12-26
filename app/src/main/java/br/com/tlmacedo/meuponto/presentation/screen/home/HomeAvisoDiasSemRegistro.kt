package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionSurface
import java.time.LocalDate
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource

/**
 * Dias úteis (até ontem) com falta ainda sem justificativa, vindos das pendências
 * gerais. Alimentam o aviso agregado; não aparecem como cartões individuais.
 */
val HomeUiState.diasSemRegistro: List<PendenciaDia>
    get() {
        val ontem = LocalDate.now().minusDays(1)
        return pendenciasGerais.filter { p ->
            !p.temJustificativa && !p.data.isAfter(ontem) &&
                    p.inconsistencias.any { it.inconsistencia == Inconsistencia.FALTA_SEM_JUSTIFICATIVA }
        }
    }

internal fun textoAvisoDiasSemRegistro(res: Resources, quantidade: Int): String =
    res.getQuantityString(R.plurals.home_dias_uteis_sem_registro, formaPlural(quantidade), quantidade)

/** Aviso discreto e agregado de dias úteis sem registro, com ação "Resolver". */
@Composable
fun AvisoDiasSemRegistro(
    quantidade: Int,
    onVerPendencias: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cor = MaterialTheme.colorScheme.onSecondaryContainer
    ThemedSectionSurface(
        selected = true,
        accentColor = cor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = textoAvisoDiasSemRegistro(LocalContext.current.resources, quantidade),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = cor,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onVerPendencias) {
                Text(text = stringResource(R.string.home_resolver), maxLines = 1, color = cor)
            }
        }
    }
}
