package br.com.tlmacedo.meuponto.presentation.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

    LaunchedEffect(Unit) {
        viewModel.widgetRegistrarPonto.collect {
            navController.navigate(MeuPontoDestinations.HOME_BASE) {
                popUpTo(MeuPontoDestinations.HOME_BASE) { inclusive = false }
                launchSingleTop = true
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
}
