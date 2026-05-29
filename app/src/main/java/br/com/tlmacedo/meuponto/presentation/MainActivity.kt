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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge()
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
            Intent.ACTION_SEND -> intent.respostaChamadoUri()
                ?.let(viewModel::onRespostaChamadoRecebida)

            Intent.ACTION_VIEW -> {
                val uri = intent.data
                if (uri?.scheme == "meuponto") {
                    viewModel.onOAuthDeepLink(uri)
                } else if (uri != null) {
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
    }
}
