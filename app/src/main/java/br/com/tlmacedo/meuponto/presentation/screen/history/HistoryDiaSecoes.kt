// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaSecoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning as WarningIcon
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.theme.Amber
import br.com.tlmacedo.meuponto.presentation.theme.Cyan
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.PurpleFeriado
import br.com.tlmacedo.meuponto.presentation.theme.Rose
import br.com.tlmacedo.meuponto.presentation.theme.warningColor

internal fun textoHistoricoSemRegistro(infoDia: InfoDiaHistorico): String {
    /*
     * Regras visuais do Histórico:
     * - futuro sem registro não mostra nada;
     * - descanso/folga semanal já passado aparece como descanso semanal;
     * - demais dias sem ponto continuam como sem registro.
     */
    return when {
        infoDia.resumoCompleto.isFuturo -> ""
        infoDia.isFolgaSemanal -> "Descanso semanal"
        else -> "Sem registro"
    }
}

internal fun pendenciaHistorico(infoDia: InfoDiaHistorico): PendenciaDia? {
    val pendencia = infoDia.pendenciaDia ?: return null
    if (!infoDia.jornadaCompletaComAbono) return pendencia

    /*
     * Quando Declaração ou Abono completa a jornada, inconsistências de batida
     * incompleta no restante do dia deixam de ser pendência útil no Histórico.
     */
    val filtradas = pendencia.inconsistencias.filterNot {
        inconsistenciaCobertaPorAusenciaParcial(it.inconsistencia.descricao)
    }

    return if (filtradas.isEmpty()) {
        null
    } else {
        pendencia.copy(inconsistencias = filtradas)
    }
}

internal fun inconsistenciasLegadoHistorico(infoDia: InfoDiaHistorico): List<String> {
    val inconsistencias = infoDia.resumoDia.listaInconsistencias
    if (!infoDia.jornadaCompletaComAbono) return inconsistencias

    return inconsistencias.filterNot(::inconsistenciaCobertaPorAusenciaParcial)
}

private fun inconsistenciaCobertaPorAusenciaParcial(descricao: String): Boolean {
    val normalizada = descricao.trim().lowercase()

    return normalizada == "retorno do intervalo ausente." ||
            normalizada == "retorno do intervalo ausente" ||
            normalizada == "saída ausente." ||
            normalizada == "saída ausente" ||
            normalizada == "saida ausente." ||
            normalizada == "saida ausente" ||
            normalizada == "jornada incompleta"
}


@Composable
internal fun InconsistenciaBadge(pendenciaDia: PendenciaDia?) {
    if (pendenciaDia == null) return
    val (icon, tint) = when (pendenciaDia.status) {
        StatusDiaPonto.BLOQUEADO -> Icons.Outlined.Error to MaterialTheme.colorScheme.error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> Icons.Outlined.WarningIcon to warningColor()
        StatusDiaPonto.INFO -> Icons.Outlined.Info to Info
        else -> return
    }
    Icon(
        imageVector = icon,
        contentDescription = "Inconsistência: ${pendenciaDia.status.name}",
        tint = tint,
        modifier = Modifier.size(14.dp)
    )
}

@Composable
internal fun InconsistenciasSection(pendencia: PendenciaDia) {
    val ordenadas = pendencia.inconsistencias.sortedBy { it.inconsistencia.severidade.ordinal }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ordenadas.forEach { detectada ->
            val tipo = when {
                detectada.isBloqueante -> TipoAlertaInline.BLOQUEANTE
                detectada.isPendente -> TipoAlertaInline.PENDENTE
                else -> TipoAlertaInline.INFO
            }
            AlertaInlineCard(
                tipo = tipo,
                titulo = detectada.inconsistencia.descricao,
                mensagem = detectada.detalhes ?: ""
            )
        }
    }
}

@Composable
internal fun InconsistenciasSectionLegacy(inconsistencias: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                RoundedCornerShape(8.dp)
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                RoundedCornerShape(8.dp)
            )
            .padding(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Atenção: Inconsistências",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(4.dp))
        inconsistencias.forEach { erro ->
            Text(
                "• $erro",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
internal fun FeriadoInfoSection(feriado: Feriado) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = PurpleFeriado.copy(alpha = 0.1f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
            Text("🎉", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    feriado.nome,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PurpleFeriado
                )
                Text(
                    feriado.tipo.descricao,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun AusenciaInfoSection(ausencia: Ausencia) {
    val corFundo = when (ausencia.tipo) {
        TipoAusencia.Ferias -> Cyan.copy(alpha = 0.1f)
        TipoAusencia.Atestado -> Rose.copy(alpha = 0.1f)
        TipoAusencia.Falta.Justificada -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        TipoAusencia.DayOff -> Amber.copy(alpha = 0.1f)
        TipoAusencia.Falta.Injustificada -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val emoji = when (ausencia.tipo) {
        TipoAusencia.Ferias -> "🏖️"
        TipoAusencia.Atestado -> "🏥"
        TipoAusencia.Falta.Justificada -> "📝"
        TipoAusencia.DayOff -> if (ausencia.tipoFolga == TipoFolga.DAY_OFF) "🎁" else "😴"
        TipoAusencia.Falta.Injustificada -> "❌"
        else -> "📄"
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = corFundo,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
            Text(emoji, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    ausencia.tipoDescricaoCompleta,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                ausencia.observacao?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(ausencia.tipo.impactoResumido, style = MaterialTheme.typography.labelSmall)
        }
    }
}
