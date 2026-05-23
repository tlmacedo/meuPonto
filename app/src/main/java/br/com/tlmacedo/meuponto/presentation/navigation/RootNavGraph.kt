package br.com.tlmacedo.meuponto.presentation.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.screen.onboarding.OnboardingScreen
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

    LaunchedEffect(Unit) {
        viewModel.widgetRegistrarPonto.collect {
            navController.navigate(MeuPontoDestinations.HOME_BASE) {
                popUpTo(MeuPontoDestinations.HOME_BASE) { inclusive = false }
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

    // Após reinício por importação, aguarda a nav estar pronta e vai para a tela de importação
    LaunchedEffect(Unit) {
        viewModel.temImportacaoPendente.filter { it }.first()
        navController.navigate(MeuPontoDestinations.IMPORTAR_PONTO_FACIL) {
            launchSingleTop = true
        }
    }

    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = if (isPrimeiraExecucao) MeuPontoDestinations.ONBOARDING else MeuPontoDestinations.HOME_BASE
        ) {
            // 0. Onboarding
            composable(MeuPontoDestinations.ONBOARDING) {
                OnboardingScreen(
                    onFinish = {
                        navController.navigate(MeuPontoDestinations.HOME_BASE) {
                            popUpTo(MeuPontoDestinations.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            // 1. Módulo Principal do App
            meuPontoNavGraph(
                navController = navController,
                sharedTransitionScope = this@SharedTransitionLayout
            )
        }
    }

    alertaUpdateChamados?.let { alerta ->
        AlertDialog(
            onDismissRequest = viewModel::confirmarAlertaUpdateChamados,
            title = { Text("Correções disponíveis") },
            text = {
                Column {
                    Text(
                        text = "A versão ${alerta.versionName} já inclui correções para chamados que você abriu. Teste novamente e, se o problema continuar, abra um novo chamado relacionado a partir do chamado fechado.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    alerta.chamados.forEach { chamado ->
                        Text(
                            text = "${chamado.identificador} - ${chamado.titulo}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmarAlertaUpdateChamados) {
                    Text("Entendi")
                }
            }
        )
    }

    erroImportacaoRespostaExterna?.let { erro ->
        AlertDialog(
            onDismissRequest = viewModel::onErroImportacaoRespostaExternaLido,
            title = { Text("Retorno não importado") },
            text = { Text(erro) },
            confirmButton = {
                TextButton(onClick = viewModel::onErroImportacaoRespostaExternaLido) {
                    Text("Entendi")
                }
            }
        )
    }
}
