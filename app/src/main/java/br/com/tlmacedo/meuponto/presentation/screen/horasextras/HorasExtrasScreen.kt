package br.com.tlmacedo.meuponto.presentation.screen.horasextras

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.entradaEscalonada
import br.com.tlmacedo.meuponto.presentation.screen.history.HistoryResumoSeletor
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import br.com.tlmacedo.meuponto.presentation.theme.adaptiveCardSpacing
import kotlinx.coroutines.launch

@Composable
fun HorasExtrasScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: HorasExtrasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is HorasExtrasEvent.MostrarMensagem ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(evento.mensagem) }
            }
        }
    }

    HorasExtrasContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onAction = viewModel::onAction
    )
}

/** Conteúdo da tela sem ViewModel: o que as capturas de tela e a [HorasExtrasScreen] desenham. */
@Composable
internal fun HorasExtrasContent(
    uiState: HorasExtrasUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onAction: (HorasExtrasAction) -> Unit
) {
    val temPeriodo = uiState.dataInicio != null && uiState.dataFim != null
    val espaco = adaptiveCardSpacing()

    TelaAdaptativa(
        tipo = TipoConteudo.Lista,
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.horasextras_titulo),
                subtitle = uiState.empregoNome?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) {
        // Tudo numa lista só: com fonte 2.0× o topo é alto e precisa rolar junto com os dias.
        LazyColumn(verticalArrangement = Arrangement.spacedBy(espaco)) {
            // Atalhos de período: só mostra o segundo botão quando o emprego tem ciclo do banco.
            item {
                HistoryResumoSeletor(
                    modoCiclo = uiState.periodoSelecionado == PeriodoHorasExtras.CICLO_BANCO,
                    // Com datas editadas (PERSONALIZADO) o atalho "Mês RH" precisa continuar à mão, mesmo sem ciclo.
                    visivel = uiState.cicloBancoDisponivel || uiState.periodoSelecionado == PeriodoHorasExtras.PERSONALIZADO,
                    semSelecao = uiState.periodoSelecionado == PeriodoHorasExtras.PERSONALIZADO,
                    mostrarCiclo = uiState.cicloBancoDisponivel,
                    onSelecionar = { ciclo ->
                        onAction(
                            HorasExtrasAction.SelecionarPeriodo(
                                if (ciclo) PeriodoHorasExtras.CICLO_BANCO else PeriodoHorasExtras.MES_RH
                            )
                        )
                    }
                )
            }

            item {
                val context = LocalContext.current
                HorasExtrasResumo(
                    titulo = tituloDoPeriodo(context, uiState.periodoSelecionado, uiState.dataInicio),
                    intervalo = intervaloDoPeriodo(context, uiState.periodoSelecionado, uiState.dataInicio, uiState.dataFim),
                    dias = uiState.dias.size,
                    totalMinutos = uiState.dias.sumOf { it.saldoMinutos },
                    podeVoltar = temPeriodo,
                    podeAvancar = uiState.podeAvancar,
                    onAnterior = { onAction(HorasExtrasAction.PeriodoAnterior) },
                    onProximo = { onAction(HorasExtrasAction.PeriodoProximo) }
                )
            }

            item { CamposDePeriodo(uiState, onAction) }

            when {
                !temPeriodo -> item {
                    Text(
                        text = stringResource(R.string.horasextras_selecione_para_gerar),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                uiState.isLoading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.dias.isEmpty() -> item {
                    Text(
                        text = stringResource(R.string.horasextras_nenhum_dia),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                else -> items(uiState.dias.size, key = { uiState.dias[it].data.toString() }) { indice ->
                    HorasExtrasLinhaDia(
                        dia = uiState.dias[indice],
                        modifier = Modifier.entradaEscalonada(indice)
                    )
                }
            }
        }
    }
}

/**
 * Campos De/Até no padrão da família ([CampoData], com o calendário padrão). Lado a lado em fonte normal;
 * empilhados com fonte grande, para a data não quebrar em 360dp com fonte 2.0×.
 */
@Composable
private fun CamposDePeriodo(uiState: HorasExtrasUiState, onAction: (HorasExtrasAction) -> Unit) {
    val de: @Composable (Modifier) -> Unit = { mod ->
        CampoData(
            data = uiState.dataInicio,
            onDataChange = { onAction(HorasExtrasAction.AlterarDataInicio(it)) },
            rotulo = stringResource(R.string.horasextras_de),
            modifier = mod
        )
    }
    val ate: @Composable (Modifier) -> Unit = { mod ->
        CampoData(
            data = uiState.dataFim,
            onDataChange = { onAction(HorasExtrasAction.AlterarDataFim(it)) },
            rotulo = stringResource(R.string.horasextras_ate),
            modifier = mod
        )
    }
    if (LocalAdaptiveInfo.current.isLargeFont) {
        Column(verticalArrangement = Arrangement.spacedBy(adaptiveCardSpacing())) {
            de(Modifier.fillMaxWidth())
            ate(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(adaptiveCardSpacing())
        ) {
            de(Modifier.weight(1f))
            ate(Modifier.weight(1f))
        }
    }
}
