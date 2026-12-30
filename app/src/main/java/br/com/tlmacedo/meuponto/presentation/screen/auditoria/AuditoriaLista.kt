// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/auditoria/AuditoriaLista.kt
package br.com.tlmacedo.meuponto.presentation.screen.auditoria

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes

/** Estado vazio: ícone neutro e texto explicativo. */
@Composable
internal fun AuditoriaVazia(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = IconesApp.Historico,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.audit_vazia),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.audit_vazia_msg),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

/**
 * Lista agrupada por dia: rótulo da data (secundário, em caixa alta) e um cartão neutro por dia,
 * com as linhas separadas por filete fino.
 */
@Composable
internal fun AuditoriaContent(
    logsAgrupados: Map<LocalDate, List<AuditLog>>,
    onLogClick: (AuditLog) -> Unit
) {
    val dateFormatter = remember { DateFormatters.DATA_COMPLETA }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        logsAgrupados.forEach { (data, logs) ->
            item(key = "dia_$data") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = data.format(dateFormatter).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                    )
                    CartaoDoDia(logs = logs, onLogClick = onLogClick)
                }
            }
        }
    }
}

/** Um cartão neutro por dia (mesmo desenho do CartaoDoAno de Ausências). */
@Composable
private fun CartaoDoDia(logs: List<AuditLog>, onLogClick: (AuditLog) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            logs.forEachIndexed { indice, log ->
                if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                AuditLogItem(log = log, onClick = { onLogClick(log) })
            }
        }
    }
}

/**
 * Descrição mostrada de um registro: o motivo gravado ou, sem ele, a frase padrão no idioma do app (a mesma
 * de [AuditLog.descricaoPadrao], que o ViewModel resolve para a busca e para o CSV).
 */
@Composable
internal fun AuditLog.descricaoMostrada(): String =
    motivo ?: stringResource(
        R.string.dom_auditoria_descricao_padrao, stringResource(acao.rotuloRes()), entidade, entidadeId
    )

@Composable
private fun AuditLogItem(log: AuditLog, onClick: () -> Unit) {
    val timeFormatter = remember { DateFormatters.HORA_COMPLETA }
    val logTime = remember(log.timestamp) {
        Instant.ofEpochMilli(log.timestamp).atZone(ZoneId.systemDefault()).toLocalTime()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconeDaAcao(acao = log.acao, tamanho = 40.dp, tamanhoIcone = 20.dp)

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.descricaoMostrada(),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${log.entidade} • ${logTime.format(timeFormatter)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (log.temDetalhes) {
            Icon(
                imageVector = IconesApp.Informacao,
                contentDescription = stringResource(R.string.audit_ver_detalhes),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Círculo neutro com o ícone da ação; o ícone (e não a cor) distingue o tipo de ação. */
@Composable
internal fun IconeDaAcao(acao: AcaoAuditoria, tamanho: Dp, tamanhoIcone: Dp) {
    Box(
        modifier = Modifier
            .size(tamanho)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = acao.getIcon(),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(tamanhoIcone)
        )
    }
}

/**
 * Ícone de cada ação. Exclusão, Movido para lixeira e Exclusão permanente têm ícones distintos,
 * já que não há mais cor para separá-los: lixeira, arquivo (mais próximo de "lixeira simples", que
 * não existe no catálogo) e x-circle.
 */
@Composable
fun AcaoAuditoria.getIcon(): ImageVector {
    return when (this) {
        AcaoAuditoria.INSERT -> IconesApp.Adicionar
        AcaoAuditoria.UPDATE -> IconesApp.Editar
        AcaoAuditoria.DELETE -> IconesApp.Lixeira
        AcaoAuditoria.SOFT_DELETE -> IconesApp.Arquivar
        AcaoAuditoria.RESTORE -> IconesApp.Restaurar
        AcaoAuditoria.PERMANENT_DELETE -> IconesApp.Limpar
    }
}
