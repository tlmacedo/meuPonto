package br.com.tlmacedo.meuponto.presentation

import android.content.Intent
import android.content.IntentSender
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.fragment.app.FragmentActivity
import br.com.tlmacedo.meuponto.MeuPontoApplication
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.local.restauracao.ConclusaoDaRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.data.local.restauracao.ResultadoDaPartida
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.presentation.bloqueio.AplicadorDeVisibilidade
import br.com.tlmacedo.meuponto.presentation.bloqueio.BarrasDoSistema
import br.com.tlmacedo.meuponto.presentation.bloqueio.BloqueioActivity
import br.com.tlmacedo.meuponto.presentation.bloqueio.ConteudoProtegido
import br.com.tlmacedo.meuponto.presentation.bloqueio.ControleDeBloqueio
import br.com.tlmacedo.meuponto.presentation.bloqueio.EstadoBloqueio
import br.com.tlmacedo.meuponto.presentation.bloqueio.LocalMarcarSaidaEsperandoResultado
import br.com.tlmacedo.meuponto.presentation.navigation.RootNavGraph
import br.com.tlmacedo.meuponto.presentation.restauracao.AvisoRestauracao
import br.com.tlmacedo.meuponto.presentation.restauracao.RestauracaoParadaActivity
import br.com.tlmacedo.meuponto.presentation.restauracao.desviarComPortaoFechado
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeMarcadorSegundoPlano
import br.com.tlmacedo.meuponto.presentation.startup.ConditionalSplashGate
import br.com.tlmacedo.meuponto.presentation.startup.ConditionalSplashUiState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    @Inject
    lateinit var preferenciasRepository: PreferenciasRepository

    @Inject
    lateinit var controleDeBloqueio: ControleDeBloqueio

    @Inject
    lateinit var conclusaoDaRestauracao: ConclusaoDaRestauracao

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState.takeUnless { dadosAcabaramDeSerTrocados() })
        // C-122: antes de usar o que foi injetado. Girar a tela ou voltar pelos recentes não é tocar em "Tentar de novo".
        val veioDoToque = savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0
        if (desviarComPortaoFechado(
                depoisDeTentar = veioDoToque &&
                    intent.getBooleanExtra(RestauracaoParadaActivity.EXTRA_DEPOIS_DE_TENTAR, false)
            )
        ) return
        // C-100: a tela de abertura do sistema fica até se saber se há bloqueio.
        splash.setKeepOnScreenCondition { controleDeBloqueio.estado.value == EstadoBloqueio.CARREGANDO }
        acompanharBloqueio()
        // C-100: antes do setContent, para nenhum quadro sair sem a proteção escolhida.
        AplicadorDeVisibilidade.acompanhar(this, preferenciasRepository)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge()
        if (intent?.action == Intent.ACTION_VIEW) {
            Timber.tag("MeuPontoBackupNuvem").i(
                "evento=backup_nuvem_activity_oncreate recriada=%s pid=%d",
                (savedInstanceState != null).toString(), android.os.Process.myPid()
            )
        }
        handleIntent(intent, recriada = savedInstanceState != null)
        setContent {
            val tema by viewModel.tema.collectAsState()
            val corDinamica by viewModel.corDinamica.collectAsState()
            val conditionalSplashState by viewModel.conditionalSplashState.collectAsState()
            val perguntaRegistroRapidoWidget by viewModel.perguntaRegistroRapidoWidget.collectAsState()
            val estadoBloqueio by controleDeBloqueio.estado.collectAsState()
            val aberto = estadoBloqueio == EstadoBloqueio.ABERTO
            val avisoDaRestauracao by conclusaoDaRestauracao.aviso.collectAsState()

            CompositionLocalProvider(
                LocalMarcarSaidaEsperandoResultado provides controleDeBloqueio::marcarSaidaEsperandoResultado
            ) {
                MeuPontoTheme(
                    temaForcado = tema,
                    dynamicColor = corDinamica && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ) {
                    BarrasDoSistema(this, tema)

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        ConteudoProtegido(aberto = aberto) {
                            // Bloqueado, a abertura animada espera. Já terminada, o conteúdo segue composto.
                            ConditionalSplashGate(
                                state = if (aberto || conditionalSplashState.finished) {
                                    conditionalSplashState
                                } else {
                                    ConditionalSplashUiState()
                                },
                                onSplashFinished = viewModel::onConditionalSplashFinished
                            ) {
                                // Em janelas largas (tablet, dobrável, paisagem) o conteúdo não estica: fica centralizado
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                                        RootNavGraph(
                                            viewModel = viewModel,
                                            aberto = aberto,
                                            dialogoDaActivityAberto =
                                                conditionalSplashState.showPreferenceDialog ||
                                                    perguntaRegistroRapidoWidget != null ||
                                                    avisoDaRestauracao != null
                                        )
                                    }
                                }
                            }
                        }

                        if (aberto && conditionalSplashState.showPreferenceDialog) {
                            AlertDialog(
                                onDismissRequest = {
                                    /*
                                     * A pergunta precisa de uma escolha explícita para
                                     * não ficar ambígua. Ela só aparece uma vez, depois
                                     * da primeira splash, e a resposta salva a preferência.
                                     */
                                },
                                title = {
                                    Text(stringResource(R.string.abertura_quer_continuar))
                                },
                                text = {
                                    Text(stringResource(R.string.abertura_voce_viu))
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            viewModel.onSplashPreferenceAnswered(true)
                                        }
                                    ) {
                                        Text(stringResource(R.string.abertura_continuar_exibindo))
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = {
                                            viewModel.onSplashPreferenceAnswered(false)
                                        }
                                    ) {
                                        Text(stringResource(R.string.abertura_nao_mostrar_mais))
                                    }
                                }
                            )
                        }

                        if (aberto && perguntaRegistroRapidoWidget != null) {
                            AlertDialog(
                                onDismissRequest = {
                                    /*
                                     * Precisa de uma escolha explícita: a resposta
                                     * fica salva por widget e não pergunta de novo.
                                     */
                                },
                                title = {
                                    Text(stringResource(R.string.abertura_ativar_registro_pergunta))
                                },
                                text = {
                                    Text(stringResource(R.string.abertura_registro_rapido_explicacao))
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            viewModel.onRegistroRapidoWidgetRespondido(true)
                                        }
                                    ) {
                                        Text(stringResource(R.string.abertura_ativar_registro))
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = {
                                            viewModel.onRegistroRapidoWidgetRespondido(false)
                                        }
                                    ) {
                                        Text(stringResource(R.string.abertura_manter_abrindo))
                                    }
                                }
                            )
                        }

                        // C-122: por último, para ficar por cima dos outros. Espera a abertura animada acabar.
                        avisoDaRestauracao?.takeIf { aberto && conditionalSplashState.finished }?.let {
                            AvisoRestauracao(aviso = it, onEntendi = conclusaoDaRestauracao::entendi)
                        }
                    }
                }
            }
        }
    }

    /**
     * C-122: o estado guardado é de antes da restauração e pode apontar para registros que não existem mais. Vale até o
     * "Entendi"; dali em diante o que se guarda já é do banco novo. O Hilt ainda não injetou esta tela, mas a aplicação sim.
     */
    private fun dadosAcabaramDeSerTrocados(): Boolean = PortaoDaPartida.resultado == ResultadoDaPartida.Aplicada &&
        (application as? MeuPontoApplication)?.conclusaoDaRestauracao?.aviso?.value != null

    override fun onStop() {
        super.onStop()
        // CHM-20261113-B0A07551: marca a saída de vista para a Home decidir, ao voltar, se reseta para hoje.
        // Rotação/mudança de configuração recria a Activity sem o app ter ido ao segundo plano.
        // C-100: a tela de bloqueio abrindo por cima também para esta Activity e não é uma saída.
        if (!isChangingConfigurations && controleDeBloqueio.estado.value == EstadoBloqueio.ABERTO) {
            HomeMarcadorSegundoPlano.registrarSaida()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
        // singleTask derruba a tela de bloqueio quando chega um intent novo: reabre.
        abrirBloqueioSeBloqueado()
    }

    /*
     * C-100: tela aberta esperando resultado (câmera, seletor de arquivo ou foto, escaneador) não pede
     * a senha na volta. Passam por aqui os lançadores do Compose; quem só abre outra tela (compartilhar,
     * site, Ajustes) chega com requestCode -1 e não marca.
     */
    override fun startActivityForResult(intent: Intent, requestCode: Int, options: Bundle?) {
        marcandoSaida(requestCode) { super.startActivityForResult(intent, requestCode, options) }
    }

    override fun startIntentSenderForResult(
        intent: IntentSender,
        requestCode: Int,
        fillInIntent: Intent?,
        flagsMask: Int,
        flagsValues: Int,
        extraFlags: Int,
        options: Bundle?,
    ) {
        marcandoSaida(requestCode) {
            super.startIntentSenderForResult(
                intent, requestCode, fillInIntent, flagsMask, flagsValues, extraFlags, options
            )
        }
    }

    /**
     * O resultado chegou: a saída marcada acabou. Sem isso, uma tela que não chega a parar o app
     * (janela translúcida) deixaria a marca valendo para a próxima saída, que voltaria sem bloqueio.
     */
    @Deprecated("Mantido só para limpar a marca de saída; os resultados seguem pela API nova.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        controleDeBloqueio.cancelarMarcaDeSaida()
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
    }

    /** Se a tela nem chegou a abrir, a marca não pode sobrar para uma saída de verdade. */
    private inline fun marcandoSaida(requestCode: Int, abrir: () -> Unit) {
        if (requestCode < 0) return abrir()
        controleDeBloqueio.marcarSaidaEsperandoResultado()
        try {
            abrir()
        } catch (erro: Exception) {
            controleDeBloqueio.cancelarMarcaDeSaida()
            throw erro
        }
    }

    /** Decide a abertura e, a cada `BLOQUEADO` visto com a tela visível, cobre o app (C-100). */
    private fun acompanharBloqueio() {
        lifecycleScope.launch { controleDeBloqueio.iniciar() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                controleDeBloqueio.estado.collect { abrirBloqueioSeBloqueado() }
            }
        }
    }

    /** Há uma abertura da tela de bloqueio na fila da thread principal. */
    private var aberturaDoBloqueioAgendada = false

    private fun abrirBloqueioSeBloqueado() {
        if (controleDeBloqueio.estado.value != EstadoBloqueio.BLOQUEADO || aberturaDoBloqueioAgendada) return
        /*
         * Um intent novo chama aqui duas vezes seguidas (onNewIntent e o coletor, que recomeça no
         * onStart) e o SINGLE_TOP não junta as duas, porque a primeira ainda não está no topo. Juntar
         * numa única abertura adiada evita duas telas de bloqueio empilhadas.
         */
        aberturaDoBloqueioAgendada = true
        window.decorView.post {
            aberturaDoBloqueioAgendada = false
            if (isFinishing || controleDeBloqueio.estado.value != EstadoBloqueio.BLOQUEADO) return@post
            startActivity(
                Intent(this, BloqueioActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            )
        }
    }

    /*
     * Roda mesmo bloqueado: o retorno do login da nuvem precisa ser entregue na hora, e o que as demais
     * ações mostram (navegação e diálogos) só aparece depois de aberto.
     */
    private fun handleIntent(intent: Intent?, recriada: Boolean = false) {
        when (intent?.action) {
            // Numa recriação o intent antigo não volta a valer: o evento fica na fila até ser consumido.
            ACTION_REGISTRAR_PONTO -> if (!recriada) viewModel.onWidgetRegistrarPonto()
            ACTION_EDITAR_AUSENCIA -> if (!recriada) {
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
