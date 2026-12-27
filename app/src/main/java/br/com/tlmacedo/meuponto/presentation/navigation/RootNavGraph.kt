package br.com.tlmacedo.meuponto.presentation.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.bloqueio.AvisosDePrivacidade
import br.com.tlmacedo.meuponto.presentation.components.rememberAnimacoesDesligadas
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.screen.onboarding.OnboardingScreen
import br.com.tlmacedo.meuponto.presentation.screen.settings.design.DialogoAvisoExclusao
import br.com.tlmacedo.meuponto.presentation.startup.AppUpdateAlertUiState
import br.com.tlmacedo.meuponto.presentation.startup.AppUpdateViewModel
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.abrirPlayStore
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.util.pluralizar
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun RootNavGraph(
    viewModel: MainViewModel = hiltViewModel(),
    /** C-100: com o app bloqueado o grafo segue composto, mas nenhum diálogo da raiz abre. */
    aberto: Boolean = true,
    /** Há um diálogo da Activity na tela: o aviso das chaves antigas, último da fila, espera. */
    dialogoDaActivityAberto: Boolean = false
) {
    val navController = rememberNavController()
    val isPrimeiraExecucao by viewModel.isPrimeiraExecucao.collectAsState()
    val alertaUpdateChamados by viewModel.alertaUpdateChamados.collectAsState()
    val erroImportacaoRespostaExterna by viewModel.erroImportacaoRespostaExterna.collectAsState()

    val avisoExclusao by viewModel.avisoExclusao.collectAsState()
    val avisoBloqueioDesligado by viewModel.avisoBloqueioDesligadoPendente.collectAsState()
    val avisoChavesAntigas by viewModel.avisoChavesAntigasPendente.collectAsState()

    // Conta excluída = app zerado: volta ao primeiro uso, esteja a pessoa em que tela estiver.
    LaunchedEffect(Unit) {
        viewModel.idaAoInicioAposExclusao.filter { it }.collect {
            // Espera o NavHost montar o grafo antes de navegar.
            navController.currentBackStackEntryFlow.first()
            navController.navigate(MeuPontoDestinations.ONBOARDING) {
                popUpTo(0) { inclusive = true }
            }
            viewModel.onIdaAoInicioConsumida()
        }
    }

    val appUpdateViewModel: AppUpdateViewModel = hiltViewModel()
    val updateAlert by appUpdateViewModel.updateAlert.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        appUpdateViewModel.verificarAtualizacaoAgora()
    }

    LaunchedEffect(Unit) {
        viewModel.widgetRegistrarPonto.collect {
            // O evento pode estar na fila desde antes de o NavHost montar o grafo.
            navController.currentBackStackEntryFlow.first()
            // Na primeira execução ainda não há o que registrar: não passa por cima do onboarding.
            if (navController.currentDestination?.route == MeuPontoDestinations.ONBOARDING) return@collect
            navController.navigate(MeuPontoDestinations.HOME_BASE) {
                popUpTo(MeuPontoDestinations.HOME_BASE) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.widgetEditarAusencia.collect { ausenciaId ->
            navController.currentBackStackEntryFlow.first()
            /*
             * O widget de contador de férias abre diretamente a edição da ausência
             * elegível, mantendo o comportamento do card da Home.
             */
            navController.navigate(MeuPontoDestinations.editarAusencia(ausenciaId)) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.respostaChamadoExterna.collect { resposta ->
            if (resposta != null) {
                navController.currentBackStackEntryFlow.first()
                navController.navigate(
                    MeuPontoDestinations.chamadoDetail(
                        chamadoId = resposta.chamadoId,
                        respostaUri = resposta.uri
                    )
                ) {
                    launchSingleTop = true
                }
                viewModel.onRespostaChamadoExternaConsumida()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.temImportacaoPendente.filter { it }.first()
        navController.currentBackStackEntryFlow.first()
        navController.navigate(MeuPontoDestinations.IMPORTAR_PONTO_FACIL) {
            launchSingleTop = true
        }
    }

    val animacoesDesligadas = rememberAnimacoesDesligadas()

    ScaffoldNavegacaoPrincipal(navController) {
    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = if (isPrimeiraExecucao) MeuPontoDestinations.ONBOARDING else MeuPontoDestinations.HOME_BASE,
            enterTransition = {
                val perfil = RegrasTransicao.paraFrente(initialState.destination.route, targetState.destination.route)
                Transicoes.entrar(perfil, animacoesDesligadas)
            },
            exitTransition = {
                val perfil = RegrasTransicao.paraFrente(initialState.destination.route, targetState.destination.route)
                Transicoes.sair(perfil, animacoesDesligadas)
            },
            popEnterTransition = {
                val perfil = RegrasTransicao.aoVoltar(initialState.destination.route, targetState.destination.route)
                Transicoes.entrarAoVoltar(perfil, animacoesDesligadas)
            },
            popExitTransition = {
                val perfil = RegrasTransicao.aoVoltar(initialState.destination.route, targetState.destination.route)
                Transicoes.sairAoVoltar(perfil, animacoesDesligadas)
            }
        ) {
            composable(MeuPontoDestinations.ONBOARDING) {
                OnboardingScreen(
                    onFinish = {
                        navController.navigate(MeuPontoDestinations.HOME_BASE) {
                            popUpTo(MeuPontoDestinations.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            meuPontoNavGraph(
                navController = navController,
                sharedTransitionScope = this@SharedTransitionLayout
            )
        }
    }
    }

    if (aberto) {
        AvisosDePrivacidade(
            bloqueioDesligado = avisoBloqueioDesligado,
            chavesAntigas = avisoChavesAntigas,
            outroDialogoAberto = dialogoDaActivityAberto || avisoExclusao != null ||
                alertaUpdateChamados != null || updateAlert != null || erroImportacaoRespostaExterna != null,
            onEntendi = viewModel::confirmarAvisoBloqueioDesligado,
            onAbrirPrivacidade = {
                viewModel.marcarAvisoChavesAntigasVisto()
                navController.navigate(MeuPontoDestinations.privacidade()) { launchSingleTop = true }
            },
            onAgoraNao = viewModel::marcarAvisoChavesAntigasVisto
        )

        avisoExclusao?.let { aviso ->
            DialogoAvisoExclusao(aviso = aviso, onEntendi = viewModel::confirmarAvisoExclusao)
        }

        alertaUpdateChamados?.let { alerta ->
            ChamadosIntegradosNaVersaoDialog(
                versionName = alerta.versionName,
                chamados = alerta.chamados.map { chamado ->
                    ChamadoIntegradoDialogItem(
                        id = chamado.id,
                        identificador = chamado.identificador,
                        titulo = chamado.titulo
                    )
                },
                onDismiss = viewModel::confirmarAlertaUpdateChamados,
                onOpenChamado = { chamadoId ->
                    viewModel.confirmarAlertaUpdateChamados()
                    navController.navigate(MeuPontoDestinations.chamadoDetail(chamadoId = chamadoId)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        updateAlert?.let { alerta ->
            NovaVersaoDisponivelDialog(
                alerta = alerta,
                onDismiss = {
                    appUpdateViewModel.marcarAlertaAtualizacaoExibido(alerta.versionCode)
                },
                onAtualizarAgora = {
                    appUpdateViewModel.marcarAlertaAtualizacaoExibido(alerta.versionCode)
                    abrirPlayStore(context)
                }
            )
        }

        erroImportacaoRespostaExterna?.let { erro ->
            ThemedAlertDialog(
                onDismissRequest = viewModel::onErroImportacaoRespostaExternaLido,
                title = { Text(stringResource(R.string.nav_retorno_nao_importado)) },
                text = { Text(stringResource(R.string.nav_revise_o_arquivo, erro)) },
                confirmButton = {
                    Button(onClick = viewModel::onErroImportacaoRespostaExternaLido) {
                        Text(stringResource(R.string.nav_ok_revisar_arquivo))
                    }
                }
            )
        }
    }
}

private data class ChamadoIntegradoDialogItem(
    val id: Long,
    val identificador: String,
    val titulo: String
)

@Composable
private fun ChamadosIntegradosNaVersaoDialog(
    versionName: String,
    chamados: List<ChamadoIntegradoDialogItem>,
    onDismiss: () -> Unit,
    onOpenChamado: (Long) -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = IconesApp.Novidades,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(30.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.nav_correcoes_integradas, versionName),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = pluralStringResource(R.plurals.nav_chamados_resolvidos, formaPlural(chamados.size), chamados.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        chamados.take(5).forEach { chamado ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { onOpenChamado(chamado.id) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = IconesApp.UsarItem,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = chamado.titulo,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = chamado.identificador,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (chamados.size > 5) {
                            Text(
                                text = stringResource(
                                    R.string.nav_e_mais_chamados,
                                    chamados.size - 5,
                                    pluralStringResource(R.plurals.nav_palavra_chamado, formaPlural(chamados.size - 5))
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.nav_teste_novamente),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = {
            if (chamados.size == 1) {
                OutlinedButton(
                    onClick = { onOpenChamado(chamados.first().id) }
                ) {
                    Text(stringResource(R.string.nav_ir_para_chamado))
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.nav_entendi_vou_testar))
            }
        }
    )
}

@Composable
private fun NovaVersaoDisponivelDialog(
    alerta: AppUpdateAlertUiState,
    onDismiss: () -> Unit,
    onAtualizarAgora: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Icon(
                    imageVector = IconesApp.Atualizacao,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(30.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.nav_nova_versao),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.nav_atualizacao_play),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.nav_versao_detectada, alerta.versionName),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.nav_atualizar_mantem),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(stringResource(R.string.nav_mais_tarde))
            }
        },
        confirmButton = {
            Button(onClick = onAtualizarAgora) {
                Text(stringResource(R.string.nav_atualizar_agora))
            }
        }
    )
}

