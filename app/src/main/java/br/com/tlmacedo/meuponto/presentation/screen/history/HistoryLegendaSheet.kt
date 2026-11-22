// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryLegendaSheet.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.CalendarLegend

/**
 * Folha com a legenda do calendário do Histórico (hoje, pendência, saldo e a faixa do período).
 *
 * A legenda original fica no fim do calendário contínuo, longe de quem está no meio da rolagem e
 * sem explicar a faixa azul do mês de RH/ciclo; aqui ela está a um toque do menu da barra.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryLegendaSheet(periodo: PeriodoHistorico?, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Legenda do calendário",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .semantics { heading() }
            )
            Spacer(Modifier.height(8.dp))
            CalendarLegend(comPeriodo = periodo != null, periodoEhCiclo = periodo?.ehCiclo == true)
        }
    }
}
