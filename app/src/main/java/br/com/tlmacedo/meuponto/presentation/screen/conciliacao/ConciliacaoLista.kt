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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DiaParaConciliar
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.screen.pendencias.PendenciasMes
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.components.EmptyState
import br.com.tlmacedo.meuponto.presentation.components.LoadingIndicator
import br.com.tlmacedo.meuponto.presentation.components.MensagemCentralComAcao
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.theme.adaptiveCardSpacing
import br.com.tlmacedo.meuponto.presentation.theme.adaptiveScreenPadding
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/** Visão da lista: navegação de mês no topo e, abaixo, carregando, erro, vazio ou os dias do mês. */
@Composable
internal fun ConciliacaoLista(
    state: ConciliacaoUiState,
    onAction: (ConciliacaoAction) -> Unit,
    onReprocessar: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(adaptiveCardSpacing())) {
        // Navegação de mês no padrão da Home (mesma linha da tela de Pendências); sem avançar para o futuro.
        PendenciasMes(
            mesReferencia = state.mes,
            onMesAlterado = { delta ->
                onAction(if (delta < 0) ConciliacaoAction.MesAnterior else ConciliacaoAction.MesProximo)
            },
            podeAvancar = state.podeAvancarMes
        )
        // Visível também com a lista vazia/erro: reprocessar é justamente para dias que a regra nova alterou.
        BotaoSecundario(
            texto = stringResource(R.string.conc_reprocessar_periodo),
            onClick = onReprocessar,
            icone = IconesApp.Historico,
            modifier = Modifier.fillMaxWidth()
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.carregandoLista -> LoadingIndicator()
                state.erroLista != null -> MensagemCentralComAcao(
                    texto = state.erroLista,
                    acao = stringResource(R.string.conc_tentar_de_novo),
                    onAcao = { onAction(ConciliacaoAction.Recarregar) },
                    horizontal = adaptiveScreenPadding()
                )
                state.listaVazia -> EmptyState(
                    title = stringResource(R.string.conc_nada_para_conciliar),
                    message = stringResource(R.string.conc_nada_para_conciliar_msg),
                    icon = IconesApp.Conciliacao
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
            BotaoTexto(texto = stringResource(R.string.conc_dispensar_aviso), onClick = { onAction(ConciliacaoAction.LimparErro) })
        }
    }
}

/**
 * Um dia da lista, em cartão neutro: dia grande e dia da semana à esquerda, "Retido pendente" ao centro e a seta
 * à direita; abaixo, App × Oficial × Diferença (uma linha cada, diferença na cor de saldo) e os avisos em pílula.
 */
@Composable
private fun CartaoDia(dia: DiaParaConciliar, onAbrir: () -> Unit) {
    CartaoNeutro(
        onClick = onAbrir,
        // Rótulo único para leitor de tela: o cartão mostra só "15 / QUI", sem mês nem ano.
        modifier = Modifier.heightIn(min = 48.dp).semantics(mergeDescendants = true) {
            contentDescription = tituloDia(dia.data)
        }
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = dia.data.dayOfMonth.toString().padStart(2, '0'),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = diaSemanaAbreviado(dia.data),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (dia.retidoPendenteMin > 0) {
                    Text(
                        text = stringResource(R.string.conc_retido_pendente_valor, textoDuracao(dia.retidoPendenteMin)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Icon(
                    imageVector = IconesApp.Avancar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (dia.oficialMin != null && dia.diferencaMin != null) {
                LinhaValor(stringResource(R.string.conc_app), textoDuracao(dia.appMin))
                LinhaValor(stringResource(R.string.conc_oficial), textoDuracao(dia.oficialMin))
                LinhaValor(stringResource(R.string.conc_diferenca), textoSaldo(dia.diferencaMin), corValor = saldoColor(dia.diferencaMin))
            } else if (dia.temExtrato.not()) {
                EtiquetaAviso(stringResource(R.string.conc_extrato_nao_informado))
            }
            if (dia.temMovimentos) {
                EtiquetaAviso(stringResource(R.string.conc_ja_conciliado))
            }
        }
    }
}
