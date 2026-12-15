// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/relogio/OutroDia.kt
package br.com.tlmacedo.meuponto.presentation.components.relogio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.diaMes
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Textos do aviso de que o registro não é de hoje. */
internal data class MarcadorOutroDia(val titulo: String, val detalhe: String, val dataCurta: String)

private val PT_BR = Locale.forLanguageTag("pt-BR")
private val DIA_E_MES = DateTimeFormatter.ofPattern("d 'de' MMMM", PT_BR)
private val DIA_SEMANA = DateTimeFormatter.ofPattern("EEEE", PT_BR)

/** "segunda", "domingo": o dia da semana sem o "-feira". */
private fun diaDaSemana(data: LocalDate): String =
    data.format(DIA_SEMANA).removeSuffix("-feira")

/** "segunda, 12 de outubro"; fora do ano corrente, com o ano. */
internal fun diaPorExtenso(data: LocalDate, hoje: LocalDate): String {
    val ano = if (data.year == hoje.year) "" else " de ${data.year}"
    return "${diaDaSemana(data)}, ${data.format(DIA_E_MES)}$ano"
}

/** Data em que a batida cai de fato, quando é "do dia seguinte". */
internal fun dataReal(dataHora: LocalDateTime, hoje: LocalDate): String {
    val data = dataHora.toLocalDate()
    return "Data real: ${diaDaSemana(data)}, ${diaMes(data, hoje)}, ${dataHora.format(DateFormatters.HORA)}"
}

/** Vale o dia da jornada, não a data real da batida. Nulo quando a jornada é a de hoje. */
internal fun marcadorOutroDia(dataCompetencia: LocalDate, hoje: LocalDate): MarcadorOutroDia? {
    if (dataCompetencia == hoje) return null
    val curta = diaMes(dataCompetencia, hoje)
    return MarcadorOutroDia(
        titulo = if (dataCompetencia == hoje.minusDays(1)) "Registro do dia anterior" else "Registro de outro dia",
        detalhe = "Jornada de ${diaDaSemana(dataCompetencia)}, $curta · não é de hoje",
        dataCurta = curta
    )
}

/** Fora de hoje, o botão de confirmar leva a data da jornada. */
internal fun rotuloConfirmar(tipo: String, marcador: MarcadorOutroDia?): String {
    val base = "Confirmar ${tipo.lowercase()}"
    return if (marcador == null) base else "$base de ${marcador.dataCurta}"
}

/** Faixa em cor de aviso no alto do registro. */
@Composable
internal fun FaixaOutroDia(marcador: MarcadorOutroDia, modifier: Modifier = Modifier) {
    val cor = MaterialTheme.appColors.warningAccent
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.appColors.warningContainer,
        border = BorderStroke(1.dp, cor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = cor)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(marcador.titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cor)
                Text(marcador.detalhe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
