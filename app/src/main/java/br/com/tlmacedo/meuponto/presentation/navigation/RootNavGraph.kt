package br.com.tlmacedo.meuponto.presentation.navigation

import br.com.tlmacedo.meuponto.util.pluralizar
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.SystemUpdate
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.components.rememberAnimacoesDesligadas
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.screen.onboarding.OnboardingScreen
import br.com.tlmacedo.meuponto.presentation.startup.AppUpdateAlertUiState
import br.com.tlmacedo.meuponto.presentation.startup.AppUpdateViewModel
import br.com.tlmacedo.meuponto.presentation.util.abrirPlayStore
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun RootNavGraph(
    viewModel: MainViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val isPrimeiraExecucao by viewModel.isPrimeiraExecucao.collectAsState()
    val alertaUpdateChamados by viewModel.alertaUpdateChamados.collectAsState()
    val erroImportacaoRespostaExterna by viewModel.erroImportacaoRespostaExterna.collectAsState()

    val appUpdateViewModel: AppUpdateViewModel = hiltViewModel()
    val updateAlert by appUpdateViewModel.updateAlert.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        appUpdateViewModel.verificarAtualizacaoAgora()
    }

    LaunchedEffect(Unit) {
        viewModel.widgetRegistrarPonto.collect {
            navController.navigate(MeuPontoDestinations.HOME_BASE) {
                popUpTo(MeuPontoDestinations.HOME_BASE) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.widgetEditarAusencia.collect { ausenciaId ->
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
            title = { Text("Retorno não importado") },
            text = { Text("$erro\n\nRevise o arquivo e tente importar novamente.") },
            confirmButton = {
                Button(onClick = viewModel::onErroImportacaoRespostaExternaLido) {
                    Text("Ok, revisar arquivo")
                }
            }
        )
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
                    imageVector = Icons.Outlined.NewReleases,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(30.dp)
                )
            }
        },
        title = {
            Text(
                text = "Correções integradas na versão $versionName",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (chamados.size == 1) {
                        "Um chamado que você abriu foi resolvido pela equipe técnica e já está disponível nesta versão do app."
                    } else {
                        "${chamados.size} chamados que você abriu foram resolvidos pela equipe técnica e já estão disponíveis nesta versão do app."
                    },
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
                                    imageVector = Icons.Outlined.CheckCircle,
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
                                text = "E mais ${pluralizar(chamados.size - 5, "chamado", "chamados")}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "Teste novamente o comportamento reportado. Se estiver tudo certo, entre no chamado e feche o atendimento para confirmar que a correção resolveu o problema.",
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
                    Text("Ir para chamado")
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Entendi, vou testar")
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
                    imageVector = Icons.Outlined.SystemUpdate,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(30.dp)
                )
            }
        },
        title = {
            Text(
                text = "Nova versão disponível",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Existe uma atualização disponível na Play Store.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Versão detectada: ${alerta.versionName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Atualizar mantém o app com as correções mais recentes, melhorias de estabilidade e ajustes enviados pela equipe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Mais tarde")
            }
        },
        confirmButton = {
            Button(onClick = onAtualizarAgora) {
                Text("Atualizar agora")
            }
        }
    )
}

