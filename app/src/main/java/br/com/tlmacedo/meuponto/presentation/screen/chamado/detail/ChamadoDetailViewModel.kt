package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageResult
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.domain.usecase.chamado.ExportarPacoteChamadoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.chamado.ExportarRespostaChamadoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.chamado.ImportarRespostaChamadoUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class ChamadoDetailViewModel @Inject constructor(
    private val chamadoRepository: ChamadoRepository,
    private val importarRespostaChamadoUseCase: ImportarRespostaChamadoUseCase,
    private val exportarRespostaChamadoUseCase: ExportarRespostaChamadoUseCase,
    private val exportarPacoteChamadoUseCase: ExportarPacoteChamadoUseCase,
    private val chamadoSyncRepository: ChamadoSyncRepository,
    private val chamadoSyncScheduler: ChamadoSyncScheduler,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val chamadoId: Long = savedStateHandle[MeuPontoDestinations.ARG_CHAMADO_ID] ?: -1L
    private val respostaUriInicial: String? =
        savedStateHandle[MeuPontoDestinations.ARG_RESPOSTA_URI]

    private val _uiState = MutableStateFlow<ChamadoDetailUiState>(ChamadoDetailUiState.Loading)
    val uiState: StateFlow<ChamadoDetailUiState> = _uiState.asStateFlow()

    private val _importState = MutableStateFlow(ChamadoImportState())
    val importState: StateFlow<ChamadoImportState> = _importState.asStateFlow()

    private val _exportState = MutableStateFlow(ChamadoExportState())
    val exportState: StateFlow<ChamadoExportState> = _exportState.asStateFlow()

    private val _sincronizando = MutableStateFlow(false)
    val sincronizando: StateFlow<Boolean> = _sincronizando.asStateFlow()

    private val _sincronizarErro = MutableStateFlow<String?>(null)
    val sincronizarErro: StateFlow<String?> = _sincronizarErro.asStateFlow()

    /** Operações da outbox aguardando envio — alimenta o contador do card de sync. */
    val pendenciasSync: StateFlow<Int> = chamadoSyncRepository.observarPendentes(chamadoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val chamadoVinculadoOnline: Boolean
        get() = chamadoSyncRepository.habilitado &&
                (uiState.value as? ChamadoDetailUiState.Success)?.chamado?.remoteId != null

    init {
        loadChamadoDetails()
        // A tela pode ser aberta diretamente por deep link ou notificação, sem
        // passar pela lista. O trabalho único evita duplicidade caso outro ponto
        // do app já tenha solicitado o mesmo ciclo.
        chamadoSyncScheduler.agendarSyncImediato()
        // A varredura periódica ignora chamados já RESOLVIDO/CANCELADO, então
        // esses nunca teriam metricasJson atualizado sem essa busca pontual.
        if (chamadoId != -1L) {
            viewModelScope.launch {
                chamadoSyncRepository.sincronizarMetricasAgora(chamadoId)
            }
        }
        respostaUriInicial
            ?.takeIf { it.isNotBlank() }
            ?.let { onArquivoRespostaSelecionado(Uri.parse(it)) }
    }

    private fun loadChamadoDetails() {
        if (chamadoId == -1L) {
            _uiState.value = ChamadoDetailUiState.Error("ID do chamado inválido.")
            return
        }

        viewModelScope.launch {
            combine(
                chamadoRepository.observarPorId(chamadoId),
                chamadoRepository.observarHistorico(chamadoId)
            ) { chamado, historico ->
                if (chamado == null) {
                    ChamadoDetailUiState.Error("Chamado não encontrado.")
                } else {
                    ChamadoDetailUiState.Success(chamado, historico)
                }
            }.catch { e ->
                Timber.e(e, "Erro ao carregar detalhes do chamado")
                _uiState.value =
                    ChamadoDetailUiState.Error("Erro ao carregar detalhes: ${e.localizedMessage}")
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    // ── Importação ────────────────────────────────────────────────────────────

    /**
     * Passo 1: lê o ZIP e pré-visualiza o que mudará. Exibe dialog de confirmação.
     */
    fun onArquivoRespostaSelecionado(uri: Uri) {
        viewModelScope.launch {
            _importState.update { it.copy(processando = true, erro = null, previa = null, avisoDivergenciaNome = null) }
            val resultado = withContext(Dispatchers.IO) {
                importarRespostaChamadoUseCase.parsear(uri)
            }
            resultado
                .onSuccess { previa ->
                    // Verificar se o nome do usuário no manifest bate com o registrado localmente
                    val chamado = withContext(Dispatchers.IO) {
                        chamadoRepository.buscarPorId(chamadoId)
                    }
                    val aviso = if (
                        chamado != null &&
                        previa.usuarioNomeManifest != null &&
                        chamado.usuarioNome.isNotBlank() &&
                        !chamado.usuarioNome.equals(previa.usuarioNomeManifest, ignoreCase = true)
                    ) {
                        "Atenção: o nome no arquivo de retorno (\"${previa.usuarioNomeManifest}\") " +
                            "é diferente do registrado neste dispositivo (\"${chamado.usuarioNome}\"). " +
                            "Se você reconhece este chamado, pode continuar a importação normalmente."
                    } else null

                    _importState.update { it.copy(processando = false, previa = previa, avisoDivergenciaNome = aviso) }
                }
                .onFailure { e ->
                    Timber.e(e, "Erro ao parsear resposta de chamado")
                    _importState.update {
                        it.copy(
                            processando = false,
                            erro = e.message ?: "Não foi possível ler o arquivo de resposta. Verifique se o arquivo está completo e tente novamente."
                        )
                    }
                }
        }
    }

    /**
     * Passo 2: usuário confirmou — valida tokenSync no BD e aplica as mudanças.
     */
    fun onConfirmarImportacao() {
        val previa = _importState.value.previa ?: return
        viewModelScope.launch {
            _importState.update { it.copy(processando = true, previa = null) }
            val resultado = withContext(Dispatchers.IO) {
                importarRespostaChamadoUseCase.aplicar(chamadoId, previa)
            }
            resultado
                .onSuccess {
                    _importState.update { it.copy(processando = false, sucesso = true) }
                }
                .onFailure { e ->
                    Timber.e(e, "Erro ao aplicar resposta de chamado")
                    _importState.update {
                        it.copy(
                            processando = false,
                            erro = e.message ?: "Ocorreu um erro ao importar a resposta. Tente novamente ou entre em contato com o suporte."
                        )
                    }
                }
        }
    }

    fun onCancelarChamado(
        motivo: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    chamadoSyncRepository
                        .enfileirarCancelamento(
                            chamadoLocalId = chamadoId,
                            motivo = motivo,
                        )
                }

                chamadoSyncScheduler
                    .agendarSyncImediato()
            }.onFailure { error ->
                Timber.e(
                    error,
                    "Falha ao solicitar cancelamento do chamado"
                )
            }
        }
    }

    /** Usuário cancelou o dialog de confirmação. */
    fun onCancelarImportacao() {
        _importState.update { ChamadoImportState() }
    }

    /** Limpa estado de mensagem após exibição. */
    fun onImportacaoMensagemLida() {
        _importState.update { it.copy(sucesso = false, erro = null) }
    }

    // ── Exportação de resposta (AGUARDANDO_USUARIO) ────────────────────────────

    /**
     * Cria um ZIP de resposta do usuário quando o status é [StatusChamado.AGUARDANDO_USUARIO].
     *
     * @param descricao    Informações adicionais fornecidas pelo usuário
     * @param novosAnexos  URIs de novos arquivos a incluir
     */
    fun onExportarResposta(descricao: String, novosAnexos: List<Uri> = emptyList()) {
        viewModelScope.launch {
            // Chamado vinculado ao backend: o complemento sobe automaticamente
            // como mensagem (outbox), sem exportar/compartilhar ZIP.
            if (chamadoVinculadoOnline && novosAnexos.isEmpty()) {
                _exportState.update { it.copy(processando = true, erro = null, mensagem = null) }
                withContext(Dispatchers.IO) {
                    chamadoSyncRepository.enfileirarMensagem(chamadoId, descricao)
                    chamadoRepository.atualizarStatus(
                        chamadoId = chamadoId,
                        novoStatus = StatusChamado.RESPONDIDO_PELO_USUARIO,
                        mensagem = "RESPOSTA_USUARIO: $descricao"
                    )
                }
                chamadoSyncScheduler.agendarSyncImediato()
                _exportState.update {
                    it.copy(
                        processando = false,
                        mensagem = "Resposta registrada. Envio automático à equipe em andamento."
                    )
                }
                return@launch
            }

            _exportState.update {
                it.copy(
                    processando = true,
                    erro = null,
                    mensagem = null,
                    pendingSharePackage = null
                )
            }
            val resultado = withContext(Dispatchers.IO) {
                exportarRespostaChamadoUseCase.executar(chamadoId, descricao, novosAnexos)
            }
            resultado
                .onSuccess { pacote ->
                    _exportState.update {
                        it.copy(
                            processando = false,
                            pendingSharePackage = pacote,
                            ultimaRespostaUsuario = pacote
                        )
                    }
                }
                .onFailure { e ->
                    Timber.e(e, "Erro ao exportar resposta de chamado")
                    _exportState.update {
                        it.copy(
                            processando = false,
                            erro = e.message ?: "Erro ao gerar o arquivo de resposta."
                        )
                    }
                }
        }
    }

    fun onGerarPacoteAtual(compartilharAoGerar: Boolean = false) {
        viewModelScope.launch {
            _exportState.update {
                it.copy(
                    processando = true,
                    erro = null,
                    mensagem = null,
                    pendingSharePackage = null
                )
            }
            val resultado = withContext(Dispatchers.IO) {
                exportarPacoteChamadoUseCase.executar(chamadoId)
            }
            resultado
                .onSuccess { pacote ->
                    _exportState.update {
                        it.copy(
                            processando = false,
                            pendingSharePackage = if (compartilharAoGerar) pacote else null,
                            ultimoPacoteChamado = pacote
                        )
                    }
                }
                .onFailure { e ->
                    Timber.e(e, "Erro ao gerar pacote atual de chamado")
                    _exportState.update {
                        it.copy(
                            processando = false,
                            erro = e.message ?: "Erro ao gerar o pacote do chamado."
                        )
                    }
                }
        }
    }

    fun onCompartilharPacoteAtual() {
        val pacoteDisponivel = _exportState.value.ultimoPacoteChamado
        if (pacoteDisponivel != null) {
            _exportState.update {
                it.copy(
                    pendingSharePackage = pacoteDisponivel,
                    erro = null,
                    mensagem = null
                )
            }
            return
        }

        onGerarPacoteAtual(compartilharAoGerar = true)
    }

    fun onCompartilharUltimaRespostaUsuario() {
        val pacoteDisponivel = _exportState.value.ultimaRespostaUsuario
        if (pacoteDisponivel != null) {
            _exportState.update {
                it.copy(
                    pendingSharePackage = pacoteDisponivel,
                    erro = null,
                    mensagem = null
                )
            }
            return
        }

        _exportState.update {
            it.copy(
                erro = "Nenhuma revisão do usuário está pronta para compartilhar. Gere uma nova resposta primeiro."
            )
        }
    }

    fun onMarcarComoEnviadoParaEquipe() {
        viewModelScope.launch {
            val chamadoAtual = (uiState.value as? ChamadoDetailUiState.Success)?.chamado
                ?: withContext(Dispatchers.IO) { chamadoRepository.buscarPorId(chamadoId) }
            if (chamadoAtual?.status != StatusChamado.PACOTE_EXPORTADO) {
                _exportState.update {
                    it.copy(mensagem = "Este chamado só pode ser marcado como enviado após a geração do pacote.")
                }
                return@launch
            }

            _exportState.update { it.copy(processando = true, erro = null, mensagem = null) }
            val resultado = withContext(Dispatchers.IO) {
                chamadoRepository.atualizarStatus(
                    chamadoId = chamadoId,
                    novoStatus = StatusChamado.ENVIADO_PARA_EQUIPE,
                    mensagem = "PACOTE_ENVIADO_PARA_EQUIPE: usuário confirmou que o pacote foi enviado para a equipe."
                )
            }
            resultado
                .onSuccess {
                    _exportState.update {
                        it.copy(
                            processando = false,
                            mensagem = "Chamado marcado como enviado para a equipe."
                        )
                    }
                }
                .onFailure { e ->
                    Timber.e(e, "Erro ao marcar chamado como enviado para equipe")
                    _exportState.update {
                        it.copy(
                            processando = false,
                            erro = e.message ?: "Erro ao atualizar o status do chamado."
                        )
                    }
                }
        }
    }

    fun onFecharChamadoResolvido() {
        viewModelScope.launch {
            val chamadoAtual = (uiState.value as? ChamadoDetailUiState.Success)?.chamado

            if (chamadoAtual?.status != StatusChamado.AGUARDANDO_VALIDACAO_USUARIO) {
                _importState.update {
                    it.copy(
                        processando = false,
                        erro = "Só é possível fechar o chamado depois que a versão com a solução estiver instalada e aguardando teste."
                    )
                }
                return@launch
            }

            val versaoMinimaSolucao = chamadoAtual.solucaoDisponivelVersionCode
            val versaoAtualInstalada = BuildConfig.VERSION_CODE

            if (versaoMinimaSolucao != null && versaoAtualInstalada < versaoMinimaSolucao) {
                val versaoNome = chamadoAtual.solucaoDisponivelVersionName
                val descricaoVersao = if (!versaoNome.isNullOrBlank()) {
                    "$versaoNome (code $versaoMinimaSolucao)"
                } else {
                    "code $versaoMinimaSolucao"
                }

                _importState.update {
                    it.copy(
                        processando = false,
                        erro = "A solução deste chamado está prevista para a versão $descricaoVersao. Sua versão atual ainda não contém essa correção. Atualize o aplicativo antes de testar."
                    )
                }
                return@launch
            }

            _importState.update { it.copy(processando = true, erro = null) }
            val resultado = withContext(Dispatchers.IO) {
                chamadoRepository.atualizarStatus(
                    chamadoId = chamadoId,
                    novoStatus = StatusChamado.RESOLVIDO,
                    mensagem = "USUARIO_CONFIRMOU_RESOLUCAO: usuário testou a versão corrigida e confirmou que o chamado foi resolvido."
                )
            }
            resultado
                .onSuccess {
                    if (chamadoVinculadoOnline) {
                        withContext(Dispatchers.IO) {
                            chamadoSyncRepository.enfileirarValidacao(
                                chamadoLocalId = chamadoId,
                                resolvido = true,
                                comentario = "Usuário confirmou a resolução após instalar a versão corrigida."
                            )
                        }
                        chamadoSyncScheduler.agendarSyncImediato()
                    }
                    _importState.update { it.copy(processando = false, sucesso = true) }
                }
                .onFailure { e ->
                    Timber.e(e, "Erro ao fechar chamado resolvido")
                    _importState.update {
                        it.copy(
                            processando = false,
                            erro = e.message ?: "Erro ao fechar o chamado."
                        )
                    }
                }
        }
    }

    fun onMarcarNaoResolveu() {
        viewModelScope.launch {
            val chamadoAtual = (uiState.value as? ChamadoDetailUiState.Success)?.chamado

            if (chamadoAtual?.status != StatusChamado.AGUARDANDO_VALIDACAO_USUARIO) {
                return@launch
            }

            _importState.update { it.copy(processando = true, erro = null) }
            val resultado = withContext(Dispatchers.IO) {
                chamadoRepository.atualizarStatus(
                    chamadoId = chamadoId,
                    novoStatus = StatusChamado.REABERTO,
                    mensagem = "USUARIO_INFORMOU_NAO_RESOLVIDO: usuário testou a versão corrigida e informou que o problema persiste."
                )
            }
            resultado
                .onSuccess {
                    if (chamadoVinculadoOnline) {
                        withContext(Dispatchers.IO) {
                            chamadoSyncRepository.enfileirarValidacao(
                                chamadoLocalId = chamadoId,
                                resolvido = false,
                                comentario = "Usuário testou a versão corrigida e o problema persiste."
                            )
                        }
                        chamadoSyncScheduler.agendarSyncImediato()
                    }
                    _importState.update { it.copy(processando = false) }
                }
                .onFailure { e ->
                    Timber.e(e, "Erro ao marcar como não resolvido")
                    _importState.update {
                        it.copy(
                            processando = false,
                            erro = e.message ?: "Erro ao reabrir o chamado."
                        )
                    }
                }
        }
    }

    /**
     * Força o envio imediato deste chamado, chamando o repositório de sync
     * diretamente (em vez de só enfileirar um WorkManager job) — assim o clique
     * tem efeito visível na hora: progressbar enquanto roda, e a lista/detalhe
     * atualizam via Flow assim que a operação terminar. Enfileirar via
     * [ChamadoSyncScheduler.agendarSyncImediato] sozinho não bastava: com
     * `ExistingWorkPolicy.KEEP`, um job já pendente (ex.: do polling periódico)
     * fazia o clique não ter efeito nenhum, sem nenhum feedback ao usuário.
     */
    fun onSincronizarAgora() {
        if (_sincronizando.value) return
        _sincronizando.value = true
        _sincronizarErro.value = null
        viewModelScope.launch {
            try {
                val resultadoEnvio = chamadoSyncRepository.processarOutbox()
                val resultadoVerificacao =
                    chamadoSyncRepository.executarResyncCompletoSeNecessario()

                val erro =
                    resultadoEnvio.exceptionOrNull() ?: resultadoVerificacao.exceptionOrNull()
                if (erro != null) {
                    Timber.w(erro, "Falha ao forçar sincronização do chamado %d", chamadoId)
                    _sincronizarErro.value =
                        "Não foi possível sincronizar agora. Tentaremos novamente automaticamente."
                }
            } finally {
                _sincronizando.value = false
            }
        }
        // Mantém o agendamento periódico coerente (ex.: reagenda o polling se
        // ainda houver pendência após esta tentativa manual).
        chamadoSyncScheduler.agendarSyncImediato()
    }

    fun onSincronizarErroLido() {
        _sincronizarErro.value = null
    }

    /** Limpa estado após compartilhar o pacote exportado. */
    fun onExportacaoMensagemLida() {
        _exportState.update { it.copy(pendingSharePackage = null, erro = null, mensagem = null) }
    }
}

sealed class ChamadoDetailUiState {
    object Loading : ChamadoDetailUiState()
    data class Success(val chamado: Chamado, val historico: List<HistoricoChamado>) :
        ChamadoDetailUiState()
    data class Error(val message: String) : ChamadoDetailUiState()
}

/**
 * Estado da importação de resposta.
 *
 * @param processando          Operação em andamento (parse ou aplicação)
 * @param previa               Dados parseados aguardando confirmação do usuário (exibe dialog)
 * @param sucesso              Importação concluída com sucesso
 * @param erro                 Mensagem de erro a exibir
 * @param avisoDivergenciaNome Aviso (não bloqueante) quando o nome do usuário no manifest
 *                             diverge do nome registrado localmente no dispositivo.
 */
data class ChamadoImportState(
    val processando: Boolean = false,
    val previa: RespostaChamado? = null,
    val sucesso: Boolean = false,
    val erro: String? = null,
    val avisoDivergenciaNome: String? = null
)

/**
 * Estado da exportação de resposta do usuário.
 *
 * @param processando  ZIP sendo gerado
 * @param pacote       ZIP pronto para compartilhar (exibe chooser)
 * @param erro         Mensagem de erro a exibir
 */
data class ChamadoExportState(
    val processando: Boolean = false,
    val pendingSharePackage: ChamadoPackageResult? = null,
    val ultimoPacoteChamado: ChamadoPackageResult? = null,
    val ultimaRespostaUsuario: ChamadoPackageResult? = null,
    val erro: String? = null,
    val mensagem: String? = null
)
