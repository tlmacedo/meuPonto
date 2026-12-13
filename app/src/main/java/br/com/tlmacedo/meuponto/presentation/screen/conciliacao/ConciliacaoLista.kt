package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DiaParaConciliar
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.EmptyState
import br.com.tlmacedo.meuponto.presentation.components.LoadingIndicator
import br.com.tlmacedo.meuponto.presentation.components.MensagemCentralComAcao
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.theme.adaptiveCardSpacing
import br.com.tlmacedo.meuponto.presentation.theme.adaptiveScreenPadding

/** Visão da lista: navegação de mês no topo e, abaixo, carregando, erro, vazio ou os dias do mês. */
@Composable
internal fun ConciliacaoLista(
    state: ConciliacaoUiState,
    onAction: (ConciliacaoAction) -> Unit,
    onReprocessar: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(adaptiveCardSpacing())) {
        NavegacaoMes(state, onAction)
        // Visível também com a lista vazia/erro: reprocessar é justamente para dias que a regra nova alterou.
        OutlinedButton(onClick = onReprocessar, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Reprocessar período")
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.carregandoLista -> LoadingIndicator()
                state.erroLista != null -> MensagemCentralComAcao(
                    texto = state.erroLista,
                    acao = "Tentar de novo",
                    onAcao = { onAction(ConciliacaoAction.Recarregar) },
                    horizontal = adaptiveScreenPadding()
                )
                state.listaVazia -> EmptyState(
                    title = "Nada para conciliar",
                    message = "Nenhum dia com retido ou divergência neste mês",
                    icon = Icons.Outlined.CompareArrows
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(adaptiveCardSpacing())
                ) {
                    items(state.dias, key = { it.data.toEpochDay() }) { dia ->
                        CartaoDia(dia = dia, onAbrir = { onAction(ConciliacaoAction.AbrirDia(dia.data)) })
                    }
                }
            }
        }
        // Erro de ação da própria lista (ex.: dia futuro): sem isto o toque pareceria não fazer nada.
        state.mensagemErro?.let { erro ->
            AlertaInlineCard(
                tipo = TipoAlertaInline.BLOQUEANTE,
                mensagem = erro,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            TextButton(
                onClick = { onAction(ConciliacaoAction.LimparErro) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Dispensar aviso") }
        }
    }
}

@Composable
private fun NavegacaoMes(state: ConciliacaoUiState, onAction: (ConciliacaoAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { onAction(ConciliacaoAction.MesAnterior) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mês anterior")
        }
        Text(
            text = tituloMes(state.mes),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = { onAction(ConciliacaoAction.MesProximo) },
            enabled = state.podeAvancarMes
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Próximo mês")
        }
    }
}

/** Um dia da lista: data, retido pendente e, havendo extrato, app × oficial × diferença (uma linha cada). */
@Composable
private fun CartaoDia(dia: DiaParaConciliar, onAbrir: () -> Unit) {
    Card(onClick = onAbrir, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = tituloDia(dia.data),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (dia.retidoPendenteMin > 0) {
                Text(
                    text = "Retido pendente ${textoDuracao(dia.retidoPendenteMin)}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (dia.oficialMin != null && dia.diferencaMin != null) {
                LinhaValor("App", textoDuracao(dia.appMin))
                LinhaValor("Oficial", textoDuracao(dia.oficialMin))
                LinhaValor("Diferença", textoSaldo(dia.diferencaMin), destaque = true)
            } else if (dia.temExtrato.not()) {
                Text(
                    text = "Extrato oficial ainda não informado",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (dia.temMovimentos) {
                Text(
                    text = "Já há conciliação aplicada neste dia",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
