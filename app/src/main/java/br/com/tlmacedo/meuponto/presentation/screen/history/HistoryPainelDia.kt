// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryPainelDia.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Ação oferecida pelo painel inferior do dia. */
sealed interface AcaoDoDia {
    data class CorrigirPonto(val data: LocalDate) : AcaoDoDia
    data class EditarFeriado(val id: Long) : AcaoDoDia
    data class EditarAusencia(val id: Long) : AcaoDoDia
    data class Registrar(val data: LocalDate) : AcaoDoDia
}

/**
 * Botões do painel do dia, em ordem fixa: corrigir ponto (se há pontos), editar feriado (só se
 * ativo), uma edição por ausência e, com o dia vazio, registrar. [data] cobre o dia que não está
 * na janela carregada ([info] nulo); por padrão vem de [info].
 */
fun acoesDoDia(
    info: InfoDiaHistorico?,
    feriado: Feriado?,
    ausencias: List<Ausencia>,
    data: LocalDate? = info?.data
): List<AcaoDoDia> {
    val acoes = buildList {
        if (info != null && info.pontos.isNotEmpty()) add(AcaoDoDia.CorrigirPonto(info.data))
        if (feriado != null && feriado.ativo) add(AcaoDoDia.EditarFeriado(feriado.id))
        ausencias.forEach { add(AcaoDoDia.EditarAusencia(it.id)) }
    }
    return if (acoes.isEmpty() && data != null) listOf(AcaoDoDia.Registrar(data)) else acoes
}

private fun AcaoDoDia.rotulo(): String = when (this) {
    is AcaoDoDia.CorrigirPonto -> "Corrigir ponto"
    is AcaoDoDia.EditarFeriado -> "Editar feriado"
    is AcaoDoDia.EditarAusencia -> "Editar ausência"
    is AcaoDoDia.Registrar -> "Registrar ponto neste dia"
}

/**
 * Painel inferior do dia: horas trabalhadas, turnos, intervalo, saldo do dia, saldo acumulado,
 * pendências (corpo reaproveitado de [DiaDetalhesCorpo]) e os botões de [acoes].
 * [info] é nulo para dia sem dados na janela carregada; [data] identifica o dia nesse caso.
 */
@Composable
internal fun HistoryPainelDia(
    data: LocalDate,
    info: InfoDiaHistorico?,
    saldoAcumulado: Int?,
    acoes: List<AcaoDoDia>,
    onAcao: (AcaoDoDia) -> Unit,
    onDismiss: () -> Unit
) {
    ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                data.format(DateFormatters.DATA) + " · " +
                    data.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR"))
                        .replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            if (info != null) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Horas trabalhadas",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        info.horasTrabalhadasMinutos.minutosParaDuracaoCompacta(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        softWrap = false
                    )
                }
                Spacer(Modifier.height(8.dp))
                DiaDetalhesCorpo(info, saldoAcumulado, sempreSaldos = true)
            } else {
                Text(
                    "Sem registros neste dia",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(16.dp))
            acoes.forEach { acao ->
                Button(onClick = { onAcao(acao) }, modifier = Modifier.fillMaxWidth()) {
                    Text(acao.rotulo())
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Liga o painel ao estado: acha o dia aberto, calcula as ações e encaminha cada uma ao
 * destino já existente (Corrigir/Registrar levam ao dia na Home; feriado/ausência às telas de edição).
 */
@Composable
internal fun HistoryPainelDiaHost(
    uiState: HistoryUiState,
    onFechar: () -> Unit,
    onNavigateToDay: (LocalDate) -> Unit,
    onEditarFeriado: (Long) -> Unit,
    onEditarAusencia: (Long) -> Unit
) {
    val data = uiState.diaAberto ?: return
    val info = uiState.diasHistorico.firstOrNull { it.data == data }
    HistoryPainelDia(
        data = data,
        info = info,
        saldoAcumulado = uiState.saldoAcumuladoAte(data),
        acoes = acoesDoDia(info, info?.feriado, info?.ausencias.orEmpty(), data),
        onAcao = { acao ->
            onFechar()
            when (acao) {
                is AcaoDoDia.CorrigirPonto -> onNavigateToDay(acao.data)
                is AcaoDoDia.Registrar -> onNavigateToDay(acao.data)
                is AcaoDoDia.EditarFeriado -> onEditarFeriado(acao.id)
                is AcaoDoDia.EditarAusencia -> onEditarAusencia(acao.id)
            }
        },
        onDismiss = onFechar
    )
}
