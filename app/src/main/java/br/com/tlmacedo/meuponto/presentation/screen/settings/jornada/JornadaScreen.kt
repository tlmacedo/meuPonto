package br.com.tlmacedo.meuponto.presentation.screen.settings.jornada

import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Tela de configurações de jornada (padrões globais).
 */
@Composable
fun JornadaScreen(
    onNavigateBack: () -> Unit,
    initialSearchTarget: String? = null,
    viewModel: JornadaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    LaunchedEffect(initialSearchTarget) {
        val index = when (initialSearchTarget) {
            // Os três campos ficam no mesmo cartão (item 1).
            SettingsSearchTargets.JORNADA_CARGA,
            SettingsSearchTargets.JORNADA_INTERVALO,
            SettingsSearchTargets.JORNADA_TOLERANCIA -> 1
            else -> null
        }
        index?.let { listState.animateScrollToItem(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is JornadaEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }
            }
        }
    }

    val topBarState = rememberEmpregoTopBarState()

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_configuracoes_de_jornada),
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        JornadaConteudo(
            uiState = uiState,
            highlightedTarget = highlightedTarget,
            listState = listState,
            onAction = viewModel::onAction,
            modifier = Modifier.padding(padding),
        )
    }
}

/** Conteúdo da tela, separado para as capturas Roborazzi (sem Hilt). */
@Composable
internal fun JornadaConteudo(
    uiState: JornadaUiState,
    highlightedTarget: String?,
    listState: LazyListState,
    onAction: (JornadaAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Text(
                text = stringResource(R.string.config_defina_os_valores_padrao_que_serao_sugeridos),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            // Um cartão neutro com os três padrões; cada campo abre o seletor de duração padrão e salva ao confirmar.
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CampoDuracaoComFaixa(
                        salvoMin = uiState.cargaHorariaMinutos,
                        maximoMin = 1440,
                        rotulo = stringResource(R.string.config_carga_horaria_diaria),
                        faixa = stringResource(R.string.config_de_0_a_24h),
                        maxHoras = 24,
                        destacado = highlightedTarget == SettingsSearchTargets.JORNADA_CARGA,
                        onSalvar = { onAction(JornadaAction.AlterarCargaHoraria(it)) },
                    )
                    CampoDuracaoComFaixa(
                        salvoMin = uiState.intervaloMinimoMinutos,
                        maximoMin = 240,
                        rotulo = stringResource(R.string.config_intervalo_minimo),
                        faixa = stringResource(R.string.config_de_0_a_240min_4h),
                        maxHoras = 4,
                        destacado = highlightedTarget == SettingsSearchTargets.JORNADA_INTERVALO,
                        onSalvar = { onAction(JornadaAction.AlterarIntervaloMinimo(it)) },
                    )
                    CampoDuracaoComFaixa(
                        salvoMin = uiState.toleranciaGeralMinutos,
                        maximoMin = 60,
                        rotulo = stringResource(R.string.config_tolerancia_geral),
                        faixa = stringResource(R.string.config_de_0_a_60min),
                        maxHoras = 1,
                        destacado = highlightedTarget == SettingsSearchTargets.JORNADA_TOLERANCIA,
                        onSalvar = { onAction(JornadaAction.AlterarToleranciaGeral(it)) },
                    )
                }
            }
        }

        item {
            // Dica em linha neutra. O texto é fiel ao código: a ViewModel grava só em PreferenciasRepository (DataStore local).
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                Icon(
                    imageVector = IconesApp.Informacao,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.config_dica),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.config_estas_configuracoes_sao_salvas_automaticamente_neste_aparelho),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Campo de duração com faixa em minutos. O seletor só limita horas (minutos vão de 00 a 59), então 24h59 ou 4h30
 * podem ser escolhidos. Sem ajuste silencioso (padrão de `CamposQueAbrem`): o valor fora da faixa NÃO é salvo,
 * continua visível no campo e a mensagem de erro explica a faixa; ao escolher um valor válido, salva.
 */
@Composable
private fun CampoDuracaoComFaixa(
    salvoMin: Int,
    maximoMin: Int,
    rotulo: String,
    faixa: String,
    maxHoras: Int,
    destacado: Boolean,
    onSalvar: (Int) -> Unit,
) {
    // Tentativa recusada (fora da faixa): só existe até o próximo valor válido.
    var recusado by rememberSaveable { mutableStateOf<Int?>(null) }
    CampoDuracao(
        minutos = (recusado ?: salvoMin).toLong(),
        onMinutosChange = { novo ->
            val minutos = novo.toInt()
            if (minutos in 0..maximoMin) {
                recusado = null
                onSalvar(minutos)
            } else {
                recusado = minutos
            }
        },
        rotulo = rotulo,
        ajuda = faixa,
        erro = recusado?.let { stringResource(R.string.config_valor_acima_do_maximo, faixa) },
        maxHoras = maxHoras,
        modifier = Modifier.searchTargetHighlight(destacado, MaterialTheme.colorScheme.primary),
    )
}
