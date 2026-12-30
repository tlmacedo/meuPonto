// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaSecoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.core.texto.rotulos.impactoResumidoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloTipoCompleto
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.dia.TextoSituacaoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.presentation.theme.Amber
import br.com.tlmacedo.meuponto.presentation.theme.Cyan
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.PurpleFeriado
import br.com.tlmacedo.meuponto.presentation.theme.Rose

internal fun textoHistoricoSemRegistro(res: Resources, infoDia: InfoDiaHistorico): String {
    /*
     * Regras visuais do Histórico:
     * - futuro sem registro não mostra nada;
     * - descanso/folga semanal já passado aparece como descanso semanal;
     * - demais dias sem ponto continuam como sem registro.
     */
    return when {
        infoDia.resumoCompleto.isFuturo -> ""
        infoDia.isFolgaSemanal -> res.getString(R.string.historico_descanso_semanal)
        else -> res.getString(R.string.historico_sem_registro)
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
        it.inconsistencia in INCONSISTENCIAS_COBERTAS_POR_AUSENCIA_PARCIAL
    }

    return if (filtradas.isEmpty()) {
        null
    } else {
        pendencia.copy(inconsistencias = filtradas)
    }
}

internal fun inconsistenciasLegadoHistorico(infoDia: InfoDiaHistorico): List<TextoSituacaoDia> {
    val inconsistencias = infoDia.resumoDia.listaInconsistencias
    if (!infoDia.jornadaCompletaComAbono) return inconsistencias

    // Mesma regra de antes, agora pela chave (C-88): retorno do intervalo e saída ausentes são cobertos pela
    // ausência parcial.
    return inconsistencias.filterNot {
        it == TextoSituacaoDia.RETORNO_INTERVALO_AUSENTE || it == TextoSituacaoDia.SAIDA_AUSENTE
    }
}

/**
 * Tipos de pendência que a ausência parcial cobre no Histórico. Vazio de propósito (C-88): o filtro comparava a
 * descrição da pendência com "retorno do intervalo ausente", "saída ausente" e "jornada incompleta", frases
 * que nenhuma das 29 constantes de [Inconsistencia] tem, então nunca removeu nada. A comparação passou a ser
 * por tipo sem mudar o resultado; escolher os tipos que deveriam entrar aqui é correção de regra, fora da C-88.
 */
private val INCONSISTENCIAS_COBERTAS_POR_AUSENCIA_PARCIAL: Set<Inconsistencia> = emptySet()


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
                    stringResource(feriado.tipo.rotuloRes()),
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
                    ausencia.rotuloTipoCompleto(LocalContext.current.resources),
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
            Text(stringResource(ausencia.tipo.impactoResumidoRes()), style = MaterialTheme.typography.labelSmall)
        }
    }
}
