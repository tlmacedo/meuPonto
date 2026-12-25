package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncDiagnostico
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.UserDateTimeFormatter
import br.com.tlmacedo.meuponto.util.pluralizar

@Composable
internal fun SupportErrorState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Ops! Algo deu errado",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun SupportSearchAndFilterHeader(
    filtros: ChamadoListFiltros,
    total: Int,
    totalFiltrado: Int,
    onOpenFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenFilters,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
                )
            ) {
                Text(
                    text = formatarResumoFiltrosChamado(filtros),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            OutlinedIconButton(
                onClick = onOpenFilters,
                modifier = Modifier.size(56.dp),
                colors = IconButtonDefaults.outlinedIconButtonColors(
                    containerColor = if (filtros.possuiFiltrosAtivos) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentColor = if (filtros.possuiFiltrosAtivos) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (filtros.possuiFiltrosAtivos) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.56f)
                    }
                )
            ) {
                Icon(
                    imageVector = IconesApp.Ajustes,
                    contentDescription = "Abrir filtros"
                )
            }
        }

        Text(
            text = formatarResumoChamados(totalFiltrado = totalFiltrado, total = total),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ActiveSupportFiltersInfo(
            filtros = filtros,
            total = total,
            totalFiltrado = totalFiltrado
        )
    }
}

@Composable
internal fun SyncDiagnosticsPanel(
    diagnostics: ChamadoSyncDiagnostico,
    pending: Int,
    endpoint: String,
) {
    val (label, color) = when (diagnostics.resultado) {
        "ONLINE" -> "Sincronizado" to MaterialTheme.colorScheme.primary
        "OFFLINE" -> "Offline" to MaterialTheme.colorScheme.tertiary
        else -> (if (pending > 0) "Pendente" else "Sem pendências") to MaterialTheme.colorScheme.tertiary
    }
    val mostrarDetalhes = pending > 0 || diagnostics.ultimoErro != null || diagnostics.resultado == "OFFLINE"
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sincronização: $label", fontWeight = FontWeight.Bold, color = color)
                Text(pluralizar(pending, "pendente", "pendentes"), style = MaterialTheme.typography.labelMedium)
            }
            if (mostrarDetalhes) {
            Text(
                "Servidor: ${endpoint.ifBlank { "não configurado" }}",
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            diagnostics.ultimaTentativa?.let {
                Text(
                    "Última tentativa: ${UserDateTimeFormatter.formatRemote(it)}",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            diagnostics.ultimoErro?.let {
                Text(
                    "Erro: $it",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            }
        }
    }
}


@Composable
private fun ActiveSupportFiltersInfo(
    filtros: ChamadoListFiltros,
    total: Int,
    totalFiltrado: Int
) {
    return
}

@Composable
internal fun EmptySupportState(
    modifier: Modifier = Modifier,
    onAddClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(
                imageVector = IconesApp.Chamados,
                contentDescription = null,
                modifier = Modifier
                    .padding(18.dp)
                    .size(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Nenhum chamado aberto",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Quando precisar reportar um bug, enviar sugestão ou anexar um diagnóstico, comece por aqui.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.clickable(onClick = onAddClick, role = Role.Button)
        ) {
            Text(
                text = "Abrir chamado",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
internal fun NoFilteredSupportState(
    modifier: Modifier = Modifier,
    onLimparFiltros: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Nenhum chamado encontrado",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Ajuste os filtros para ampliar a busca.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = onLimparFiltros) {
            Text("Limpar filtros")
        }
    }
}
