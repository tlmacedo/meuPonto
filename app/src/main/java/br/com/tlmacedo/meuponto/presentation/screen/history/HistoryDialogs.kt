// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDialogs.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.Amber
import br.com.tlmacedo.meuponto.presentation.theme.Cyan
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.LocalPremiumTokens
import br.com.tlmacedo.meuponto.presentation.theme.PurpleFeriado
import br.com.tlmacedo.meuponto.presentation.theme.Rose
import br.com.tlmacedo.meuponto.presentation.theme.Teal
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado

@Composable
internal fun AusenciasDetalheDialog(
    resumoPeriodo: ResumoPeriodo,
    onDismiss: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(IconesApp.Saude, null, tint = PurpleFeriado)
        },
        title = {
            Text(stringResource(R.string.historico_resumo_de_ausencias), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (resumoPeriodo.quantidadeDeclaracoes > 0) {
                    DetalheDialogLinha(
                        emoji = "📄",
                        label = stringResource(R.string.historico_filtro_declaracoes),
                        quantidade = "${resumoPeriodo.quantidadeDeclaracoes}",
                        valor = resumoPeriodo.totalMinutosDeclaracoes.minutosParaDuracaoCompacta(),
                        color = Info
                    )
                }
                if (resumoPeriodo.diasAtestado > 0) {
                    DetalheDialogLinha(
                        emoji = "🏥",
                        label = stringResource(R.string.historico_filtro_atestados),
                        quantidade = "${resumoPeriodo.diasAtestado}d",
                        valor = resumoPeriodo.totalMinutosAtestado.minutosParaDuracaoCompacta(),
                        color = Rose
                    )
                }
                if (resumoPeriodo.diasFolgaDayOff > 0) {
                    DetalheDialogLinha(
                        emoji = "🎁",
                        label = stringResource(R.string.historico_day_off),
                        quantidade = "${resumoPeriodo.diasFolgaDayOff}d",
                        valor = resumoPeriodo.totalMinutosDayOff.minutosParaDuracaoCompacta(),
                        color = Amber
                    )
                }
                if (resumoPeriodo.diasFaltaJustificada > 0) {
                    DetalheDialogLinha(
                        emoji = "📝",
                        label = stringResource(R.string.historico_falta_justificada),
                        quantidade = "${resumoPeriodo.diasFaltaJustificada}d",
                        valor = resumoPeriodo.totalMinutosFaltaJustificada.minutosParaDuracaoCompacta(),
                        color = saldoColor(1)
                    )
                }
                if (resumoPeriodo.totalMinutosAusenciasTotal == 0) {
                    Text(
                        stringResource(R.string.historico_nenhuma_ausencia),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.historico_entendi)) }
        }
    )
}

@Composable
internal fun DescansoDetalheDialog(
    resumoPeriodo: ResumoPeriodo,
    onDismiss: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(IconesApp.Ferias, null, tint = Teal)
        },
        title = {
            Text(stringResource(R.string.historico_resumo_de_descanso), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (resumoPeriodo.diasFerias > 0) {
                    DetalheDialogLinha(
                        emoji = "🏖️",
                        label = stringResource(R.string.historico_filtro_ferias),
                        quantidade = "${resumoPeriodo.diasFerias}d",
                        valor = null,
                        color = Cyan
                    )
                }
                if (resumoPeriodo.diasFeriado > 0) {
                    DetalheDialogLinha(
                        emoji = "🎉",
                        label = stringResource(R.string.historico_filtro_feriados),
                        quantidade = "${resumoPeriodo.diasFeriado}d",
                        valor = null,
                        color = PurpleFeriado
                    )
                }
                if (resumoPeriodo.diasDescanso > 0) {
                    DetalheDialogLinha(
                        emoji = "🛋️",
                        label = stringResource(R.string.historico_folgas_semanais),
                        quantidade = "${resumoPeriodo.diasDescanso}d",
                        valor = null,
                        color = Teal
                    )
                }
                if (resumoPeriodo.totalDiasDescanso == 0) {
                    Text(
                        stringResource(R.string.historico_nenhum_descanso),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.historico_entendi)) }
        }
    )
}

@Composable
internal fun DetalheDialogLinha(
    emoji: String,
    label: String,
    quantidade: String,
    valor: String?,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(emoji, fontSize = 16.sp)
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                quantidade,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            valor?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = color.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
internal fun EventosSaldoBancoCard(
    eventos: List<AjusteSaldo>,
    modifier: Modifier = Modifier
) {
    val eventosVisiveis = eventos.take(5)
    val restantes = eventos.size - eventosVisiveis.size

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = IconesApp.BancoHoras,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.historico_eventos_de_saldo),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.historico_eventos_de_saldo_explicacao),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))

            eventosVisiveis.forEach { evento ->
                EventoSaldoLinha(evento = evento)
            }

            if (restantes > 0) {
                Text(
                    text = pluralStringResource(R.plurals.historico_mais_eventos, formaPlural(restantes), restantes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
internal fun EventoSaldoLinha(
    evento: AjusteSaldo,
    modifier: Modifier = Modifier
) {
    val isMarcadorZeramento = evento.tipo.name.startsWith("ZERAR_BANCO")
    val valorColor = if (isMarcadorZeramento) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        saldoColor(evento.minutos)
    }
    val valorTexto = if (isMarcadorZeramento) {
        stringResource(R.string.historico_reinicio)
    } else {
        evento.minutos.toLong().minutosParaSaldoFormatado()
    }
    val justificativa = evento.justificativa
        .replace("\n", " ")
        .trim()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = evento.tipo.emoji,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 1.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = evento.tipo.descricao,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = valorTexto,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Black,
                    color = valorColor
                )
            }

            Text(
                text = evento.data.format(DateFormatters.DATA_CURTA),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (justificativa.isNotBlank()) {
                Text(
                    text = justificativa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun SaldoCardInfo(
    label: String,
    valor: Int?,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    indisponivel: Boolean = false
) {
    val adaptive = LocalAdaptiveInfo.current
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    // Indisponível: traço em cor neutra (nunca verde/vermelho) e descrição própria para leitor de tela.
    val corValor = if (indisponivel) MaterialTheme.colorScheme.onSurfaceVariant else color
    val descricaoIndisponivel = stringResource(R.string.historico_saldo_indisponivel)
    Surface(
        modifier = if (indisponivel) {
            modifier.semantics(mergeDescendants = true) { contentDescription = descricaoIndisponivel }
        } else modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = textoSaldoOuTraco(valor, indisponivel),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = if (indisponivel || valor == null) corValor else saldoColor(valor)
            )
        }
    }
}
