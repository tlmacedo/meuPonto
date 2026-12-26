// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/form/AusenciaFormScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiEvent
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import kotlinx.coroutines.flow.collectLatest

/**
 * Tela de formulário para criar/editar ausência.
 *
 * No padrão visual do app (C-80): um cartão por assunto (tipo, período, declaração, ciclo de férias, motivo e
 * comprovante) com os campos padrão, e a barra de salvar/criar da C-92. As peças ficam em `AusenciaFormSecoes`,
 * `AusenciaFormCiclo`, `AusenciaFormAnexo` e `AusenciaFormDialogos`.
 *
 * @author Thiago
 * @since 4.0.0
 * @updated 7.0.0 - Modernização visual + toggle "completar carga horária"
 * @updated 8.0.0 - Campos padrão (C-87), período em um campo só e cartões por assunto (C-80)
 */
@Composable
fun AusenciaFormScreen(
    onVoltar: () -> Unit,
    onSalvo: () -> Unit,
    viewModel: AusenciaFormViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.onAction(AusenciaFormAction.OnCameraCaptureResult(success))
    }

    val galeriaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.onAction(AusenciaFormAction.SelecionarImagem(it.toString(), null))
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is AusenciaFormUiEvent.Voltar -> onVoltar()
                is AusenciaFormUiEvent.SalvoComSucesso -> onSalvo()
                is AusenciaFormUiEvent.MostrarMensagem -> snackbarHostState.showSnackbar(event.mensagem)
                is AusenciaFormUiEvent.MostrarErro -> snackbarHostState.showSnackbar(event.mensagem)
                is AusenciaFormUiEvent.AbrirCamera -> cameraLauncher.launch(event.uri)
                is AusenciaFormUiEvent.AbrirGaleria -> galeriaLauncher.launch("image/*")
            }
        }
    }

    // Sair com alterações não salvas (só na edição): o voltar do topo e o do sistema passam pelo mesmo aviso.
    var pedindoSaida by remember { mutableStateOf(false) }
    BackHandler(enabled = uiState.totalAlteracoes > 0) { pedindoSaida = true }
    if (pedindoSaida) AvisoSairAusencia(uiState, viewModel::onAction) { pedindoSaida = false }

    AusenciaFormContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
        onVoltarTopo = {
            if (uiState.totalAlteracoes > 0) pedindoSaida = true else viewModel.onAction(AusenciaFormAction.Cancelar)
        },
        resumoDoCiclo = { ResumoDoCicloDeFerias(uiState, viewModel) },
    )
}

/**
 * Conteúdo da tela, sem ViewModel: recebe o estado e despacha ações. É o que as capturas de tela (Roborazzi)
 * exercitam. [resumoDoCiclo] é o resumo em tempo real das férias, que depende de casos de uso do ViewModel.
 */
@Composable
internal fun AusenciaFormContent(
    uiState: AusenciaFormUiState,
    snackbarHostState: SnackbarHostState,
    onAction: (AusenciaFormAction) -> Unit,
    onVoltarTopo: () -> Unit,
    resumoDoCiclo: @Composable () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = uiState.tituloTela(LocalContext.current.resources),
                subtitle = uiState.empregoApelido?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onVoltarTopo
            )
        },
        bottomBar = { if (!uiState.isLoading) BarraDaAusencia(uiState, onAction) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CartaoTipo(uiState, onAction)
                resumoDoCiclo()
                if (uiState.usaPeriodo) CartaoPeriodo(uiState, onAction)
                if (uiState.usaIntervaloHoras) CartaoDeclaracao(uiState, onAction)
                if (uiState.tipo == TipoAusencia.Ferias) CartaoCicloFerias(uiState, onAction)
                CartaoObservacaoEComprovante(uiState, onAction)
                uiState.erro?.let { AlertaInlineCard(tipo = TipoAlertaInline.BLOQUEANTE, mensagem = it) }
            }
        }
    }

    DialogosDaAusencia(uiState, onAction)
}
