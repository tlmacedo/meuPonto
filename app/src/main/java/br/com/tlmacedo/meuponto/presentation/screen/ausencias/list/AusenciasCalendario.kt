// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/list/AusenciasCalendario.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.list

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.CalendarLegend
import br.com.tlmacedo.meuponto.presentation.components.CalendarView
import br.com.tlmacedo.meuponto.presentation.components.ModoLegenda
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.screen.history.sangriaGradeCalendario
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORMATO_MES = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

/**
 * Calendário anual da tela de Ausências (extraído de AusenciasScreen na Task 11b): um bloco por mês
 * com só feriados e ausências realçados pela cor do tipo, e a legenda desses tipos no fim. O toque
 * num dia cria uma ausência naquela data.
 */
internal fun LazyListScope.itensCalendarioAusencias(
    meses: List<YearMonth>,
    diasHistorico: List<InfoDiaHistorico>,
    onNovaAusencia: (LocalDate) -> Unit
) {
    itemsIndexed(meses, key = { _, mes -> mes.monthValue }) { _, mes ->
        Text(
            text = mes.atDay(1).format(FORMATO_MES).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = acentoSecundario(),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        CalendarView(
            yearMonth = mes,
            diasHistorico = diasHistorico,
            highlightOnlySpecials = true,
            showLegend = false,
            rotuloAcao = stringResource(R.string.ausencia_nova),
            onDateClick = onNovaAusencia,
            // O ThemedScaffold já dá a margem da tela; a grade avança sobre ela como no Histórico
            // (48dp por dia a 360dp, antes a margem era somada duas vezes).
            modifier = Modifier
                .fillMaxWidth()
                .sangriaGradeCalendario()
        )

        Spacer(Modifier.height(24.dp))
    }

    item {
        Spacer(Modifier.height(16.dp))
        CalendarLegend(ModoLegenda.SoEspeciais)
    }
}
