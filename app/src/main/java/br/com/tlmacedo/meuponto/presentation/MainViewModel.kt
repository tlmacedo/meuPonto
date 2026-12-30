package br.com.tlmacedo.meuponto.presentation

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.RemoteSplashRepository
import br.com.tlmacedo.meuponto.domain.repository.SincronizadorCatalogoMensagens
import br.com.tlmacedo.meuponto.domain.usecase.chamado.ImportarRespostaChamadoUseCase
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.TextoPonto
import br.com.tlmacedo.meuponto.presentation.startup.ConditionalSplashResolver
import br.com.tlmacedo.meuponto.presentation.startup.ConditionalSplashUiState
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidget
import br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateWorker
import br.com.tlmacedo.meuponto.util.device.DeviceSerialProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject

/**
 * ViewModel global para gerenciar o estado do aplicativo que deve persistir
 * entre diferentes telas, como o tema selecionado.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val empregoRepository: EmpregoRepository,
    private val chamadoRepository: ChamadoRepository,
    private val importarRespostaChamadoUseCase: ImportarRespostaChamadoUseCase,
    private val preferencesDataStore: PreferenciasGlobaisDataStore,
    private val conditionalSplashResolver: ConditionalSplashResolver,
    private val remoteSplashRepository: RemoteSplashRepository,
    private val deviceSerialProvider: DeviceSerialProvider,
    private val authRepository: AuthRepository,
    private val registrarPontoUseCase: RegistrarPontoUseCase,
    private val catalogoMensagens: SincronizadorCatalogoMensagens,
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
) : ViewModel() {

    private val _temImportacaoPendente = MutableStateFlow(false)
    val temImportacaoPendente: StateFlow<Boolean> = _temImportacaoPendente.asStateFlow()

    private val _alertaUpdateChamados = MutableStateFlow<AlertaUpdateChamados?>(null)
    val alertaUpdateChamados: StateFlow<AlertaUpdateChamados?> = _alertaUpdateChamados.asStateFlow()

    private val _respostaChamadoExterna = MutableStateFlow<RespostaChamadoExterna?>(null)
    val respostaChamadoExterna: StateFlow<RespostaChamadoExterna?> =
        _respostaChamadoExterna.asStateFlow()

    private val _erroImportacaoRespostaExterna = MutableStateFlow<String?>(null)
    val erroImportacaoRespostaExterna: StateFlow<String?> =
        _erroImportacaoRespostaExterna.asStateFlow()

    private val _conditionalSplashState = MutableStateFlow(ConditionalSplashUiState())
    val conditionalSplashState: StateFlow<ConditionalSplashUiState> =
        _conditionalSplashState.asStateFlow()

    /*
     * Quando o app é aberto por um arquivo de retorno de chamado, o objetivo
     * principal é importar esse arquivo. Nesse cenário, a splash e o diálogo
     * pós-splash precisam ser ignorados para não bloquear nem atrasar o fluxo.
     */
    private var ignorarSplashPorImportacaoResposta: Boolean = false

    /* Exclusão de conta: o aviso e a ida ao início são exibidos e feitos pela raiz da navegação. */
    val avisoExclusao: StateFlow<ResultadoExclusaoConta?> get() = authRepository.avisoExclusao
    val idaAoInicioAposExclusao: StateFlow<Boolean> get() = authRepository.idaAoInicioPendente

    fun confirmarAvisoExclusao() = authRepository.confirmarAvisoExclusao()

    fun onIdaAoInicioConsumida() = authRepository.consumirIdaAoInicio()

    /* Avisos do bloqueio (C-100), mostrados pela raiz da navegação com o app aberto. */
    val avisoBloqueioDesligadoPendente: StateFlow<Boolean> =
        preferenciasRepository.observarAvisoBloqueioDesligadoPendente().comoAviso()
    val avisoChavesAntigasPendente: StateFlow<Boolean> =
        preferenciasRepository.observarAvisoChavesAntigasPendente().comoAviso()

    private fun Flow<Boolean>.comoAviso(): StateFlow<Boolean> = catch { erro ->
        if (erro !is IOException) throw erro
        Timber.e(erro, "evento=privacidade_aviso_leitura_falhou")
        emit(false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun confirmarAvisoBloqueioDesligado() {
        gravarPreferenciaDePrivacidade { preferenciasRepository.definirAvisoBloqueioDesligadoPendente(false) }
    }

    fun marcarAvisoChavesAntigasVisto() {
        gravarPreferenciaDePrivacidade { preferenciasRepository.marcarAvisoChavesAntigasVisto() }
    }

    /* Falha de disco só vai para o log: a gravação é tentada de novo na próxima abertura. */
    private fun gravarPreferenciaDePrivacidade(gravar: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                gravar()
            } catch (erro: IOException) {
                Timber.e(erro, "evento=privacidade_preferencia_nao_gravada")
            }
        }
    }

    init {
        gravarPreferenciaDePrivacidade { preferenciasRepository.migrarChavesAntigasDePrivacidade() }
        viewModelScope.launch { authRepository.retomarExclusaoPendente() }
        viewModelScope.launch {
            _temImportacaoPendente.value = preferencesDataStore.obterImportacaoPendente() != null
        }
        viewModelScope.launch(Dispatchers.IO) {
            /*
             * A atualização remota nunca bloqueia a abertura do app. A splash
             * atual usa somente vídeo remoto que já estava baixado e validado.
             */
            remoteSplashRepository.sincronizarCache()
        }
        viewModelScope.launch(Dispatchers.IO) {
            /*
             * Catálogo de mensagens de notificação: respeita o cache de 6 horas e nunca bloqueia
             * nem afeta a abertura do app (falhas só vão para o log).
             */
            catalogoMensagens.sincronizar()
        }
        avaliarSplashCondicional()
        carregarAlertasUpdateChamados()
    }

    private fun avaliarSplashCondicional() {
        viewModelScope.launch {
            val serial = deviceSerialProvider.currentSerial()
            var nickname = preferenciasRepository.obterApelidoUsuario()

            if (nickname.isNullOrBlank()) {
                nickname = authRepository.obterApelidoUltimoUsuario()
                Timber.d("Nickname não encontrado no DataStore, recuperado do Banco: '$nickname'")
            } else {
                Timber.d("Nickname recuperado do DataStore: '$nickname'")
            }

            val preferenciasGlobais = preferencesDataStore.preferenciasGlobais.first()

            if (ignorarSplashPorImportacaoResposta) {
                _conditionalSplashState.value = ConditionalSplashUiState(
                    showSplash = false,
                    finished = true,
                    showPreferenceDialog = false,
                    askPreferenceAfterFinish = false
                )
                return@launch
            }

            val splashRemota = remoteSplashRepository.obterSplashParaExibicao(
                exibirSplashNormal = preferenciasGlobais.exibirTelaSplash
            )

            /*
             * Splash normal respeita a preferência do usuário. Campanha
             * obrigatória já vem filtrada pelo repositório e pode forçar a
             * exibição mesmo quando a preferência normal está desligada.
             */
            val splashAtivo = preferenciasGlobais.exibirTelaSplash || splashRemota != null

            val showSplash = conditionalSplashResolver.shouldShow(
                deviceSerial = serial,
                userNickname = nickname,
                splashAtivo = splashAtivo
            )
            val devePerguntarSobreSplash = showSplash &&
                    splashRemota == null &&
                    !preferenciasGlobais.telaSplashPerguntaRespondida

            _conditionalSplashState.value = ConditionalSplashUiState(
                showSplash = showSplash,
                finished = !showSplash,
                remoteVideoPath = splashRemota?.filePath,
                remoteSplashId = splashRemota?.id,
                askPreferenceAfterFinish = devePerguntarSobreSplash
            )
        }
    }

    fun onConditionalSplashFinished() {
        val estadoAtual = _conditionalSplashState.value
        val devePerguntar = estadoAtual.askPreferenceAfterFinish
        val remoteSplashId = estadoAtual.remoteSplashId

        if (!remoteSplashId.isNullOrBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                remoteSplashRepository.registrarExibicao(remoteSplashId)
            }
        }

        _conditionalSplashState.value = ConditionalSplashUiState(
            showSplash = false,
            finished = true,
            showPreferenceDialog = devePerguntar
        )
    }

    fun onSplashPreferenceAnswered(continuarExibindo: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.salvarRespostaPerguntaTelaSplash(
                exibir = continuarExibindo
            )

            _conditionalSplashState.update {
                it.copy(
                    showPreferenceDialog = false,
                    askPreferenceAfterFinish = false
                )
            }
        }
    }

    private val _oauthDeepLink = MutableSharedFlow<Uri>(extraBufferCapacity = 1)
    val oauthDeepLink: SharedFlow<Uri> = _oauthDeepLink.asSharedFlow()

    fun onOAuthDeepLink(uri: Uri) {
        Timber.tag("MeuPontoBackupNuvem").i(
            "evento=backup_nuvem_mainviewmodel_deeplink host=%s path=%s",
            uri.host, uri.path
        )
        viewModelScope.launch { _oauthDeepLink.emit(uri) }
    }

    /*
     * C-100: fila, e não SharedFlow sem repetição. Na abertura do zero (e com o app bloqueado) o grafo
     * ainda não está composto quando o intent chega; o evento espera o coletor em vez de se perder.
     */
    private val _widgetRegistrarPonto = Channel<Unit>(Channel.BUFFERED)
    val widgetRegistrarPonto: Flow<Unit> = _widgetRegistrarPonto.receiveAsFlow()

    private val _widgetEditarAusencia = Channel<Long>(Channel.BUFFERED)
    val widgetEditarAusencia: Flow<Long> = _widgetEditarAusencia.receiveAsFlow()

    fun onWidgetRegistrarPonto() {
        _widgetRegistrarPonto.trySend(Unit)
    }

    fun onWidgetEditarAusencia(ausenciaId: Long) {
        _widgetEditarAusencia.trySend(ausenciaId)
    }

    /*
     * CHM-20260822-D8EEE0D0: pergunta feita apenas na primeira vez em que o
     * widget 1x1 precisaria pular NSR/foto obrigatórios para registrar num
     * único toque. A resposta é salva por instância de widget (GlanceId),
     * então cada widget lembra a própria escolha.
     */
    private val _perguntaRegistroRapidoWidget =
        MutableStateFlow<PerguntaRegistroRapidoWidget?>(null)
    val perguntaRegistroRapidoWidget: StateFlow<PerguntaRegistroRapidoWidget?> =
        _perguntaRegistroRapidoWidget.asStateFlow()

    fun onWidgetPerguntarRegistroRapido(
        appWidgetId: Int,
        empregoId: Long,
        latitude: Double?,
        longitude: Double?,
        endereco: String?
    ) {
        _perguntaRegistroRapidoWidget.value = PerguntaRegistroRapidoWidget(
            appWidgetId = appWidgetId,
            empregoId = empregoId,
            latitude = latitude,
            longitude = longitude,
            endereco = endereco
        )
    }

    fun onRegistroRapidoWidgetRespondido(aceitou: Boolean) {
        val pergunta = _perguntaRegistroRapidoWidget.value ?: return
        _perguntaRegistroRapidoWidget.value = null

        viewModelScope.launch {
            val glanceId = runCatching {
                GlanceAppWidgetManager(context).getGlanceIdBy(pergunta.appWidgetId)
            }.getOrNull()

            if (glanceId != null) {
                updateAppWidgetState(context, glanceId) { estado ->
                    estado[MeuPontoWidget.Keys.KEY_REGISTRO_RAPIDO_HABILITADO] = aceitou
                }
            } else {
                Timber.w(
                    "evento=widget_registro_rapido_glance_id_nao_resolvido appWidgetId=%d",
                    pergunta.appWidgetId
                )
            }

            if (!aceitou) {
                Timber.i(
                    "evento=widget_registro_rapido_recusado empregoId=%d",
                    pergunta.empregoId
                )
                // Recusou pular NSR/foto: o toque original ainda deve virar
                // um registro, só que pelo fluxo guiado normal do modal.
                onWidgetRegistrarPonto()
                return@launch
            }

            Timber.i(
                "evento=widget_registro_rapido_ativado empregoId=%d",
                pergunta.empregoId
            )
            val resultado = registrarPontoUseCase(
                RegistrarPontoUseCase.Parametros(
                    empregoId = pergunta.empregoId,
                    latitude = pergunta.latitude,
                    longitude = pergunta.longitude,
                    endereco = pergunta.endereco
                )
            )
            when (resultado) {
                is RegistrarPontoUseCase.Resultado.Sucesso -> {
                    Toast.makeText(context, textos.de(resultado.texto), Toast.LENGTH_SHORT).show()
                    WidgetUpdateWorker.scheduleNow(context)
                }

                is RegistrarPontoUseCase.Resultado.IntervaloMinimo -> {
                    Toast.makeText(context, textos.de(TextoPonto.INTERVALO_MINIMO.texto()), Toast.LENGTH_LONG).show()
                }

                else -> {
                    Timber.w(
                        "evento=widget_registro_rapido_falha_apos_aceite empregoId=%d motivo=%s",
                        pergunta.empregoId, resultado::class.simpleName
                    )
                    // Situação inesperada (ex.: limite de pontos atingido):
                    // não perde o toque, cai para o fluxo guiado do modal.
                    onWidgetRegistrarPonto()
                }
            }
        }
    }

    fun onRespostaChamadoRecebida(uri: Uri) {
        /*
         * Importação externa de retorno de chamado deve entrar direto no fluxo
         * de importação. Não deve abrir splash nem diálogo pós-splash, e também
         * não deve marcar a pergunta pós-splash como respondida, pois essa
         * pergunta pertence apenas à primeira abertura normal do app.
         */
        ignorarSplashPorImportacaoResposta = true
        _conditionalSplashState.value = ConditionalSplashUiState(
            showSplash = false,
            finished = true,
            remoteVideoPath = null,
            remoteSplashId = null,
            showPreferenceDialog = false,
            askPreferenceAfterFinish = false
        )

        viewModelScope.launch {
            _erroImportacaoRespostaExterna.value = null
            val resposta = withContext(Dispatchers.IO) {
                importarRespostaChamadoUseCase.parsear(uri)
            }.getOrElse { erro ->
                _erroImportacaoRespostaExterna.value =
                    textos.mensagem(erro, R.string.abertura_erro_ler_retorno)
                return@launch
            }

            val chamado = withContext(Dispatchers.IO) {
                chamadoRepository.buscarPorIdentificador(resposta.identificador)
            }

            if (chamado == null) {
                _erroImportacaoRespostaExterna.value =
                    context.getString(R.string.abertura_retorno_sem_chamado)
                return@launch
            }

            _respostaChamadoExterna.value = RespostaChamadoExterna(
                chamadoId = chamado.id,
                uri = uri
            )
        }
    }

    fun onRespostaChamadoExternaConsumida() {
        _respostaChamadoExterna.value = null
    }

    fun onErroImportacaoRespostaExternaLido() {
        _erroImportacaoRespostaExterna.value = null
    }

    val corDinamica: StateFlow<Boolean> = preferenciasRepository.observarCorDinamica()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    /**
     * Observa o tema configurado nas preferências.
     */
    val tema: StateFlow<String> = preferenciasRepository.observarTema()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "system"
        )

    /**
     * Determina se é a primeira execução.
     * Considera 'true' apenas se:
     * 1. A flag de onboarding não estiver concluída nas preferências.
     * 2. NÃO existirem empregos cadastrados no banco de dados.
     *
     * Trocar o valor reinicia a navegação, então ele fica parado enquanto a exclusão de conta a
     * segura (ver [AuthRepository.exclusaoSegurandoNavegacao]).
     */
    val isPrimeiraExecucao: StateFlow<Boolean> = combine(
        preferenciasRepository.observarPrimeiraExecucao(),
        empregoRepository.observarTodos().map { it.isEmpty() },
        authRepository.exclusaoSegurandoNavegacao
    ) { flagPref, semEmpregos, segurando ->
        if (segurando) null else flagPref && semEmpregos
    }.filterNotNull().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    private fun carregarAlertasUpdateChamados() {
        viewModelScope.launch {
            val chamados = chamadoRepository.buscarChamadosComSolucaoDisponivelNaoAlertados(
                BuildConfig.VERSION_CODE
            )
            if (chamados.isNotEmpty()) {
                _alertaUpdateChamados.value = AlertaUpdateChamados(
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                    chamados = chamados
                )
            }
        }
    }

    fun confirmarAlertaUpdateChamados() {
        val alerta = _alertaUpdateChamados.value ?: return
        _alertaUpdateChamados.value = null
        viewModelScope.launch {
            chamadoRepository.marcarUpdateAlertado(alerta.chamados.map { it.id })
        }
    }
}
