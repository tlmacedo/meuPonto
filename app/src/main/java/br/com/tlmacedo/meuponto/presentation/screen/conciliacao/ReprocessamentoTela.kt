package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ClasseReprocessamento
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DiaReprocessado
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.components.EmptyState
import br.com.tlmacedo.meuponto.presentation.components.LoadingIndicator
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import br.com.tlmacedo.meuponto.presentation.theme.adaptiveCardSpacing
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import java.time.LocalDate
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

/**
 * Prévia de reprocessamento (spec 7.7), aberta pela lista da conciliação. Somente leitura: escolhe o período,
 * mostra os dias em que o já decidido difere do retido atual e [onAbrirDia] leva cada um ao fluxo de conciliação
 * existente (prévia + aplicar), onde a confirmação acontece. Não há baixa automática.
 */
@Composable
internal fun ReprocessamentoTela(
    onAbrirDia: (LocalDate) -> Unit,
    onVoltar: () -> Unit,
    empregoNome: String? = null,
    empregoLogo: String? = null,
    viewModel: ReprocessamentoViewModel = hiltViewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(onBack = onVoltar)
    // O resultado de uma visita anterior pode estar velho (o dia pode ter sido conciliado nesse meio tempo).
    LaunchedEffect(Unit) { viewModel.onAction(ReprocessamentoAction.AoEntrar) }
    ReprocessamentoConteudo(estado, viewModel::onAction, onAbrirDia, onVoltar, empregoNome, empregoLogo)
}

/** Conteúdo sem ViewModel (recebe estado e ações), usado também pelas capturas e testes de Compose. */
@Composable
internal fun ReprocessamentoConteudo(
    estado: ReprocessamentoUiState,
    onAction: (ReprocessamentoAction) -> Unit,
    onAbrirDia: (LocalDate) -> Unit,
    onVoltar: () -> Unit,
    empregoNome: String? = null,
    empregoLogo: String? = null
) {
    TelaAdaptativa(
        tipo = TipoConteudo.Lista,
        topBar = {
            // Mesmo cabeçalho da Conciliação: título + empresa em caixa alta (nome vem da tela da conciliação).
            MeuPontoTopBar(
                title = stringResource(R.string.conc_reprocessar_periodo),
                subtitle = empregoNome?.uppercase(),
                logo = empregoLogo,
                showBackButton = true,
                onBackClick = onVoltar
            )
        }
    ) {
        // Uma lista só: com fonte 2.0× o cabeçalho (período + botão) ocupa a tela e precisa rolar junto com o resultado.
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(adaptiveCardSpacing())
        ) {
            item {
                AlertaInlineCard(
                    tipo = TipoAlertaInline.INFO,
                    mensagem = stringResource(R.string.conc_reproc_consulta)
                )
            }
            item {
                CampoData(
                    data = estado.de, onDataChange = { onAction(ReprocessamentoAction.AlterarDe(it)) },
                    rotulo = stringResource(R.string.conc_reproc_de), modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                CampoData(
                    data = estado.ate, onDataChange = { onAction(ReprocessamentoAction.AlterarAte(it)) },
                    rotulo = stringResource(R.string.conc_reproc_ate), modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                BotaoPrincipal(
                    texto = stringResource(R.string.conc_reproc_ver_dias),
                    onClick = { onAction(ReprocessamentoAction.Calcular) },
                    enabled = !estado.carregando && !estado.periodoInvalido,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (estado.periodoInvalido) {
                item {
                    Text(
                        text = stringResource(R.string.conc_reproc_fim_antes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            when {
                estado.carregando -> item { LoadingIndicator(Modifier.heightIn(min = ALTURA_ESTADO).anunciar()) }
                estado.erro != null -> {
                    item { AlertaInlineCard(tipo = TipoAlertaInline.BLOQUEANTE, mensagem = estado.erro, modifier = Modifier.anunciar()) }
                    item {
                        BotaoSecundario(
                            texto = stringResource(R.string.conc_tentar_de_novo),
                            onClick = { onAction(ReprocessamentoAction.Calcular) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                estado.nadaAReprocessar -> item {
                    EmptyState(
                        title = stringResource(R.string.conc_reproc_nada_titulo),
                        // Só afirma o que o cálculo garante: dias SEM decisão PAGO/RESTITUIDO não são comparados.
                        message = stringResource(R.string.conc_reproc_nada_msg),
                        icon = IconesApp.Conciliacao,
                        modifier = Modifier.heightIn(min = ALTURA_ESTADO).anunciar()
                    )
                }
                estado.calculado -> {
                    item {
                        Text(
                            text = textoContagem(estado.dias.size),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.anunciar()
                        )
                    }
                    items(estado.dias, key = { it.data.toEpochDay() }) { dia ->
                        CartaoReprocessado(dia = dia, onAbrir = { onAbrirDia(dia.data) })
                    }
                }
            }
        }
    }
}

private val ALTURA_ESTADO = 240.dp

/** Só o item de status (carregando, erro, vazio, contagem) é anunciado; a lista inteira não é região viva. */
private fun Modifier.anunciar(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }

@Composable
private fun textoContagem(n: Int) = pluralStringResource(R.plurals.conc_reproc_contagem, formaPlural(n), n)

/**
 * Um dia afetado: já decidido × retido atual e a diferença; tocar abre o dia no fluxo de conciliação.
 * Classe certa (a regra vigente retém menos do que o usuário decidiu) ganha destaque de atenção, com ícone e
 * texto (não só cor); a incerta (retido maior que o decidido) fica neutra, pois pode ser decisão incompleta.
 */
@Composable
private fun CartaoReprocessado(dia: DiaReprocessado, onAbrir: () -> Unit) {
    val certa = dia.classe == ClasseReprocessamento.RETIDO_MENOR_QUE_DECIDIDO
    val cores = MaterialTheme.appColors
    val conteudo: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = tituloDia(dia.data), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LinhaValor(stringResource(R.string.conc_reproc_ja_decidido), textoDuracao(dia.decididoMin))
            LinhaValor(stringResource(R.string.conc_reproc_retido_atual), textoDuracao(dia.retidoAtualMin))
            LinhaValor(stringResource(R.string.conc_diferenca), textoSaldo(dia.diferencaMin), corValor = if (certa) Color.Unspecified else saldoColor(dia.diferencaMin))
            if (certa) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(IconesApp.Alerta, contentDescription = null, tint = cores.warningAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.conc_reproc_retem_menos),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.conc_reproc_retido_maior),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = stringResource(R.string.conc_reproc_toque),
                style = MaterialTheme.typography.bodySmall,
                color = if (certa) cores.onWarningContainerVariant else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    // A classe "certa" mantém o cartão em cor de aviso (atenção); a incerta usa o cartão neutro padrão.
    if (certa) {
        Card(
            onClick = onAbrir,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = CardDefaults.cardColors(containerColor = cores.warningContainer, contentColor = cores.onWarningContainer),
            content = { conteudo() }
        )
    } else {
        CartaoNeutro(onClick = onAbrir, modifier = Modifier.heightIn(min = 48.dp)) {
            Column(modifier = Modifier.weight(1f)) { conteudo() }
        }
    }
}
