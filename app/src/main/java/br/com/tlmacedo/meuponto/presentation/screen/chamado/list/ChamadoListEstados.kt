package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncDiagnostico
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.util.UserDateTimeFormatter

/**
 * Estado padrão (vazio, sem resultado, busca, erro): ícone em círculo neutro, título, mensagem e ação opcional.
 * [corIcone] só muda para avisos (warning); o verde nunca aparece aqui.
 */
@Composable
internal fun EstadoPadraoChamado(
    icone: ImageVector,
    titulo: String,
    mensagem: String,
    modifier: Modifier = Modifier,
    corIcone: Color = acentoSecundario(),
    acao: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Icon(
                imageVector = icone,
                contentDescription = null,
                tint = corIcone,
                modifier = Modifier
                    .padding(16.dp)
                    .size(32.dp),
            )
        }
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = mensagem,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (acao != null) {
            Spacer(modifier = Modifier.height(4.dp))
            acao()
        }
    }
}

/** Carregando: indicador no acento neutro (o verde fica só no botão principal da tela). */
@Composable
internal fun CarregandoChamado(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = acentoSecundario())
    }
}

@Composable
internal fun SupportErrorState(message: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        EstadoPadraoChamado(
            icone = IconesApp.Alerta,
            titulo = stringResource(R.string.chamado_erro_titulo),
            mensagem = message,
            corIcone = MaterialTheme.appColors.warning,
        )
    }
}

/**
 * Campo de filtros no estilo da família de campos: resumo dos filtros + ícone de ajustes, borda neutra e,
 * com filtro ativo, borda Pergaminho (acento secundário). Abre a folha de filtros.
 */
@Composable
internal fun SupportSearchAndFilterHeader(
    filtros: ChamadoListFiltros,
    total: Int,
    totalFiltrado: Int,
    onOpenFilters: () -> Unit
) {
    val ativo = filtros.possuiFiltrosAtivos
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = onOpenFilters,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (ativo) BorderStroke(2.dp, acentoSecundario())
            else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = formatarResumoFiltrosChamado(LocalContext.current.resources, filtros),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (ativo) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = IconesApp.Ajustes,
                    contentDescription = stringResource(R.string.chamado_abrir_filtros),
                    tint = if (ativo) acentoSecundario() else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Text(
            text = formatarResumoChamados(
                LocalContext.current.resources,
                totalFiltrado = totalFiltrado,
                total = total,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Linha rótulo/valor do painel; com fonte grande (> 1.3×) empilha em coluna. */
@Composable
private fun LinhaPainel(rotulo: String, valor: String, cor: Color = MaterialTheme.colorScheme.onSurface, maxLinhas: Int = 2) {
    if (LocalDensity.current.fontScale > 1.3f) {
        Column {
            Text(rotulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.bodySmall, color = cor, maxLines = maxLinhas, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(rotulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = valor,
                style = MaterialTheme.typography.bodySmall,
                color = cor,
                textAlign = TextAlign.End,
                maxLines = maxLinhas,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Painel de sincronização em cartão neutro: ícone + estado + pendências; detalhes só com pendência, erro ou offline. */
@Composable
internal fun SyncDiagnosticsPanel(
    diagnostics: ChamadoSyncDiagnostico,
    pending: Int,
    endpoint: String,
) {
    val aviso = MaterialTheme.appColors.warning
    val (label, icone, cor) = when (diagnostics.resultado) {
        "ONLINE" -> Triple(R.string.chamado_painel_sincronizado, IconesApp.NuvemSincronizada, acentoSecundario())
        "OFFLINE" -> Triple(R.string.chamado_painel_offline, IconesApp.NuvemDesligada, aviso)
        else -> Triple(if (pending > 0) R.string.chamado_painel_pendente else R.string.chamado_painel_sem_pendencias, IconesApp.Atualizacao, aviso)
    }
    val mostrarDetalhes = pending > 0 || diagnostics.ultimoErro != null || diagnostics.resultado == "OFFLINE"
    val fonteGrande = LocalDensity.current.fontScale > 1.3f
    CartaoNeutro(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val titulo: @Composable (Modifier) -> Unit = { mod ->
                Row(
                    modifier = mod,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(imageVector = icone, contentDescription = null, tint = cor, modifier = Modifier.size(20.dp))
                    Text(
                        stringResource(R.string.chamado_painel_sincronizacao, stringResource(label)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            val contador: @Composable () -> Unit = {
                Text(
                    pluralStringResource(R.plurals.chamado_painel_pendentes, formaPlural(pending), pending),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (fonteGrande) {
                titulo(Modifier)
                contador()
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    titulo(Modifier.weight(1f))
                    contador()
                }
            }
            if (mostrarDetalhes) {
                val naoConfigurado = stringResource(R.string.chamado_painel_nao_configurado)
                LinhaPainel(
                    stringResource(R.string.chamado_painel_servidor),
                    endpoint.ifBlank { naoConfigurado },
                    maxLinhas = 1,
                )
                diagnostics.ultimaTentativa?.let {
                    LinhaPainel(stringResource(R.string.chamado_painel_ultima_tentativa), UserDateTimeFormatter.formatRemote(it))
                }
                diagnostics.ultimoErro?.let {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = IconesApp.Alerta,
                            contentDescription = null,
                            tint = MaterialTheme.appColors.warning,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            stringResource(R.string.chamado_painel_erro, it),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Nenhum chamado ainda: "Abrir chamado" é secundário; o único verde da tela é o FAB "Novo chamado". */
@Composable
internal fun EmptySupportState(
    modifier: Modifier = Modifier,
    onAddClick: () -> Unit
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        EstadoPadraoChamado(
            icone = IconesApp.Chamados,
            titulo = stringResource(R.string.chamado_vazio_titulo),
            mensagem = stringResource(R.string.chamado_vazio_mensagem),
            acao = { BotaoSecundario(texto = stringResource(R.string.chamado_vazio_acao), onClick = onAddClick) },
        )
    }
}

@Composable
internal fun NoFilteredSupportState(
    modifier: Modifier = Modifier,
    onLimparFiltros: () -> Unit
) {
    EstadoPadraoChamado(
        icone = IconesApp.Buscar,
        titulo = stringResource(R.string.chamado_nenhum_encontrado),
        mensagem = stringResource(R.string.chamado_ajuste_filtros),
        modifier = modifier,
        acao = { BotaoTexto(texto = stringResource(R.string.chamado_limpar_filtros), onClick = onLimparFiltros) },
    )
}
