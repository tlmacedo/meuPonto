// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/lixeira/LixeiraItens.kt
package br.com.tlmacedo.meuponto.presentation.screen.lixeira

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

// =============================================================================
// LISTA
// =============================================================================

/**
 * Lista da lixeira: aviso de expiração, um único cartão neutro com uma linha fina por item
 * e a linha informativa de retenção.
 *
 * Os itens ficam num só cartão (padrão visual); a lixeira guarda no máximo 30 dias de pontos,
 * então a lista é curta e não precisa de itens preguiçosos por linha.
 */
@Composable
internal fun LixeiraList(
    itens: List<PontoLixeiraItem>,
    pontosSelecionados: Set<Long>,
    modoSelecao: Boolean,
    quantidadeExpirandoEmBreve: Int,
    onItemClick: (PontoLixeiraItem) -> Unit,
    onItemLongClick: (PontoLixeiraItem) -> Unit,
    onRestaurar: (PontoLixeiraItem) -> Unit,
    onExcluir: (PontoLixeiraItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (quantidadeExpirandoEmBreve > 0) {
            item { AvisoExpiracaoCard(quantidade = quantidadeExpirandoEmBreve) }
        }

        item {
            CartaoNeutro {
                Column(modifier = Modifier.weight(1f)) {
                    itens.forEachIndexed { indice, item ->
                        key(item.id) {
                            if (indice > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            LixeiraItemLinha(
                                item = item,
                                selecionado = item.id in pontosSelecionados,
                                modoSelecao = modoSelecao,
                                onClick = { onItemClick(item) },
                                onLongClick = { onItemLongClick(item) },
                                onRestaurar = { onRestaurar(item) },
                                onExcluir = { onExcluir(item) }
                            )
                        }
                    }
                }
            }
        }

        item { InfoRetencaoCard() }
    }
}

/** Cor da expiração: neutra até 7 dias; âmbar (≤7) e vermelha (≤3) só no texto e na barra. */
@Composable
private fun corExpiracao(diasRestantes: Int): Color = when {
    diasRestantes <= 3 -> MaterialTheme.colorScheme.error
    diasRestantes <= 7 -> MaterialTheme.appColors.warningAccent
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LixeiraItemLinha(
    item: PontoLixeiraItem,
    selecionado: Boolean,
    modoSelecao: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRestaurar: () -> Unit,
    onExcluir: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    // Selecionado: fundo neutro de destaque + marca em Pergaminho (sem verde)
    val fundo = if (selecionado) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(fundo)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = if (modoSelecao) 12.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (modoSelecao) {
            Icon(
                imageVector = if (selecionado) IconesApp.UsarItem else IconesApp.Circulo,
                contentDescription = stringResource(if (selecionado) R.string.lix_selecionado else R.string.lix_nao_selecionado),
                tint = if (selecionado) acentoSecundario() else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp).padding(6.dp)
            )
        } else {
            // Relógio em círculo neutro: a tela inteira já é a lixeira, então sem ícone de lixeira por item
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IconesApp.Historico,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = buildAnnotatedString {
                    append(item.ponto.dataFormatada)
                    append(" ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append(item.ponto.horaFormatada) }
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.nomeEmprego,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            DiasRestantesIndicator(
                diasRestantes = item.diasRestantes,
                expirandoEmBreve = item.expirandoEmBreve
            )
        }

        if (!modoSelecao) {
            IconButton(onClick = onRestaurar) {
                Icon(
                    imageVector = IconesApp.Restaurar,
                    contentDescription = stringResource(R.string.btn_restaurar),
                    tint = acentoSecundario(),
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(onClick = onExcluir) {
                Icon(
                    imageVector = IconesApp.Lixeira,
                    contentDescription = stringResource(R.string.lix_excluir_permanentemente),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/** Texto de dias restantes e barra fina de cantos arredondados (30 dias de retenção). */
@Composable
private fun DiasRestantesIndicator(
    diasRestantes: Int,
    expirandoEmBreve: Boolean
) {
    val progressAnimated by animateFloatAsState(
        targetValue = (diasRestantes / 30f).coerceIn(0f, 1f),
        label = "progress"
    )
    val cor = corExpiracao(diasRestantes)
    val corBarra = if (diasRestantes <= 7) cor else acentoSecundario()

    Column {
        Text(
            text = when {
                diasRestantes <= 0 -> stringResource(R.string.lix_expira_hoje)
                diasRestantes == 1 -> stringResource(R.string.lix_expira_amanha)
                else -> stringResource(R.string.lix_expira_em, diasRestantes)
            },
            style = MaterialTheme.typography.labelSmall,
            color = cor,
            fontWeight = if (expirandoEmBreve) FontWeight.Bold else FontWeight.Normal
        )
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progressAnimated },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = corBarra,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            strokeCap = StrokeCap.Round
        )
    }
}
