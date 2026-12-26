// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciasScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import java.time.LocalDate
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendenciasScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToDia: (LocalDate) -> Unit = {},
    viewModel: PendenciasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val topBarState = rememberEmpregoTopBarState()

    LaunchedEffect(uiState.mensagemErro) {
        uiState.mensagemErro?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onEvent(PendenciasEvent.LimparErro)
        }
    }

    val rotuloDesfazer = stringResource(R.string.pend_desfazer)
    LaunchedEffect(uiState.mensagemSucesso) {
        uiState.mensagemSucesso?.let {
            val desfazer = snackbarHostState.mostrarComDesfazer(it, uiState.ultimoLote != null, rotuloDesfazer)
            viewModel.onEvent(PendenciasEvent.LimparSucesso)
            if (desfazer) viewModel.onEvent(PendenciasEvent.DesfazerLote)
        }
    }

    PendenciasContent(
        uiState = uiState,
        subtitulo = topBarState.subtitle,
        logo = topBarState.logo,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onNavigateToDia = onNavigateToDia,
        onEvent = viewModel::onEvent
    )

    PendenciasLoteHost(uiState, viewModel::onEvent)
    uiState.dialogoJustificativa?.let { dialogo ->
        JustificativaBottomSheet(
            dialogo = dialogo,
            isSalvando = uiState.isSalvandoJustificativa,
            onDismiss = { viewModel.onEvent(PendenciasEvent.FecharDialogoJustificativa) },
            onTextoAlterado = { viewModel.onEvent(PendenciasEvent.AlterarTextoJustificativa(it)) },
            onSugestaoSelecionada = { viewModel.onEvent(PendenciasEvent.SelecionarSugestao(it)) },
            onConfirmar = {
                viewModel.onEvent(
                    PendenciasEvent.ConfirmarJustificativa(
                        data = dialogo.pendencia.data,
                        justificativa = dialogo.textoAtual
                    )
                )
            }
        )
    }
}

/** Conteúdo sem Hilt nem ViewModel (também usado nas capturas de tela). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PendenciasContent(
    uiState: PendenciasUiState,
    subtitulo: String?,
    logo: String?,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onNavigateToDia: (LocalDate) -> Unit,
    onEvent: (PendenciasEvent) -> Unit,
    diasExpandidosInicial: Set<LocalDate> = emptySet()
) {
    // Estado de abertura fora do "carregando": justificar/trocar de mês recarrega a lista e não pode fechar tudo.
    var secoesAbertas by rememberSaveable { mutableStateOf(SECOES_ABERTAS_INICIAIS) }
    var diasAbertos by rememberSaveable { mutableStateOf(diasExpandidosInicial.map { it.toString() }.toSet()) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val paddingTela = LocalAdaptiveInfo.current.screenHorizontalPadding

    ThemedScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.pend_titulo),
                subtitle = subtitulo,
                logo = logo,
                showBackButton = true,
                onBackClick = onNavigateBack,
                scrollBehavior = scrollBehavior
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = paddingTela, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PendenciasMes(
                mesReferencia = uiState.mesReferencia,
                onMesAlterado = { onEvent(PendenciasEvent.AlterarMes(it)) }
            )

            uiState.saude?.let { PendenciasSaudeCard(saude = it) }

            when {
                uiState.isLoading -> PendenciasLoading()
                !uiState.temPendencias && uiState.resultado != null -> PendenciasVazia()
                else -> {
                    PendenciasSecoesCard(
                        secoes = uiState.secoes,
                        secoesAbertas = secoesAbertas.mapNotNull { n -> SecaoPendencias.entries.firstOrNull { it.name == n } }.toSet(),
                        diasAbertos = diasAbertos.map(LocalDate::parse).toSet(),
                        onAlternarSecao = { secoesAbertas = secoesAbertas.alternar(it.name) },
                        onAlternarDia = { diasAbertos = diasAbertos.alternar(it.toString()) },
                        onDiaClick = onNavigateToDia,
                        onJustificar = { onEvent(PendenciasEvent.AbrirDialogoJustificativa(it)) }
                    )
                    PendenciasLoteAcoes(uiState.temDiaParaLote) { onEvent(PendenciasEvent.AbrirLote) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PendenciasLoading() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.pend_verificando),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PendenciasVazia() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = IconesApp.UsarItem,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = stringResource(R.string.pend_tudo_em_ordem),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.pend_nenhuma),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
