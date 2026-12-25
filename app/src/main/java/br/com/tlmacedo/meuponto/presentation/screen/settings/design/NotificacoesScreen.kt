package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

@Composable
fun NotificacoesScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDia: () -> Unit = {},
    initialSearchTarget: String? = null,
    modifier: Modifier = Modifier,
    viewModel: NotificacoesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val notificacoesSistemaHabilitadas =
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is NotificacoesEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.atualizarEstadoSistema()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val abrirConfiguracoesDeNotificacao = {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        )
    }
    val acoes = NotificacoesAcoes(
        onAlternarNotificacoes = viewModel::alternarNotificacoes,
        onAbrirConfiguracoesNotificacao = abrirConfiguracoesDeNotificacao,
        onAbrirAlarmeExato = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }
        },
        onAbrirNaoPerturbe = {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        },
        onAbrirNotificacoesDoDia = onNavigateToDia,
        onPermitirVerAgendadas = viewModel::atualizarPermitirVerAgendadas,
        onVibracao = viewModel::alternarVibracao,
        onSom = viewModel::alternarSom,
        onTocarIncessantemente = viewModel::atualizarTocarIncessantemente,
        onHoraComecaAtivo = viewModel::atualizarHoraComecaAtivo,
        onHoraComecaAntes = viewModel::atualizarHoraComecaAntes,
        onHoraComecaDepois = viewModel::atualizarHoraComecaDepois,
        onHoraIntervaloAtivo = viewModel::atualizarHoraIntervaloAtivo,
        onHoraIntervaloAntes = viewModel::atualizarHoraIntervaloAntes,
        onHoraIntervaloDepois = viewModel::atualizarHoraIntervaloDepois,
        onHoraRetornarAtivo = viewModel::atualizarHoraRetornarAtivo,
        onHoraRetornarAntes = viewModel::atualizarHoraRetornarAntes,
        onHoraRetornarDepois = viewModel::atualizarHoraRetornarDepois,
        onHoraSaidaAtivo = viewModel::atualizarHoraSaidaAtivo,
        onHoraSaidaAntes = viewModel::atualizarHoraSaidaAntes,
        onHoraSaidaDepois = viewModel::atualizarHoraSaidaDepois,
        onTurnoMaximoAtivo = viewModel::atualizarTurnoMaximoAtivo,
        onTurnoMaximoAntecedencia = viewModel::atualizarTurnoMaximoAntecedencia,
        onJornadaMaximaAtivo = viewModel::atualizarJornadaMaximaAtivo,
        onJornadaMaximaAntecedencia = viewModel::atualizarJornadaMaximaAntecedencia,
        onSaldoPositivo = viewModel::atualizarSaldoPositivoAtivo,
        onTomMensagens = viewModel::atualizarTomMensagens,
    )

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_notificacoes),
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { padding ->
        NotificacoesConteudo(
            uiState = uiState,
            sistemaHabilitado = notificacoesSistemaHabilitadas,
            alvoBusca = initialSearchTarget,
            alvoDestacado = highlightedTarget,
            acoes = acoes,
            modifier = Modifier.padding(padding),
        )
    }
}
