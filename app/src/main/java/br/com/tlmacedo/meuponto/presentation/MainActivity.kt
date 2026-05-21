package br.com.tlmacedo.meuponto.presentation

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import br.com.tlmacedo.meuponto.presentation.navigation.RootNavGraph
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            val tema by viewModel.tema.collectAsState()
            val corDinamica by viewModel.corDinamica.collectAsState()

            MeuPontoTheme(
                temaForcado = tema,
                dynamicColor = corDinamica && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RootNavGraph()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == ACTION_REGISTRAR_PONTO) {
            viewModel.onWidgetRegistrarPonto()
        }
        intent?.data?.let { viewModel.onOAuthDeepLink(it) }
    }

    companion object {
        const val ACTION_REGISTRAR_PONTO = "br.com.tlmacedo.meuponto.ACTION_REGISTRAR_PONTO"
    }
}
