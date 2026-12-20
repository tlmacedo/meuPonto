// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/form/AusenciaFormViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.AtualizarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.CriarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoAtualizarAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoCriarAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.CalcularMetadataFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.feriado.VerificarDiaEspecialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.DescansoOuFeriadoProvider
import br.com.tlmacedo.meuponto.domain.usecase.ferias.MENSAGEM_CONFIRMAR_INICIO_PROXIMO_DESCANSO
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ObterCiclosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegistrarFeriasNoCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegrasFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ResultadoRegistroFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ResultadoVinculo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.VincularFeriasAoCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.SalvarImagemAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiEvent
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * ViewModel do formulário de ausência.
 *
 * @author Thiago
 * @since 4.0.0
 * @updated 5.8.0 - Lógica de ciclos e saldos de férias aprimorada
 */
@HiltViewModel
class AusenciaFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    val ausenciaRepository: AusenciaRepository,
    private val criarAusenciaUseCase: CriarAusenciaUseCase,
    private val atualizarAusenciaUseCase: AtualizarAusenciaUseCase,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val calcularMetadataFeriasUseCase: CalcularMetadataFeriasUseCase,
    private val photoCaptureManager: br.com.tlmacedo.meuponto.util.foto.PhotoCaptureManager,
    val verificarDiaEspecialUseCase: VerificarDiaEspecialUseCase,
    private val salvarImagemAusenciaUseCase: SalvarImagemAusenciaUseCase,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val agendarLembretesUseCase: AgendarLembretesUseCase,
    private val obterCiclosFeriasUseCase: ObterCiclosFeriasUseCase,
    private val registrarFeriasNoCicloUseCase: RegistrarFeriasNoCicloUseCase,
    private val vincularFeriasAoCicloUseCase: VincularFeriasAoCicloUseCase,
    private val descansoOuFeriadoProvider: DescansoOuFeriadoProvider
) : ViewModel() {

    private val ausenciaId: Long = savedStateHandle.get<Long>("ausenciaId") ?: 0L
    private val tipoInicial: String? = savedStateHandle.get<String>("tipo")
    private val dataInicial: String? = savedStateHandle.get<String>("data")

    private val _uiState = MutableStateFlow(AusenciaFormUiState())
    val uiState: StateFlow<AusenciaFormUiState> = _uiState.asStateFlow()

    /** Ausência como está gravada (edição): base para saber se algo relevante para férias mudou. */
    private var ausenciaOriginal: Ausencia? = null

    /** Ids das férias que o hub mostra como "sem ciclo" (lidos junto dos ciclos). */
    private var idsFeriasSemCiclo: Set<Long> = emptySet()

    /** Emprego ativo ao abrir o formulário; a ausência editada pode ser de outro emprego. */
    private var empregoAtivo: Emprego? = null

    private val _uiEvent = MutableSharedFlow<AusenciaFormUiEvent>()
    val uiEvent: SharedFlow<AusenciaFormUiEvent> = _uiEvent.asSharedFlow()

    init {
        inicializar()
    }

    private fun inicializar() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val resultadoEmprego = obterEmpregoAtivoUseCase()
            if (resultadoEmprego is ObterEmpregoAtivoUseCase.Resultado.Sucesso) {
                val emp = resultadoEmprego.emprego
                empregoAtivo = emp
                val dataInicioTrabalho = emp.dataInicioTrabalho

                if (ausenciaId > 0) {
                    carregarAusencia(ausenciaId, emp)
                } else {
                    val tipo = tipoInicial?.let {
                        runCatching { TipoAusencia.valueOf(it) }.getOrNull()
                    } ?: TipoAusencia.Ferias

                    val data = dataInicial?.let {
                        runCatching { LocalDate.parse(it) }.getOrNull()
                    } ?: LocalDate.now()

                    _uiState.update {
                        it.copy(
                            empregoId = emp.id,
                            dataInicioTrabalho = dataInicioTrabalho,
                            empregoApelido = emp.apelido,
                            empregoLogo = emp.logo,
                            tipo = tipo,
                            dataInicio = data,
                            dataFim = data,
                            isEdicao = false,
                            isLoading = false
                        )
                    }
                    if (tipo == TipoAusencia.Ferias) {
                        // Com admissão, o ciclo sugerido preenche o período aquisitivo antes dos metadados.
                        carregarCiclosFerias()
                        atualizarMetadataFerias(data)
                    }
                    if (tipo.usaIntervaloHoras) {
                        carregarInfoDia(data)
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        erro = "Nenhum emprego ativo encontrado"
                    )
                }
            }
        }
    }

    /**
     * Carrega os ciclos reais do emprego (só os não ignorados) quando o tipo é Férias e há admissão.
     * Novo gozo: mantém o ciclo já escolhido ou sugere o primeiro com saldo e usa as datas dele como
     * período aquisitivo. Edição: só reflete o ciclo do vínculo persistido; nunca troca o vínculo.
     * Falha na leitura não derruba o formulário: ele volta às datas manuais de período aquisitivo.
     */
    private suspend fun carregarCiclosFerias() {
        val atual = _uiState.value
        if (atual.tipo != TipoAusencia.Ferias || atual.empregoId <= 0) return
        // Ausência do emprego ativo sem admissão: não há ciclos. De outro emprego, a admissão vem da visão.
        val doEmpregoAtivo = atual.empregoId == empregoAtivo?.id
        if (doEmpregoAtivo && atual.dataInicioTrabalho == null) return

        val visao = try {
            obterCiclosFeriasUseCase(atual.empregoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Não foi possível carregar os ciclos de férias no formulário")
            null
        }
        val ciclos = visao?.ciclos.orEmpty().filter { !it.ciclo.estaIgnorado }
        // Mesmo critério do hub: sem vínculo ou vínculo com ciclo que não existe mais.
        idsFeriasSemCiclo = visao?.feriasSemCiclo.orEmpty().map { it.id }.toSet()

        _uiState.update { s ->
            // A admissão é a do emprego da própria ausência (várias admissões possíveis).
            val comAdmissao = if (visao != null) s.copy(dataInicioTrabalho = visao.admissao) else s
            comAdmissao.comCiclos(ciclos)
        }
        atualizarValidacaoCiclo()
    }

    /** Aplica os [ciclos] lidos: escolhe o ciclo exibido/sugerido e, em novo gozo, usa as datas dele. */
    private fun AusenciaFormUiState.comCiclos(ciclos: List<CicloComSaldo>): AusenciaFormUiState {
        val mesmoCicloDaSelecao = cicloSelecionado?.let { sel ->
            ciclos.firstOrNull { it.ciclo.inicioAquisitivo == sel.ciclo.inicioAquisitivo }
        }
        val selecionado = if (isEdicao) {
            periodoAquisitivoId?.let { id -> ciclos.firstOrNull { it.ciclo.id == id } } ?: mesmoCicloDaSelecao
        } else {
            mesmoCicloDaSelecao ?: ciclos.firstOrNull { it.saldo.restante > 0 }
        }
        val comCiclos = copy(ciclosDisponiveis = ciclos, cicloSelecionado = selecionado)
        val comDatas = if (!isEdicao && selecionado != null) comCiclos.comDatasDoCiclo(selecionado) else comCiclos
        return comDatas.copy(podeVincular = podeVincular(comDatas))
    }

    /**
     * Só férias já gravadas como férias, "sem ciclo" (sem vínculo ou com vínculo para um ciclo que não
     * existe mais, como no hub) e com ciclos para escolher.
     */
    private fun podeVincular(s: AusenciaFormUiState): Boolean =
        s.isEdicao && s.tipo == TipoAusencia.Ferias && ausenciaOriginal?.tipo == TipoAusencia.Ferias &&
            s.ciclosDisponiveis.isNotEmpty() && (s.periodoAquisitivoId == null || s.id in idsFeriasSemCiclo)

    private fun AusenciaFormUiState.comDatasDoCiclo(ciclo: CicloComSaldo) = copy(
        dataInicioPeriodoAquisitivo = ciclo.ciclo.inicioAquisitivo,
        dataFimPeriodoAquisitivo = ciclo.ciclo.fimAquisitivo
    )

    private suspend fun carregarAusencia(id: Long, empregoAtivo: Emprego) {
        val ausencia = ausenciaRepository.buscarPorId(id)

        if (ausencia != null) {
            ausenciaOriginal = ausencia
            // Ausência de outro emprego: a admissão só é conhecida depois de ler os ciclos dele.
            val dataInicioTrabalho = empregoAtivo.dataInicioTrabalho.takeIf { ausencia.empregoId == empregoAtivo.id }
            _uiState.update {
                AusenciaFormUiState.fromAusencia(ausencia).copy(
                    salvo = ausencia,
                    isLoading = false,
                    dataInicioTrabalho = dataInicioTrabalho
                )
            }
            if (ausencia.tipo == TipoAusencia.Ferias) {
                carregarCiclosFerias()
                atualizarMetadataFerias(ausencia.dataInicio)
            }
            if (ausencia.tipo.usaIntervaloHoras) {
                carregarInfoDia(ausencia.dataInicio)
            }
        } else {
            _uiState.update { it.copy(isLoading = false, erro = "Ausência não encontrada") }
        }
    }

    fun onAction(action: AusenciaFormAction) {
        when (action) {
            is AusenciaFormAction.SelecionarTipo -> selecionarTipo(action.tipo)
            is AusenciaFormAction.AbrirTipoSelector -> {
                _uiState.update { it.copy(showTipoSelector = true) }
            }

            is AusenciaFormAction.FecharTipoSelector -> {
                _uiState.update { it.copy(showTipoSelector = false) }
            }

            is AusenciaFormAction.SelecionarTipoFolga -> {
                _uiState.update { it.copy(tipoFolga = action.tipoFolga) }
            }

            is AusenciaFormAction.SelecionarModoPeriodo -> {
                _uiState.update { it.copy(modoPeriodo = action.modo) }
                atualizarValidacaoCiclo()
            }

            is AusenciaFormAction.SelecionarDataInicio -> selecionarDataInicio(action.data)
            is AusenciaFormAction.SelecionarDataFim -> selecionarDataFim(action.data)
            is AusenciaFormAction.AtualizarQuantidadeDias -> {
                val dias = action.dias.coerceIn(1, 365)
                _uiState.update { it.copy(quantidadeDias = dias) }
                if (_uiState.value.tipo == TipoAusencia.Ferias) {
                    atualizarMetadataFerias()
                    atualizarValidacaoCiclo()
                }
            }

            is AusenciaFormAction.AbrirDatePickerInicio -> {
                _uiState.update { it.copy(showDatePickerInicio = true) }
            }

            is AusenciaFormAction.FecharDatePickerInicio -> {
                _uiState.update { it.copy(showDatePickerInicio = false) }
            }

            is AusenciaFormAction.AbrirDatePickerFim -> {
                _uiState.update { it.copy(showDatePickerFim = true) }
            }

            is AusenciaFormAction.FecharDatePickerFim -> {
                _uiState.update { it.copy(showDatePickerFim = false) }
            }

            is AusenciaFormAction.SelecionarHoraInicio -> {
                _uiState.update { it.copy(horaInicio = action.hora, showTimePickerInicio = false) }
            }

            is AusenciaFormAction.AtualizarDuracaoDeclaracao -> {
                _uiState.update { state ->
                    val novoState = state.copy(
                        duracaoDeclaracaoHoras = action.horas.coerceIn(0, 12),
                        duracaoDeclaracaoMinutos = action.minutos.coerceIn(0, 59),
                        showDuracaoDeclaracaoPicker = false
                    )
                    when {
                        novoState.abonoAutoCompletar -> recalcularAbonoAuto(novoState)
                        novoState.duracaoAbonoTotalMinutos > novoState.duracaoDeclaracaoTotalMinutos ->
                            novoState.copy(duracaoAbonoHoras = action.horas, duracaoAbonoMinutos = action.minutos)
                        else -> novoState
                    }
                }
            }

            is AusenciaFormAction.ToggleAbonoAutoCompletar -> {
                _uiState.update { state ->
                    val novoAuto = !state.abonoAutoCompletar
                    val novoState = state.copy(abonoAutoCompletar = novoAuto)
                    if (novoAuto) recalcularAbonoAuto(novoState) else novoState
                }
            }

            is AusenciaFormAction.AtualizarDuracaoAbono -> {
                _uiState.update { state ->
                    val novasHoras = action.horas.coerceIn(0, 12)
                    val novosMinutos = action.minutos.coerceIn(0, 59)
                    val totalAbono = novasHoras * 60 + novosMinutos
                    val totalDeclaracao = state.duracaoDeclaracaoTotalMinutos

                    if (totalAbono <= totalDeclaracao) {
                        state.copy(
                            duracaoAbonoHoras = novasHoras,
                            duracaoAbonoMinutos = novosMinutos,
                            showDuracaoAbonoPicker = false
                        )
                    } else {
                        state.copy(
                            erro = "O tempo de abono não pode ser maior que a duração da declaração",
                            showDuracaoAbonoPicker = false
                        )
                    }
                }
            }

            is AusenciaFormAction.AbrirTimePickerInicio -> {
                _uiState.update { it.copy(showTimePickerInicio = true) }
            }

            is AusenciaFormAction.FecharTimePickerInicio -> {
                _uiState.update { it.copy(showTimePickerInicio = false) }
            }

            is AusenciaFormAction.AbrirDuracaoDeclaracaoPicker -> {
                _uiState.update { it.copy(showDuracaoDeclaracaoPicker = true) }
            }

            is AusenciaFormAction.FecharDuracaoDeclaracaoPicker -> {
                _uiState.update { it.copy(showDuracaoDeclaracaoPicker = false) }
            }

            is AusenciaFormAction.AbrirDuracaoAbonoPicker -> {
                _uiState.update { it.copy(showDuracaoAbonoPicker = true) }
            }

            is AusenciaFormAction.FecharDuracaoAbonoPicker -> {
                _uiState.update { it.copy(showDuracaoAbonoPicker = false) }
            }

            is AusenciaFormAction.SelecionarDataInicioPeriodoAquisitivo -> {
                _uiState.update {
                    it.copy(
                        dataInicioPeriodoAquisitivo = action.data,
                        showDatePickerInicioPeriodoAquisitivo = false
                    )
                }
                atualizarMetadataFerias(_uiState.value.dataInicio)
            }

            is AusenciaFormAction.SelecionarDataFimPeriodoAquisitivo -> {
                _uiState.update {
                    it.copy(
                        dataFimPeriodoAquisitivo = action.data,
                        showDatePickerFimPeriodoAquisitivo = false
                    )
                }
                atualizarMetadataFerias(_uiState.value.dataInicio)
            }

            is AusenciaFormAction.SelecionarCicloFerias -> selecionarCicloFerias(action.ciclo)
            is AusenciaFormAction.VincularAoCiclo -> vincular(action.ciclo)

            is AusenciaFormAction.AbrirDatePickerInicioPeriodoAquisitivo -> {
                _uiState.update { it.copy(showDatePickerInicioPeriodoAquisitivo = true) }
            }

            is AusenciaFormAction.FecharDatePickerInicioPeriodoAquisitivo -> {
                _uiState.update { it.copy(showDatePickerInicioPeriodoAquisitivo = false) }
            }

            is AusenciaFormAction.AbrirDatePickerFimPeriodoAquisitivo -> {
                _uiState.update { it.copy(showDatePickerFimPeriodoAquisitivo = true) }
            }

            is AusenciaFormAction.FecharDatePickerFimPeriodoAquisitivo -> {
                _uiState.update { it.copy(showDatePickerFimPeriodoAquisitivo = false) }
            }

            is AusenciaFormAction.AtualizarDescricao -> {
                _uiState.update { it.copy(descricao = action.descricao) }
            }

            is AusenciaFormAction.AtualizarObservacao -> {
                _uiState.update { it.copy(observacao = action.observacao) }
            }

            is AusenciaFormAction.AtualizarPeriodoAquisitivo -> {
                _uiState.update { it.copy(periodoAquisitivo = action.periodo) }
            }

            is AusenciaFormAction.ToggleContadorFerias -> {
                _uiState.update { state ->
                    /*
                     * O contador é opt-in e só faz sentido para férias futuras.
                     * A validação também é repetida em toAusencia/use case para
                     * evitar persistência inválida por caminhos alternativos.
                     */
                    state.copy(
                        exibirContadorFerias = action.enabled &&
                                state.tipo == TipoAusencia.Ferias &&
                                state.dataInicio.isAfter(LocalDate.now())
                    )
                }
            }

            is AusenciaFormAction.SelecionarImagem -> {
                _uiState.update {
                    it.copy(
                        imagemUri = action.uri,
                        imagemNome = action.nome,
                        showImagePicker = false
                    )
                }
            }

            is AusenciaFormAction.RemoverImagem -> {
                _uiState.update { it.copy(imagemUri = null, imagemNome = null) }
            }

            is AusenciaFormAction.AbrirImagePicker -> {
                _uiState.update { it.copy(showImagePicker = true) }
            }

            is AusenciaFormAction.FecharImagePicker -> {
                _uiState.update { it.copy(showImagePicker = false) }
            }

            is AusenciaFormAction.AbrirCamera -> {
                viewModelScope.launch {
                    val uri = photoCaptureManager.prepareForCameraCapture()
                    _uiState.update { it.copy(showImagePicker = false) }
                    if (uri != null) {
                        _uiEvent.emit(AusenciaFormUiEvent.AbrirCamera(uri))
                    } else {
                        _uiState.update { it.copy(erro = "Erro ao preparar a câmera") }
                    }
                }
            }

            is AusenciaFormAction.OnCameraCaptureResult -> {
                if (action.success) {
                    photoCaptureManager.onCameraCaptureSuccess()
                    val uri = photoCaptureManager.getCapturedPhotoUri()
                    _uiState.update { it.copy(imagemUri = uri?.toString()) }
                } else {
                    photoCaptureManager.onCameraCaptureCancelled()
                }
            }

            is AusenciaFormAction.AbrirGaleria -> {
                viewModelScope.launch {
                    _uiState.update { it.copy(showImagePicker = false) }
                    _uiEvent.emit(AusenciaFormUiEvent.AbrirGaleria)
                }
            }

            is AusenciaFormAction.AbrirDeleteImagemDialog -> {
                _uiState.update { it.copy(showDeleteImagemDialog = true) }
            }

            is AusenciaFormAction.FecharDeleteImagemDialog -> {
                _uiState.update { it.copy(showDeleteImagemDialog = false) }
            }

            is AusenciaFormAction.ConfirmarDeleteImagem -> {
                _uiState.update { it.copy(imagemUri = null, imagemNome = null, showDeleteImagemDialog = false) }
            }

            is AusenciaFormAction.AbrirImagemFullScreen -> {
                _uiState.update { it.copy(showImagemFullScreen = true) }
            }

            is AusenciaFormAction.FecharImagemFullScreen -> {
                _uiState.update { it.copy(showImagemFullScreen = false) }
            }

            is AusenciaFormAction.Salvar -> salvar()
            is AusenciaFormAction.SalvarESair -> salvar(sair = true)
            is AusenciaFormAction.Descartar -> descartar()

            is AusenciaFormAction.Cancelar -> {
                viewModelScope.launch {
                    _uiEvent.emit(AusenciaFormUiEvent.Voltar)
                }
            }

            is AusenciaFormAction.LimparErro -> {
                _uiState.update { it.copy(erro = null) }
            }

            is AusenciaFormAction.ConfirmarInicioProximoDescanso -> {
                val ciclo = _uiState.value.cicloSelecionado
                if (_uiState.value.confirmacaoInicioProximoDescanso != null && ciclo != null) {
                    _uiState.update { it.copy(confirmacaoInicioProximoDescanso = null) }
                    salvarFeriasNoCiclo(_uiState.value, ciclo, confirmado = true)
                }
            }

            is AusenciaFormAction.CancelarConfirmacaoInicio -> {
                _uiState.update { it.copy(confirmacaoInicioProximoDescanso = null) }
            }
        }
    }

    private fun selecionarCicloFerias(ciclo: CicloComSaldo) {
        _uiState.update { s ->
            when {
                s.tipo != TipoAusencia.Ferias -> s
                // Férias sem ciclo: a escolha é só o alvo do "Vincular"; o registro não muda sozinho.
                s.isEdicao && s.podeVincular -> s.copy(cicloSelecionado = ciclo)
                // Férias já vinculada (ou que não pode ser vinculada): o seletor não troca o vínculo.
                s.isEdicao -> s
                else -> s.copy(cicloSelecionado = ciclo).comDatasDoCiclo(ciclo)
            }
        }
        atualizarValidacaoCiclo()
        atualizarMetadataFerias(_uiState.value.dataInicio)
    }

    /**
     * Liga a férias editada (sem ciclo) ao [ciclo], validando as regras da CLT no domínio. Grava na hora;
     * recusa ou erro aparecem no campo de erro e nada muda no formulário.
     */
    fun vincular(ciclo: CicloComSaldo) {
        val estado = _uiState.value
        if (!estado.podeVincular || estado.isVinculando) return
        _uiState.update { it.copy(isVinculando = true, erro = null) }
        viewModelScope.launch {
            try {
                when (val r = vincularFeriasAoCicloUseCase(estado.id, ciclo.ciclo)) {
                    is ResultadoVinculo.Sucesso -> {
                        val vinculada = r.ausencia
                        ausenciaOriginal = ausenciaOriginal?.copy(
                            periodoAquisitivoId = vinculada.periodoAquisitivoId,
                            dataInicioPeriodoAquisitivo = vinculada.dataInicioPeriodoAquisitivo,
                            dataFimPeriodoAquisitivo = vinculada.dataFimPeriodoAquisitivo
                        )
                        _uiState.update {
                            it.copy(
                                // Vínculo gravado na hora: o "salvo" acompanha (sem alteração fantasma).
                                salvo = ausenciaOriginal,
                                isVinculando = false,
                                periodoAquisitivoId = vinculada.periodoAquisitivoId,
                                dataInicioPeriodoAquisitivo = vinculada.dataInicioPeriodoAquisitivo,
                                dataFimPeriodoAquisitivo = vinculada.dataFimPeriodoAquisitivo,
                                cicloSelecionado = ciclo,
                                podeVincular = false
                            )
                        }
                        // Relê os ciclos: o saldo mudou e a validação em tempo real passa a ver o vínculo.
                        carregarCiclosFerias()
                        atualizarMetadataFerias(_uiState.value.dataInicio)
                        _uiEvent.emit(AusenciaFormUiEvent.MostrarMensagem("Férias vinculadas ao ciclo ${r.ciclo.numero}"))
                    }

                    is ResultadoVinculo.Recusado -> _uiState.update {
                        it.copy(isVinculando = false, erro = r.validacao.mensagem ?: MENSAGEM_FALHA_VINCULO)
                    }

                    is ResultadoVinculo.Erro -> _uiState.update { it.copy(isVinculando = false, erro = r.mensagem) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao vincular férias ao ciclo")
                _uiState.update { it.copy(isVinculando = false, erro = MENSAGEM_FALHA_VINCULO) }
            }
        }
    }

    private fun selecionarTipo(tipo: TipoAusencia) {
        _uiState.update { state ->
            state.copy(
                tipo = tipo,
                descricao = if (state.descricao.isBlank()) tipo.descricao else state.descricao,
                showTipoSelector = false,
                tipoFolga = state.tipoFolga,
                horaInicio = if (tipo.usaIntervaloHoras) LocalTime.of(8, 0) else state.horaInicio,
                periodoAquisitivo = if (tipo == TipoAusencia.Ferias) state.periodoAquisitivo else "",
                exibirContadorFerias = state.exibirContadorFerias &&
                        tipo == TipoAusencia.Ferias &&
                        state.dataInicio.isAfter(LocalDate.now()),
                imagemUri = if (tipo.permiteAnexo) state.imagemUri else null,
                abonoAutoCompletar = if (!tipo.usaIntervaloHoras) false else state.abonoAutoCompletar
            )
        }
        if (tipo == TipoAusencia.Ferias) {
            viewModelScope.launch {
                if (_uiState.value.ciclosDisponiveis.isEmpty()) {
                    carregarCiclosFerias()
                } else {
                    _uiState.update { it.copy(podeVincular = podeVincular(it)) }
                    atualizarValidacaoCiclo()
                }
                atualizarMetadataFerias(_uiState.value.dataInicio)
            }
        } else {
            _uiState.update { it.copy(metadataFerias = null, validacaoCiclo = null, podeVincular = false) }
        }
        if (tipo.usaIntervaloHoras) {
            carregarInfoDia(_uiState.value.dataInicio)
        }
    }

    private fun selecionarDataInicio(data: LocalDate) {
        viewModelScope.launch {
            _uiState.update { state ->
                val novaDataFim = if (state.dataFim < data) data else state.dataFim
                state.copy(
                    dataInicio = data,
                    dataFim = novaDataFim,
                    showDatePickerInicio = false,
                    exibirContadorFerias = state.exibirContadorFerias &&
                            state.tipo == TipoAusencia.Ferias &&
                            data.isAfter(LocalDate.now())
                )
            }
            if (_uiState.value.tipo == TipoAusencia.Ferias) {
                atualizarMetadataFerias(_uiState.value.dataInicio)
                atualizarValidacaoCiclo()
            }
            if (_uiState.value.tipo.usaIntervaloHoras) {
                carregarInfoDia(data)
            }
        }
    }

    private fun carregarInfoDia(data: LocalDate) {
        viewModelScope.launch {
            val empregoId = _uiState.value.empregoId
            if (empregoId <= 0) return@launch
            runCatching { obterResumoDiaCompletoUseCase(empregoId, data) }
                .onSuccess { resumo ->
                    _uiState.update { state ->
                        val novoState = state.copy(
                            jornadaPrevistaMinutos = resumo.contextoJornadaDia?.jornadaDoDiaMinutos
                                ?: resumo.cargaHorariaEfetivaMinutos,
                            horasTrabalhadasMinutos = resumo.horasTrabalhadasMinutos
                        )
                        if (novoState.abonoAutoCompletar) recalcularAbonoAuto(novoState) else novoState
                    }
                }
        }
    }

    private fun recalcularAbonoAuto(state: AusenciaFormUiState): AusenciaFormUiState {
        val totalAbono = state.duracaoAbonoAutoMinutos
        return state.copy(
            duracaoAbonoHoras = totalAbono / 60,
            duracaoAbonoMinutos = totalAbono % 60
        )
    }

    private fun selecionarDataFim(data: LocalDate) {
        _uiState.update { state ->
            val dataFimValida = if (data < state.dataInicio) state.dataInicio else data
            state.copy(
                dataFim = dataFimValida,
                showDatePickerFim = false
            )
        }
        if (_uiState.value.tipo == TipoAusencia.Ferias) {
            atualizarMetadataFerias(_uiState.value.dataInicio)
            atualizarValidacaoCiclo()
        }
    }

    private fun atualizarMetadataFerias(referencia: LocalDate? = null) {
        viewModelScope.launch {
            val state = _uiState.value
            val metadata = calcularMetadataFeriasUseCase(state.toAusencia(), referencia)
            _uiState.update { it.copy(metadataFerias = metadata) }
        }
    }

    /** Mensagem em tempo real das regras da CLT para o ciclo escolhido (só férias com ciclo). */
    private fun atualizarValidacaoCiclo() {
        val s = _uiState.value
        val ciclo = s.cicloSelecionado
        val mensagem = if (s.tipo == TipoAusencia.Ferias && ciclo != null) validarFracionamentoNoCiclo(s, ciclo) else null
        _uiState.update { it.copy(validacaoCiclo = mensagem) }
    }

    /**
     * Regras de férias do formulário sem ciclo (sem admissão ou férias antiga não vinculada), delegando a
     * [RegrasFerias.validarFracionamento]: usa as férias com as mesmas datas manuais de período aquisitivo
     * e o direito cheio de 30 dias. Com ciclo, quem valida é o domínio (Registrar/Atualizar).
     */
    private suspend fun validarRegrasFerias(state: AusenciaFormUiState): String? {
        val inicioAquisitivo =
            state.dataInicioPeriodoAquisitivo ?: return "Período aquisitivo não informado"
        val fimAquisitivo =
            state.dataFimPeriodoAquisitivo ?: return "Período aquisitivo não informado"

        val feriasExistentes = ausenciaRepository.buscarFeriasPorPeriodoAquisitivo(
            state.empregoId, inicioAquisitivo, fimAquisitivo
        ).filter { it.id != state.id }

        return validarIntervalos(state, feriasExistentes, DIREITO_SEM_CICLO, 0)
    }

    /** Descartar: relê a ausência gravada pelo caminho de abrir a tela (os derivados voltam coerentes). */
    private fun descartar() {
        val emprego = empregoAtivo
        if (emprego == null) {
            Timber.w("Descartar ignorado: sem emprego ativo (ausenciaId=$ausenciaId)")
            return
        }
        if (ausenciaId <= 0) {
            Timber.w("Descartar ignorado: ausência ainda não gravada (ausenciaId=$ausenciaId)")
            return
        }
        viewModelScope.launch { carregarAusencia(ausenciaId, emprego) }
    }

    /** Grava. Na edição sem [sair] fica na tela e relê o gravado; com [sair] volta só se gravar. */
    private fun salvar(sair: Boolean = false) {
        val state = _uiState.value
        // Guarda de envio duplo no ViewModel (a tela também desabilita o botão).
        if (state.isSalvando) return

        state.mensagemValidacao?.let { mensagem ->
            _uiState.update { it.copy(erro = mensagem) }
            viewModelScope.launch { _uiEvent.emit(AusenciaFormUiEvent.MostrarErro(mensagem)) }
            return
        }

        // Novo gozo de férias com ciclo escolhido: o domínio registra e valida (CLT) ligado ao ciclo.
        val cicloDoRegistro = state.cicloSelecionado
        if (state.tipo == TipoAusencia.Ferias && !state.isEdicao && cicloDoRegistro != null) {
            salvarFeriasNoCiclo(state, cicloDoRegistro)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSalvando = true, erro = null) }

            var gravou = false
            try {
                val ausencia = state.toAusencia()

                // Férias já vinculada: quem valida é o AtualizarAusenciaUseCase (só quando algo relevante muda).
                val validarNoFormulario = state.tipo == TipoAusencia.Ferias &&
                    !(state.isEdicao && state.periodoAquisitivoId != null) &&
                    (!state.isEdicao || mudouAlgoRelevanteParaFerias(ausenciaOriginal, ausencia))
                if (validarNoFormulario) {
                    val erroNegocio = validarRegrasFerias(state)
                    if (erroNegocio != null) {
                        _uiState.update { it.copy(erro = erroNegocio, isSalvando = false) }
                        return@launch
                    }
                }

                // Diagnóstico do CHM-20260808-4C34DFE9: abono=0 é um caso válido
                // (registrar apenas o intervalo/horário sem abonar tempo).
                Timber.i(
                    "evento=ausencia_salvar_inicio tipo=${state.tipo} " +
                            "duracaoDeclaracaoMinutos=${state.duracaoDeclaracaoTotalMinutos} " +
                            "duracaoAbonoMinutos=${state.duracaoAbonoTotalMinutos} isEdicao=${state.isEdicao}"
                )

                val resultado = if (state.isEdicao) {
                    atualizarAusenciaUseCase(ausencia)
                } else {
                    criarAusenciaUseCase(ausencia)
                }

                when (resultado) {
                    is ResultadoCriarAusencia.Sucesso -> {
                        gravou = true
                        processarImagemSeNecessario(resultado.ausencia, state.imagemUri)
                        reagendarLembretesDeHoje()
                        _uiEvent.emit(AusenciaFormUiEvent.MostrarMensagem("Ausência salva com sucesso"))
                        _uiEvent.emit(AusenciaFormUiEvent.SalvoComSucesso)
                    }

                    is ResultadoCriarAusencia.Erro -> {
                        _uiState.update { it.copy(erro = resultado.mensagem, isSalvando = false) }
                    }

                    is ResultadoAtualizarAusencia.Sucesso -> {
                        gravou = true
                        processarImagemSeNecessario(resultado.ausencia, state.imagemUri)
                        reagendarLembretesDeHoje()
                        _uiEvent.emit(AusenciaFormUiEvent.MostrarMensagem("Ausência atualizada"))
                        if (sair) {
                            _uiEvent.emit(AusenciaFormUiEvent.SalvoComSucesso)
                        } else {
                            val emprego = empregoAtivo
                            if (emprego != null) {
                                carregarAusencia(state.id, emprego)
                            } else {
                                // Sem emprego ativo não dá para reler: o "salvo" ficaria velho, então avisa.
                                Timber.w("Ausência atualizada, mas sem emprego ativo para recarregar (id=${state.id})")
                                _uiState.update { it.copy(isSalvando = false, erro = MENSAGEM_SALVOU_SEM_RECARREGAR) }
                                _uiEvent.emit(AusenciaFormUiEvent.MostrarErro(MENSAGEM_SALVOU_SEM_RECARREGAR))
                            }
                        }
                    }

                    is ResultadoAtualizarAusencia.Erro -> {
                        _uiState.update { it.copy(erro = resultado.mensagem, isSalvando = false) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao salvar ausência (gravou=$gravou)")
                val mensagem = if (gravou) MENSAGEM_SALVOU_SEM_RECARREGAR else MENSAGEM_FALHA_SALVAR
                _uiState.update { it.copy(isSalvando = false, erro = mensagem) }
                _uiEvent.emit(AusenciaFormUiEvent.MostrarErro(mensagem))
            }
        }
    }

    /** Registra o novo gozo pelo [RegistrarFeriasNoCicloUseCase]; recusa/erro do domínio vão para o campo de erro. */
    private fun salvarFeriasNoCiclo(state: AusenciaFormUiState, ciclo: CicloComSaldo, confirmado: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSalvando = true, erro = null) }
            try {
                // Véspera de feriado/descanso (art. 134 §3º): jornada do emprego e feriados do app.
                val descanso = descansoOuFeriadoProvider.para(state.empregoId)
                val resultado = registrarFeriasNoCicloUseCase(
                    ciclo = ciclo.ciclo,
                    inicio = state.dataInicio,
                    fim = state.dataFimCalculada,
                    ehDescansoOuFeriado = descanso,
                    observacao = state.observacao.ifBlank { null },
                    exibirContadorFerias = state.exibirContadorFerias,
                    confirmarInicioProximoDescanso = confirmado
                )
                when (resultado) {
                    is ResultadoRegistroFerias.Sucesso -> {
                        processarImagemSeNecessario(resultado.ausencia, state.imagemUri)
                        reagendarLembretesDeHoje()
                        _uiEvent.emit(AusenciaFormUiEvent.MostrarMensagem("Férias salvas no ciclo ${resultado.ciclo.numero}"))
                        _uiEvent.emit(AusenciaFormUiEvent.SalvoComSucesso)
                    }

                    is ResultadoRegistroFerias.Recusado -> _uiState.update {
                        it.copy(isSalvando = false, erro = resultado.validacao.mensagem ?: MENSAGEM_FALHA_REGISTRO)
                    }

                    is ResultadoRegistroFerias.Erro -> _uiState.update {
                        it.copy(isSalvando = false, erro = resultado.mensagem)
                    }

                    // Aviso do art. 134 §3º: nada gravado; a tela pergunta "Registrar mesmo assim?".
                    is ResultadoRegistroFerias.ConfirmarInicioProximoDescanso -> _uiState.update {
                        it.copy(isSalvando = false, confirmacaoInicioProximoDescanso = MENSAGEM_CONFIRMAR_INICIO_PROXIMO_DESCANSO)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao registrar férias no ciclo")
                _uiState.update { it.copy(isSalvando = false, erro = MENSAGEM_FALHA_REGISTRO) }
            }
        }
    }

    /**
     * Ausência lançada/editada para hoje pode ter sido registrada depois que
     * os lembretes de jornada do dia já foram agendados (AlarmManager). Sem
     * isso, os alarmes já armados ficam obsoletos até a próxima virada de dia,
     * dependendo apenas da re-checagem em LembreteAlarmReceiver no disparo.
     * OrquestrarLembretesDiaUseCase já ignora datas diferentes de hoje.
     */
    private suspend fun reagendarLembretesDeHoje() {
        runCatching { agendarLembretesUseCase() }
            .onFailure { Timber.e(it, "Erro ao reagendar lembretes após salvar ausência") }
    }

    private suspend fun processarImagemSeNecessario(ausencia: Ausencia, imagemUri: String?) {
        if (imagemUri.isNullOrBlank()) return
        if (!imagemUri.startsWith("content://") && !imagemUri.startsWith("file://") && !imagemUri.startsWith(
                "/"
            )
        ) return
        val relativePath = salvarImagemAusenciaUseCase(Uri.parse(imagemUri), ausencia) ?: return
        ausenciaRepository.atualizarImagemUri(
            ausenciaId = ausencia.id,
            imagemUri = relativePath,
            fotoOrigem = FotoOrigem.GALERIA
        )
    }

    private companion object {
        /** Sem ciclo não há faltas apuradas nem venda: vale o direito cheio. */
        const val DIREITO_SEM_CICLO = 30
        const val MENSAGEM_FALHA_SALVAR = "Não foi possível salvar a ausência."
        const val MENSAGEM_SALVOU_SEM_RECARREGAR = "Salvou, mas não foi possível recarregar. Reabra a tela."
        const val MENSAGEM_FALHA_REGISTRO = "Não foi possível salvar as férias."
        const val MENSAGEM_FALHA_VINCULO = "Não foi possível vincular as férias ao ciclo."
    }
}
