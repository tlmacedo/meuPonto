package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.os.Build
import android.content.Context
import android.net.Uri
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.privacidade.ExportarDadosUseCase
import br.com.tlmacedo.meuponto.presentation.bloqueio.AutenticadorDoAparelho
import br.com.tlmacedo.meuponto.presentation.bloqueio.ControleDeBloqueio
import br.com.tlmacedo.meuponto.presentation.bloqueio.PedidoDeConfirmacao
import br.com.tlmacedo.meuponto.presentation.bloqueio.ResultadoAutenticacao
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R

data class PrivacidadeUiState(
    val biometriaHabilitada: Boolean = false,
    val bloqueioAutomatico: Boolean = false,
    val tempoParaBloquear: TempoParaBloquear = TempoParaBloquear.PADRAO,
    val ocultarRecentes: Boolean = false,
    val bloquearCaptura: Boolean = false,
    /** Sem PIN, padrão nem senha o bloqueio não tem como ser confirmado. */
    val semBloqueioDeTela: Boolean = false,
    val isExportando: Boolean = false,
    val isExcluindo: Boolean = false,
    val mostrarDialogExclusao: Boolean = false,
    val textoConfirmacao: String = "",
    val erroExclusao: String? = null,
    val empregoApelido: String? = null,
    val empregoNome: String? = null,
    val empregoLogo: String? = null
) {
    /** "Bloquear depois de" só vale com a biometria e o bloqueio automático ligados. */
    val tempoHabilitado: Boolean get() = biometriaHabilitada && bloqueioAutomatico
    val confirmacaoValida: Boolean get() = textoConfirmacao.trim().uppercase() == "EXCLUIR"
}

@HiltViewModel
class PrivacidadeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferenciasRepository: PreferenciasRepository,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val exportarDadosUseCase: ExportarDadosUseCase,
    private val authRepository: AuthRepository,
    private val autenticador: AutenticadorDoAparelho,
    private val controleDeBloqueio: ControleDeBloqueio
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrivacidadeUiState())
    val uiState: StateFlow<PrivacidadeUiState> = _uiState.asStateFlow()

    init {
        reavaliarBloqueioDeTela()
        carregarPreferencias()
        carregarEmpregoAtivo()
    }

    private fun carregarPreferencias() {
        viewModelScope.launch {
            preferenciasRepository.observarConfiguracaoBloqueio().collectLatest { bloqueio ->
                _uiState.update {
                    it.copy(
                        biometriaHabilitada = bloqueio.biometria,
                        bloqueioAutomatico = bloqueio.automatico,
                        tempoParaBloquear = bloqueio.tempo
                    )
                }
            }
        }
        viewModelScope.launch {
            preferenciasRepository.observarConfiguracaoVisibilidade().collectLatest { visibilidade ->
                _uiState.update {
                    it.copy(
                        ocultarRecentes = visibilidade.ocultarRecentes,
                        bloquearCaptura = visibilidade.bloquearCaptura
                    )
                }
            }
        }
    }

    private fun carregarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collectLatest { emprego ->
                _uiState.update {
                    it.copy(
                        empregoApelido = emprego?.apelido,
                        empregoNome = emprego?.nome,
                        empregoLogo = emprego?.logo
                    )
                }
            }
        }
    }

    /** O que a confirmação em aberto vai gravar; nulo = nenhuma. Sobrevive à rotação junto com a tela. */
    private var gravacaoPendente: (suspend () -> Unit)? = null

    private val pedidos = Channel<Unit>(Channel.CONFLATED)

    /** Cada item pede à tela que abra a janela de confirmação do Android. */
    val pedirConfirmacao: Flow<Unit> = pedidos.receiveAsFlow()

    /** Ligar e desligar passam pela confirmação (C-100): nada é gravado aqui. */
    fun pedirAlternarBiometria(ligar: Boolean) {
        pedirConfirmacaoPara { preferenciasRepository.definirBloqueioPorBiometria(ligar) }
    }

    /**
     * Ligar grava direto, porque só aumenta a proteção. Desligar enfraquece e passa pela mesma
     * confirmação que desligar a biometria (C-100).
     */
    fun alternarBloqueioAutomatico(ligar: Boolean) {
        if (!_uiState.value.biometriaHabilitada) return
        if (!ligar) {
            pedirConfirmacaoPara { preferenciasRepository.definirBloqueioAutomatico(false) }
            return
        }
        viewModelScope.launch {
            try {
                preferenciasRepository.definirBloqueioAutomatico(true)
            } catch (erro: IOException) {
                Timber.e(erro, "evento=privacidade_automatico_nao_gravado")
            }
        }
    }

    private fun pedirConfirmacaoPara(gravacao: suspend () -> Unit) {
        reavaliarBloqueioDeTela()
        if (_uiState.value.semBloqueioDeTela) return
        gravacaoPendente = gravacao
        /*
         * Até o Android 10 a tela de senha do sistema é outra Activity e para o app: não é uma saída.
         * Do Android 11 em diante a janela fica por cima sem parar o app, e marcar só abriria uma
         * brecha (sair com a janela aberta e voltar sem bloqueio).
         */
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) controleDeBloqueio.marcarSaidaEsperandoResultado()
        pedidos.trySend(Unit)
    }

    /** Liga o retorno da janela do Android a este ViewModel; chamar a cada Activity nova. */
    fun registrarConfirmacao(activity: FragmentActivity): PedidoDeConfirmacao =
        autenticador.registrar(activity, ::aoConfirmar)

    fun aoConfirmar(resultado: ResultadoAutenticacao) {
        // A janela fechou: a marca não pode sobrar para uma saída de verdade logo depois.
        controleDeBloqueio.cancelarMarcaDeSaida()
        val gravacao = gravacaoPendente ?: return
        gravacaoPendente = null
        if (resultado != ResultadoAutenticacao.CONFIRMADO) return
        viewModelScope.launch {
            try {
                gravacao()
            } catch (erro: IOException) {
                Timber.e(erro, "evento=privacidade_protecao_nao_gravada")
            }
        }
    }

    /**
     * Tempo menor (ou igual) grava direto, porque só aumenta a proteção. Tempo maior enfraquece e passa
     * pela confirmação, como desligar o automático: quem pegou o app aberto não estica o prazo sozinho.
     */
    fun escolherTempo(tempo: TempoParaBloquear) {
        if (!_uiState.value.tempoHabilitado) return
        if (tempo.millis > _uiState.value.tempoParaBloquear.millis) {
            pedirConfirmacaoPara { preferenciasRepository.definirTempoParaBloquear(tempo) }
            return
        }
        viewModelScope.launch {
            try {
                preferenciasRepository.definirTempoParaBloquear(tempo)
            } catch (erro: IOException) {
                Timber.e(erro, "evento=privacidade_tempo_nao_gravado esperado=%s", tempo.name)
            }
        }
    }

    /** A pessoa pode ter ido aos Ajustes criar ou remover o bloqueio de tela. */
    fun reavaliarBloqueioDeTela() {
        _uiState.update { it.copy(semBloqueioDeTela = autenticador.semBloqueioDeTela()) }
    }

    fun toggleOcultarRecentes(habilitado: Boolean) {
        viewModelScope.launch {
            preferenciasRepository.definirOcultarRecentes(habilitado)
        }
    }

    fun toggleBloquearCaptura(habilitado: Boolean) {
        viewModelScope.launch {
            preferenciasRepository.definirBloquearCaptura(habilitado)
        }
    }

    fun exportarDados(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExportando = true) }
            val resultado = context.contentResolver.openOutputStream(uri)?.use { stream ->
                exportarDadosUseCase.executar(stream)
            } ?: Result.failure(IllegalStateException("Não foi possível abrir o destino do arquivo"))

            resultado.onFailure { Timber.e(it, "Erro ao exportar dados LGPD") }
            _uiState.update { it.copy(isExportando = false) }
        }
    }

    // ════════════════════════════════════════════════════════════════
    // EXCLUSÃO DE CONTA (LGPD Art. 17)
    // ════════════════════════════════════════════════════════════════

    fun abrirDialogExclusao() {
        _uiState.update { it.copy(mostrarDialogExclusao = true, textoConfirmacao = "", erroExclusao = null) }
    }

    fun fecharDialogExclusao() {
        // A exclusão não pode ser interrompida: o diálogo (voltar, toque fora, Cancelar) fica aberto.
        if (_uiState.value.isExcluindo) return
        _uiState.update { it.copy(mostrarDialogExclusao = false, textoConfirmacao = "", erroExclusao = null) }
    }

    fun atualizarTextoConfirmacao(texto: String) {
        _uiState.update { it.copy(textoConfirmacao = texto) }
    }

    fun excluirConta() {
        if (!_uiState.value.confirmacaoValida) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExcluindo = true, erroExclusao = null) }
            // Aviso e ida ao início ficam com o repositório e a raiz: esta tela pode já não existir.
            authRepository.excluirConta().fold(
                onSuccess = {
                    _uiState.update { it.copy(isExcluindo = false, mostrarDialogExclusao = false) }
                },
                onFailure = { e ->
                    Timber.e(e, "Erro ao excluir conta")
                    _uiState.update {
                        it.copy(
                            isExcluindo = false,
                            erroExclusao = context.getString(R.string.config_erro_ao_excluir_conta_tente_novamente)
                        )
                    }
                }
            )
        }
    }
}
