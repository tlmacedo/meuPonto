package br.com.tlmacedo.meuponto.presentation

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import br.com.tlmacedo.meuponto.presentation.navigation.RootNavGraph
import br.com.tlmacedo.meuponto.presentation.startup.ConditionalSplashGate
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge()
        if (intent?.action == Intent.ACTION_VIEW) {
            Timber.tag("MeuPontoBackupNuvem").i(
                "evento=backup_nuvem_activity_oncreate recriada=%s pid=%d",
                (savedInstanceState != null).toString(), android.os.Process.myPid()
            )
        }
        handleIntent(intent)
        setContent {
            val tema by viewModel.tema.collectAsState()
            val corDinamica by viewModel.corDinamica.collectAsState()
            val conditionalSplashState by viewModel.conditionalSplashState.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val useDarkSystemBars = when (tema) {
                "dark", "dark_premium", "darkula", "amoled_dark",
                "sidia_dark", "sidia_premium_dark" -> true

                "light", "light_premium", "sidia" -> false
                "system" -> systemDark
                else -> systemDark
            }

            MeuPontoTheme(
                temaForcado = tema,
                dynamicColor = corDinamica && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            ) {
                SideEffect {
                    window.statusBarColor = Color.TRANSPARENT
                    window.navigationBarColor = Color.TRANSPARENT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                    }

                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !useDarkSystemBars
                        isAppearanceLightNavigationBars = !useDarkSystemBars
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ConditionalSplashGate(
                        state = conditionalSplashState,
                        onSplashFinished = viewModel::onConditionalSplashFinished
                    ) {
                        RootNavGraph(viewModel = viewModel)
                    }

                    if (conditionalSplashState.showPreferenceDialog) {
                        AlertDialog(
                            onDismissRequest = {
                                /*
                                 * A pergunta precisa de uma escolha explícita para
                                 * não ficar ambígua. Ela só aparece uma vez, depois
                                 * da primeira splash, e a resposta salva a preferência.
                                 */
                            },
                            title = {
                                Text("Quer continuar vendo a tela splash?")
                            },
                            text = {
                                Text(
                                    "Você acabou de ver a tela splash de abertura. " +
                                            "Quer que ela continue aparecendo todas as vezes que abrir o app?\n\n" +
                                            "Sua escolha será salva agora. Se mudar de ideia, acesse:\n\n" +
                                            "1. Abra Configurações Gerais.\n" +
                                            "2. Entre em Aparência.\n" +
                                            "3. Na seção Telas splash, ative ou desative Exibir telas splash."
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        viewModel.onSplashPreferenceAnswered(true)
                                    }
                                ) {
                                    Text("Continuar exibindo")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        viewModel.onSplashPreferenceAnswered(false)
                                    }
                                ) {
                                    Text("Não mostrar mais")
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_REGISTRAR_PONTO -> viewModel.onWidgetRegistrarPonto()
            ACTION_EDITAR_AUSENCIA -> {
                val ausenciaId = intent.getLongExtra(EXTRA_AUSENCIA_ID, -1L)
                if (ausenciaId > 0L) {
                    viewModel.onWidgetEditarAusencia(ausenciaId)
                }
            }
            Intent.ACTION_SEND -> intent.respostaChamadoUri()
                ?.let(viewModel::onRespostaChamadoRecebida)

            Intent.ACTION_VIEW -> {
                val uri = intent.data
                if (uri == null) {
                    // nada a fazer
                } else if (uri.scheme == "meuponto" || uri.scheme?.startsWith("com.googleusercontent.apps.") == true) {
                    Timber.tag("MeuPontoBackupNuvem").i(
                        "evento=backup_nuvem_intent_recebido scheme=%s host=%s path=%s",
                        uri.scheme, uri.host, uri.path
                    )
                    viewModel.onOAuthDeepLink(uri)
                } else {
                    viewModel.onRespostaChamadoRecebida(uri)
                }
            }
        }
    }

    private fun Intent.respostaChamadoUri() =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(Intent.EXTRA_STREAM)
        }

    companion object {
        const val ACTION_REGISTRAR_PONTO = "br.com.tlmacedo.meuponto.ACTION_REGISTRAR_PONTO"
        const val ACTION_EDITAR_AUSENCIA = "br.com.tlmacedo.meuponto.ACTION_EDITAR_AUSENCIA"
        const val EXTRA_AUSENCIA_ID = "br.com.tlmacedo.meuponto.EXTRA_AUSENCIA_ID"
    }
}
