// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryResumoCabecalho.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.corDePendencia
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado

/**
 * Cabeçalho compacto e fixo do Histórico: mês de RH do dia à vista, com o intervalo `dd/MM a dd/MM`,
 * e três números (Trabalhado, Saldo, Pendências). Fica fora da rolagem; o toque abre os detalhes.
 *
 * Recebe só valores simples para pular a recomposição enquanto a lista rola dentro do mesmo mês.
 */
@Composable
internal fun HistoryResumoCabecalho(
    nomeMes: String,
    intervalo: String,
    previsao: Boolean,
    /** Falso enquanto o resumo do mês à vista não chegou: os números viram "—". */
    numerosEmDia: Boolean,
    trabalhadoMinutos: Int,
    saldoMinutos: Int,
    pendencias: Int,
    metaMinutos: Int,
    diasUteis: Int,
    totalDias: Int,
    onAbrirDetalhes: () -> Unit,
    modifier: Modifier = Modifier,
    /** Setas do cartão: saltam para o período anterior e o seguinte. */
    onPeriodoAnterior: () -> Unit = {},
    onPeriodoSeguinte: () -> Unit = {},
    /** O resumo do mês falhou ao carregar: no lugar dos números, a mensagem e "Tentar de novo". */
    erroResumo: Boolean = false,
    onTentarResumoDeNovo: () -> Unit = {}
) {
    val adaptive = LocalAdaptiveInfo.current
    val cores = MaterialTheme.colorScheme
    // Cartão neutro com borda (padrão da Home e das Configurações); o toque no corpo abre os detalhes.
    CartaoNeutro(
        onClick = onAbrirDetalhes,
        // O ThemedScaffold já dá o padding lateral da tela.
        modifier = modifier.padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nomeMes,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = cores.onSurface,
                        // Uma linha só: o cabeçalho tem a mesma altura em qualquer mês.
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (previsao) stringResource(R.string.historico_intervalo_previsao, intervalo) else intervalo,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = cores.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SetaDePeriodo(IconesApp.Anterior, stringResource(R.string.historico_periodo_anterior), onPeriodoAnterior)
                SetaDePeriodo(IconesApp.Avancar, stringResource(R.string.historico_periodo_seguinte), onPeriodoSeguinte)
            }
            Spacer(Modifier.height(10.dp))
            // Mês de RH ainda não começado: o saldo seria só a projeção da meta; mostra a meta prevista.
            val semValor = "—"
            val metricas = if (previsao) {
                listOf(
                    Triple(stringResource(R.string.historico_previsto), if (numerosEmDia) metaMinutos.minutosParaDuracaoCompacta() else semValor, cores.onSurface),
                    Triple(stringResource(R.string.historico_item_dias_uteis), if (numerosEmDia) diasUteis.toString() else semValor, cores.onSurface),
                    // Três números também na previsão: o cabeçalho não muda de altura entre os meses.
                    Triple(stringResource(R.string.historico_dias), if (numerosEmDia) totalDias.toString() else semValor, cores.onSurface)
                )
            } else {
                listOf(
                    Triple(stringResource(R.string.historico_item_trabalhado), if (numerosEmDia) trabalhadoMinutos.minutosParaDuracaoCompacta() else semValor, cores.onSurface),
                    Triple(
                        stringResource(R.string.historico_item_saldo),
                        if (numerosEmDia) saldoMinutos.minutosParaSaldoFormatado() else semValor,
                        if (numerosEmDia) saldoColor(saldoMinutos) else cores.onSurfaceVariant
                    ),
                    // Conta só saldo negativo e falta; divergências de integridade marcam o dia na grade.
                    Triple(
                        stringResource(R.string.historico_pendencias),
                        if (numerosEmDia) pendencias.toString() else semValor,
                        if (numerosEmDia && pendencias > 0) corDePendencia() else cores.onSurfaceVariant
                    )
                )
            }
            if (erroResumo) {
                HistoryResumoErro(onTentarDeNovo = onTentarResumoDeNovo, modifier = Modifier.padding(end = 12.dp))
                return@Column
            }
            // Lado a lado só quando os três valores cabem na largura com a fonte atual (a largura
            // necessária cresce com a escala da fonte); senão, uma linha por número.
            BoxWithConstraints(modifier = Modifier.padding(end = 12.dp)) {
                val ladoALado = !adaptive.isLargeFont &&
                    maxWidth >= LARGURA_METRICAS_LADO_A_LADO * LocalDensity.current.fontScale
                if (ladoALado) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        metricas.forEach { (rotulo, valor, cor) -> MetricaEmColuna(rotulo, valor, cor) }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        metricas.forEach { (rotulo, valor, cor) -> MetricaEmLinha(rotulo, valor, cor) }
                    }
                }
            }
        }
    }
}

/** Seta do cartão de resumo (alvo de 48dp), em cor neutra. */
@Composable
internal fun SetaDePeriodo(icone: ImageVector, descricao: String, onClick: () -> Unit, habilitado: Boolean = true) {
    IconButton(onClick = onClick, enabled = habilitado) {
        Icon(
            imageVector = icone,
            contentDescription = descricao,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (habilitado) 1f else 0.38f),
            modifier = Modifier.size(22.dp)
        )
    }
}

/** Falha ao carregar o resumo do mês de RH: mensagem e ação, no cabeçalho e na folha de detalhes. */
@Composable
internal fun HistoryResumoErro(onTentarDeNovo: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.historico_erro_resumo),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
        TextButton(onClick = onTentarDeNovo, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.historico_tentar_de_novo)) }
    }
}

/**
 * Largura (com fonte 1x) que "176h 00min", "-07h 00min" e "Pendências" ocupam lado a lado em
 * titleSmall, com folga; abaixo disso os números empilham.
 */
private val LARGURA_METRICAS_LADO_A_LADO = 256.dp

@Composable
private fun MetricaEmColuna(rotulo: String, valor: String, cor: Color) {
    Column {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.titleSmall.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = cor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MetricaEmLinha(rotulo: String, valor: String, cor: Color) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = cor,
            softWrap = false
        )
    }
}

/**
 * Folha com os detalhes do mês de RH (meta, tolerâncias, banco, preset do resumo): reaproveita o
 * [ResumoMes] expandido, sem o alternador de recolher.
 */
@Composable
internal fun HistoryResumoDetalhesFolha(
    uiState: HistoryUiState,
    onSaveItems: (Set<ResumoPeriodoCardItem>, List<ResumoPeriodoCardItem>) -> Unit,
    onNavigateToGraficos: () -> Unit,
    onDismissDragTip: () -> Unit,
    onFechar: () -> Unit,
    onTentarResumoDeNovo: () -> Unit = {}
) {
    val periodo = uiState.periodoResumoVisivel
    val rotulos = uiState.rotulosDoResumo(LocalContext.current.resources)
    ThemedModalBottomSheet(onDismissRequest = onFechar) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Text(
                    text = rotulos.nome,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = uiState.rotuloFolhaDetalhes(LocalContext.current.resources),
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.historico_pendencias_explicacao),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            // Resumo ainda de outro mês de RH (Ruling 10): nada de números sob o título do mês novo.
            if (!uiState.resumoEmDia && uiState.erroResumo) {
                HistoryResumoErro(
                    onTentarDeNovo = onTentarResumoDeNovo,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                )
                return@Column
            }
            if (!uiState.resumoEmDia) {
                Text(
                    text = stringResource(R.string.historico_atualizando_resumo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                )
                return@Column
            }
            if (uiState.saldoInicialIndisponivel) {
                Text(
                    text = stringResource(R.string.historico_aviso_saldo_inicial),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
            }
            ResumoMes(
                resumoPeriodo = uiState.resumoPeriodo,
                saldoInicialPeriodo = uiState.saldoInicialPeriodo,
                saldoAcumuladoTotal = uiState.saldoAcumuladoTotal,
                saldoIndisponivel = uiState.saldoInicialIndisponivel,
                isPeriodoFuturo = periodo.isFuturo,
                isExpandido = true,
                itensVisiveis = uiState.resumoPeriodoItensVisiveis,
                ordemItens = uiState.resumoPeriodoOrdemItens,
                showDragTip = uiState.showResumoDragTip,
                onToggle = {},
                onSaveItems = onSaveItems,
                onNavigateToGraficos = onNavigateToGraficos,
                onDismissDragTip = onDismissDragTip,
                mostrarAlternador = false
            )
        }
    }
}
