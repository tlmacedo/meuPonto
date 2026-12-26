package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import java.time.LocalDate

/**
 * Folha com as faltas que a contagem automática encontrou no período aquisitivo. Só leitura:
 * cada linha leva ao dia na Home. A soma bate sempre com a contagem automática do ciclo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FaltasDoCicloSheet(
    ciclo: CicloComSaldo,
    onAbrirDia: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val faltas = ciclo.faltasAutomaticas
    val fonteGrande = LocalDensity.current.fontScale > 1.3f
    val res = LocalContext.current.resources
    val aviso = TextosFaltasCiclo.avisoAjuste(res, ciclo.ciclo.faltasAjuste)

    ThemedModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.ferias_faltas_titulo),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = TextosFaltasCiclo.subtitulo(res, ciclo.ciclo),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (aviso != null) {
                Text(text = aviso, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            HorizontalDivider()
            faltas.forEach { falta ->
                val descricaoAbrir = TextosFaltasCiclo.descricaoAbrir(res, falta)
                val modifierLinha = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = { onAbrirDia(falta.primeiroDia) })
                    .semantics { contentDescription = descricaoAbrir }
                val textoDaFalta: @Composable (Modifier) -> Unit = { m ->
                    Column(modifier = m.padding(vertical = 8.dp)) {
                        Text(TextosFaltasCiclo.rotulo(res, falta), style = MaterialTheme.typography.bodyMedium)
                        if (falta.motivo != null) {
                            Text(
                                text = falta.motivo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                val link: @Composable () -> Unit = {
                    Text(
                        text = stringResource(R.string.ferias_faltas_abrir_dia),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline
                    )
                }
                if (fonteGrande) {
                    // Fonte grande: o link desce para baixo do texto em vez de espremer a data.
                    Column(modifier = modifierLinha) {
                        textoDaFalta(Modifier.fillMaxWidth())
                        link()
                        Spacer(Modifier.height(8.dp))
                    }
                } else {
                    Row(
                        modifier = modifierLinha,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        textoDaFalta(Modifier.weight(1f))
                        link()
                    }
                }
                HorizontalDivider()
            }
            Text(
                text = TextosFaltasCiclo.total(res, faltas.sumOf { it.dias }),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
