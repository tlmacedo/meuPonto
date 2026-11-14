package br.com.tlmacedo.meuponto.presentation

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import br.com.tlmacedo.meuponto.presentation.navigation.RootNavGraph
import br.com.tlmacedo.meuponto.presentation.startup.ConditionalSplashGate
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeMarcadorSegundoPlano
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
            val estiloVisual by viewModel.estiloVisual.collectAsState()
            val corDinamica by viewModel.corDinamica.collectAsState()
            val conditionalSplashState by viewModel.conditionalSplashState.collectAsState()
            val perguntaRegistroRapidoWidget by viewModel.perguntaRegistroRapidoWidget.collectAsState()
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
                estiloVisualForcado = estiloVisual,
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
                        // Em janelas largas (tablet, dobrável, paisagem) o conteúdo não estica: fica centralizado
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                                RootNavGraph(viewModel = viewModel)
                            }
                        }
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

                    if (perguntaRegistroRapidoWidget != null) {
                        AlertDialog(
                            onDismissRequest = {
                                /*
                                 * Precisa de uma escolha explícita: a resposta
                                 * fica salva por widget e não pergunta de novo.
                                 */
                            },
                            title = {
                                Text("Ativar registro rápido para este widget?")
                            },
                            text = {
                                Text(
                                    "Seu emprego exige NSR e/ou foto do comprovante para " +
                                            "registrar o ponto, mas isso não dá pra fazer com " +
                                            "um único toque no widget.\n\n" +
                                            "Se ativar o registro rápido, este widget específico " +
                                            "vai registrar direto, sem pedir NSR nem foto. Os " +
                                            "outros registros feitos pelo app continuam exigindo " +
                                            "normalmente."
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        viewModel.onRegistroRapidoWidgetRespondido(true)
                                    }
                                ) {
                                    Text("Ativar registro rápido")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        viewModel.onRegistroRapidoWidgetRespondido(false)
                                    }
                                ) {
                                    Text("Manter abrindo o app")
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // CHM-20261113-B0A07551: marca a saída de vista para a Home decidir, ao voltar, se reseta para hoje.
        // Rotação/mudança de configuração recria a Activity sem o app ter ido ao segundo plano.
        if (!isChangingConfigurations) HomeMarcadorSegundoPlano.registrarSaida()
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
            ACTION_CONFIRMAR_REGISTRO_RAPIDO_WIDGET -> {
                val appWidgetId = intent.getIntExtra(EXTRA_APPWIDGET_ID, -1)
                val empregoId = intent.getLongExtra(EXTRA_EMPREGO_ID, -1L)
                if (appWidgetId != -1 && empregoId > 0L) {
                    viewModel.onWidgetPerguntarRegistroRapido(
                        appWidgetId = appWidgetId,
                        empregoId = empregoId,
                        latitude = intent.getDoubleExtra(EXTRA_LATITUDE, Double.NaN)
                            .takeIf { !it.isNaN() },
                        longitude = intent.getDoubleExtra(EXTRA_LONGITUDE, Double.NaN)
                            .takeIf { !it.isNaN() },
                        endereco = intent.getStringExtra(EXTRA_ENDERECO)
                    )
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
        const val ACTION_CONFIRMAR_REGISTRO_RAPIDO_WIDGET =
            "br.com.tlmacedo.meuponto.ACTION_CONFIRMAR_REGISTRO_RAPIDO_WIDGET"
        const val EXTRA_APPWIDGET_ID = "br.com.tlmacedo.meuponto.EXTRA_APPWIDGET_ID"
        const val EXTRA_EMPREGO_ID = "br.com.tlmacedo.meuponto.EXTRA_EMPREGO_ID"
        const val EXTRA_LATITUDE = "br.com.tlmacedo.meuponto.EXTRA_LATITUDE"
        const val EXTRA_LONGITUDE = "br.com.tlmacedo.meuponto.EXTRA_LONGITUDE"
        const val EXTRA_ENDERECO = "br.com.tlmacedo.meuponto.EXTRA_ENDERECO"
    }
}
