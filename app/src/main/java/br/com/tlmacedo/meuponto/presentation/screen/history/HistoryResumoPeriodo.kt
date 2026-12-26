// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryResumoPeriodo.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.Amber
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.PurpleFeriado
import br.com.tlmacedo.meuponto.presentation.theme.Teal
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResumoMes(
    resumoPeriodo: ResumoPeriodo,
    saldoInicialPeriodo: Int,
    saldoAcumuladoTotal: Int,
    saldoIndisponivel: Boolean = false,
    isPeriodoFuturo: Boolean,
    isExpandido: Boolean,
    itensVisiveis: Set<ResumoPeriodoCardItem>,
    ordemItens: List<ResumoPeriodoCardItem>,
    showDragTip: Boolean,
    onToggle: () -> Unit,
    onSaveItems: (Set<ResumoPeriodoCardItem>, List<ResumoPeriodoCardItem>) -> Unit,
    onNavigateToGraficos: () -> Unit,
    onDismissDragTip: () -> Unit,
    modifier: Modifier = Modifier,
    /** Falso na folha de detalhes: sem o ícone de recolher e sem toque no cartão inteiro. */
    mostrarAlternador: Boolean = true
) {
    var showAusenciasDialog by remember { mutableStateOf(false) }
    var showDescansoDialog by remember { mutableStateOf(false) }
    var showConfigResumoDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    if (showHelpDialog) {
        ThemedAlertDialog(
            onDismissRequest = { showHelpDialog = false },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text(stringResource(R.string.historico_entendido))
                }
            },
            icon = { Icon(IconesApp.Ajuda, null) },
            title = { Text(stringResource(R.string.historico_personalizar_resumo_titulo)) },
            text = {
                Text(
                    stringResource(R.string.historico_personalizar_resumo_ajuda)
                )
            }
        )
    }

    if (showAusenciasDialog) {
        AusenciasDetalheDialog(
            resumoPeriodo = resumoPeriodo,
            onDismiss = { showAusenciasDialog = false })
    }
    if (showDescansoDialog) {
        DescansoDetalheDialog(
            resumoPeriodo = resumoPeriodo,
            onDismiss = { showDescansoDialog = false })
    }
    if (showConfigResumoDialog) {
        ResumoPeriodoConfigDialog(
            itensSelecionados = itensVisiveis,
            ordemSelecionada = ordemItens,
            onSaveItems = onSaveItems,
            onDismiss = { showConfigResumoDialog = false }
        )
    }

    val ordemNormalizada = remember(ordemItens) {
        ordemItens.distinct().toMutableList().apply {
            ResumoPeriodoCardItem.entries.forEach { if (!contains(it)) add(it) }
        }.toList()
    }
    val itensVisiveisOrdenados = remember(itensVisiveis, ordemNormalizada) {
        ordemNormalizada.filter { it in itensVisiveis }
    }
    val itensPrincipais = remember(itensVisiveisOrdenados) {
        itensVisiveisOrdenados.filter {
            it == ResumoPeriodoCardItem.DIAS_UTEIS ||
                    it == ResumoPeriodoCardItem.TRABALHADO ||
                    it == ResumoPeriodoCardItem.META
        }
    }
    val itensSecundarios = remember(itensVisiveisOrdenados) {
        itensVisiveisOrdenados.filter {
            it == ResumoPeriodoCardItem.SALDO ||
                    it == ResumoPeriodoCardItem.AUSENCIAS ||
                    it == ResumoPeriodoCardItem.DESCANSO ||
                    it == ResumoPeriodoCardItem.TOLERANCIAS
        }
    }
    val itensSaldo = remember(itensVisiveisOrdenados) {
        itensVisiveisOrdenados.filter {
            it == ResumoPeriodoCardItem.SALDO_INICIAL ||
                    it == ResumoPeriodoCardItem.BANCO_HORAS
        }
    }

    ThemedOutlinedSurface(
        accentColor = if (isPeriodoFuturo) PurpleFeriado else MaterialTheme.colorScheme.primary,
        onClick = if (mostrarAlternador) onToggle else null,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(
                            if (isPeriodoFuturo) R.string.historico_previsao_do_periodo else R.string.historico_resumo_do_periodo
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = if (isPeriodoFuturo) PurpleFeriado else MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { showHelpDialog = true },
                        modifier = Modifier
                            .size(32.dp)
                            .padding(start = 4.dp)
                    ) {
                        Icon(
                            imageVector = IconesApp.Informacao,
                            contentDescription = stringResource(R.string.historico_ajuda),
                            tint = if (isPeriodoFuturo) PurpleFeriado.copy(alpha = 0.7f) else MaterialTheme.colorScheme.primary.copy(
                                alpha = 0.7f
                            ),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showConfigResumoDialog = true }) {
                        Icon(
                            imageVector = IconesApp.Ajustes,
                            contentDescription = stringResource(R.string.historico_personalizar_resumo)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = CircleShape,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                IconesApp.Calendario,
                                null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                stringResource(R.string.historico_total_de_dias, resumoPeriodo.totalDiasPeriodo),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (mostrarAlternador) {
                        Icon(
                            imageVector = if (isExpandido) IconesApp.Recolher else IconesApp.Expandir,
                            contentDescription = stringResource(
                                if (isExpandido) R.string.historico_recolher else R.string.historico_expandir
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // Colapsado: mostra saldo inicial + banco de horas
            AnimatedVisibility(
                visible = !isExpandido && !isPeriodoFuturo,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (ResumoPeriodoCardItem.SALDO_INICIAL in itensSaldo) {
                            SaldoCardInfo(
                                modifier = Modifier.weight(1f),
                                label = stringResource(R.string.historico_item_saldo_inicial),
                                valor = saldoInicialPeriodo,
                                icon = IconesApp.BancoHoras,
                                color = saldoColor(1),
                                indisponivel = saldoIndisponivel
                            )
                        }
                        if (ResumoPeriodoCardItem.BANCO_HORAS in itensSaldo) {
                            SaldoCardInfo(
                                modifier = Modifier.weight(1f),
                                label = stringResource(R.string.historico_item_banco_horas),
                                valor = saldoAcumuladoTotal,
                                icon = IconesApp.BancoHoras,
                                color = saldoColor(saldoAcumuladoTotal),
                                indisponivel = saldoIndisponivel
                            )
                        }
                    }
                }
            }

            // Expandido
            AnimatedVisibility(
                visible = isExpandido,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    if (showDragTip) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AlertaInlineCard(
                            tipo = TipoAlertaInline.INFO,
                            titulo = stringResource(R.string.historico_dica_titulo),
                            mensagem = stringResource(R.string.historico_dica_mensagem),
                            onDismiss = onDismissDragTip
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    val itensExpandido = itensVisiveisOrdenados.filterNot { item ->
                        isPeriodoFuturo && (item == ResumoPeriodoCardItem.SALDO_INICIAL || item == ResumoPeriodoCardItem.BANCO_HORAS)
                    }
                    ResumoPeriodoMasonryGrid(
                        itens = itensExpandido,
                        itensVisiveis = itensVisiveis,
                        ordemGlobalBase = ordemNormalizada,
                        onPersistOrder = { novaOrdemGlobal ->
                            onSaveItems(itensVisiveis, novaOrdemGlobal)
                        },
                        cardContent = { item, modifierCard ->
                            when (item) {
                                ResumoPeriodoCardItem.DIAS_UTEIS -> {
                                    ResumoPrincipalItemV2(
                                        label = stringResource(R.string.historico_item_dias_uteis),
                                        valor = "${resumoPeriodo.diasUteis}d",
                                        sublabel = resumoPeriodo.totalHorasUteisMinutos.minutosParaDuracaoCompacta(),
                                        icon = IconesApp.Calendario,
                                        iconColor = Info,
                                        modifier = modifierCard,
                                        onClick = onNavigateToGraficos
                                    )
                                }

                                ResumoPeriodoCardItem.TRABALHADO -> {
                                    ResumoPrincipalItemV2(
                                        label = stringResource(R.string.historico_item_trabalhado),
                                        valor = "${resumoPeriodo.diasTrabalhados}d",
                                        sublabel = resumoPeriodo.totalMinutosTrabalhados.minutosParaDuracaoCompacta(),
                                        icon = IconesApp.Salvar,
                                        iconColor = saldoColor(1),
                                        modifier = modifierCard,
                                        onClick = onNavigateToGraficos
                                    )
                                }

                                ResumoPeriodoCardItem.META -> {
                                    ProgressoMeta(
                                        progresso = resumoPeriodo.progressoMeta,
                                        percentualTexto = resumoPeriodo.porcentagemMeta,
                                        descricao = stringResource(R.string.historico_atingido),
                                        realizado = resumoPeriodo.totalMinutosTrabalhados.minutosParaDuracaoCompacta(),
                                        meta = resumoPeriodo.totalHorasUteisMinutos.minutosParaDuracaoCompacta(),
                                        tipoInicial = TipoProgresso.CIRCULAR,
                                        modifier = modifierCard
                                    )
                                }

                                ResumoPeriodoCardItem.SALDO -> {
                                    ResumoSecundarioItem(
                                        label = stringResource(R.string.historico_item_saldo),
                                        valor = resumoPeriodo.saldoPeriodoMinutos.toLong()
                                            .minutosParaSaldoFormatado(),
                                        icon = IconesApp.Conciliacao,
                                        color = saldoColor(resumoPeriodo.saldoPeriodoMinutos),
                                        modifier = modifierCard
                                    )
                                }

                                ResumoPeriodoCardItem.AUSENCIAS -> {
                                    ResumoSecundarioItem(
                                        label = stringResource(R.string.historico_item_ausencias),
                                        valor = resumoPeriodo.totalMinutosAusenciasTotal.minutosParaDuracaoCompacta(),
                                        icon = IconesApp.Saude,
                                        color = PurpleFeriado,
                                        modifier = modifierCard,
                                        onInfoClick = { showAusenciasDialog = true }
                                    )
                                }

                                ResumoPeriodoCardItem.DESCANSO -> {
                                    ResumoSecundarioItem(
                                        label = stringResource(R.string.historico_item_descanso),
                                        valor = "${resumoPeriodo.totalDiasDescanso}d",
                                        icon = IconesApp.Ferias,
                                        color = Teal,
                                        modifier = modifierCard,
                                        onInfoClick = { showDescansoDialog = true }
                                    )
                                }

                                ResumoPeriodoCardItem.TOLERANCIAS -> {
                                    ResumoSecundarioItem(
                                        label = stringResource(R.string.historico_item_tolerancias),
                                        valor = resumoPeriodo.totalMinutosTolerancia.minutosParaDuracaoCompacta(),
                                        icon = IconesApp.Historico,
                                        color = Amber,
                                        modifier = modifierCard
                                    )
                                }

                                ResumoPeriodoCardItem.SALDO_INICIAL -> {
                                    SaldoCardInfo(
                                        modifier = modifierCard,
                                        label = stringResource(R.string.historico_item_saldo_inicial),
                                        valor = saldoInicialPeriodo,
                                        icon = IconesApp.BancoHoras,
                                        color = saldoColor(1),
                                indisponivel = saldoIndisponivel
                                    )
                                }

                                ResumoPeriodoCardItem.BANCO_HORAS -> {
                                    SaldoCardInfo(
                                        modifier = modifierCard,
                                        label = stringResource(R.string.historico_item_banco_horas),
                                        valor = saldoAcumuladoTotal,
                                        icon = IconesApp.BancoHoras,
                                        color = saldoColor(saldoAcumuladoTotal),
                                indisponivel = saldoIndisponivel
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
