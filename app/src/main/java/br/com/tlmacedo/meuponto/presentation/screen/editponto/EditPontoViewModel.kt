// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/editponto/EditPontoViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.editponto

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.presentation.screen.home.jornadaAposEdicao
import br.com.tlmacedo.meuponto.domain.usecase.ponto.IntervaloMinimoPontosRegra
import br.com.tlmacedo.meuponto.util.DateFormatters
import android.content.Context
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoUseCase
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.data.service.OcrService
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.MarcadorRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.abs
import br.com.tlmacedo.meuponto.R

@HiltViewModel
class EditPontoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val pontoRepository: PontoRepository,
    private val empregoRepository: EmpregoRepository,
    private val marcadorRepository: MarcadorRepository,
    private val imageStorage: ComprovanteImageStorage,
    private val ocrService: OcrService,
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val excluirPontoUseCase: ExcluirPontoUseCase
) : ViewModel() {

    private val pontoId: Long = checkNotNull(savedStateHandle["pontoId"])

    private val _uiState = MutableStateFlow(EditPontoUiState())
    val uiState: StateFlow<EditPontoUiState> = _uiState.asStateFlow()

    init {
        carregarDados()
    }

    fun onAction(action: EditPontoAction) {
        when (action) {
            is EditPontoAction.AlterarData -> alterarData(action.data)
            is EditPontoAction.AlterarHora -> alterarHora(action.hora)
            is EditPontoAction.AlterarEmprego -> alterarEmprego(action.emprego)
            is EditPontoAction.AlterarObservacao -> alterarObservacao(action.observacao)
            is EditPontoAction.AlterarNsr -> alterarNsr(action.nsr)
            is EditPontoAction.AlterarFoto -> alterarFoto(action.relativePath)
            EditPontoAction.AbrirDatePicker -> _uiState.update { it.copy(mostrarDatePicker = true) }
            EditPontoAction.FecharDatePicker -> _uiState.update { it.copy(mostrarDatePicker = false) }
            EditPontoAction.AbrirTimePicker -> _uiState.update { it.copy(mostrarTimePicker = true) }
            EditPontoAction.FecharTimePicker -> _uiState.update { it.copy(mostrarTimePicker = false) }
            EditPontoAction.AbrirVisualizadorFoto -> { /* implementar visualizador */ }
            EditPontoAction.RemoverFoto -> removerFoto()
            EditPontoAction.Salvar -> salvar(sair = false)
            EditPontoAction.SalvarESair -> salvar(sair = true)
            EditPontoAction.Descartar -> descartar()
            EditPontoAction.LimparMensagem -> _uiState.update { it.copy(mensagem = null) }
            is EditPontoAction.Excluir -> excluir(action.motivo)
            EditPontoAction.LimparErro -> limparErro()
            is EditPontoAction.ProcessarOcr -> processarOcr(action.uri)
            EditPontoAction.LimparDestaquesOcr -> _uiState.update {
                it.copy(ocrCamposDestacados = emptySet(), ocrDivergenciaMinutos = null)
            }
        }
    }

    /** [mostrarCarregando] falso relê o ponto sem trocar o formulário por um spinner (salvar e descartar). */
    private fun carregarDados(mostrarCarregando: Boolean = true) {
        viewModelScope.launch {
            if (mostrarCarregando) _uiState.update { it.copy(isLoading = true) }
            try {
                val ponto = pontoRepository.buscarPorId(pontoId)
                if (ponto == null) {
                    _uiState.update { it.copy(isLoading = false, erro = context.resources.getString(R.string.home_ponto_nao_encontrado)) }
                    return@launch
                }

                val empregos = empregoRepository.buscarAtivos()
                val empregoAtual = empregos.find { it.id == ponto.empregoId }
                val marcadores = empregoAtual?.let {
                    marcadorRepository.buscarAtivosPorEmprego(it.id)
                } ?: emptyList()

                // Entrada ou Saída pela posição no dia, para o diálogo de exclusão.
                val anterioresNoDia = pontoRepository.buscarPorEmpregoEData(ponto.empregoId, ponto.data)
                    .count { it.dataHora.isBefore(ponto.dataHora) }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        ponto = ponto,
                        tipoPonto = TipoPonto.getProximoTipo(anterioresNoDia),
                        empregos = empregos,
                        marcadores = marcadores,
                        empregoSelecionado = empregoAtual,
                        empregoApelido = empregoAtual?.apelido,
                        empregoLogo = empregoAtual?.logo,
                        data = ponto.dataHora.toLocalDate(),
                        hora = ponto.dataHora.toLocalTime().withSecond(0).withNano(0),
                        observacao = ponto.observacao ?: "",
                        nsr = ponto.nsr ?: "",
                        fotoRelativePath = ponto.fotoComprovantePath,
                        fotoRemovida = false,
                        ocrCamposDestacados = emptySet(),
                        ocrDivergenciaMinutos = null
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar ponto")
                _uiState.update { it.copy(isLoading = false, erro = context.resources.getString(R.string.edit_erro_carregar, textos.deFalha(e))) }
            }
        }
    }

    private fun alterarData(data: LocalDate) {
        _uiState.update { it.copy(data = data, mostrarDatePicker = false) }
    }

    private fun alterarHora(hora: LocalTime) {
        _uiState.update { it.copy(hora = hora, mostrarTimePicker = false) }
    }

    private fun alterarEmprego(emprego: Emprego) {
        viewModelScope.launch {
            try {
                val marcadores = marcadorRepository.buscarAtivosPorEmprego(emprego.id)
                _uiState.update {
                    it.copy(
                        empregoSelecionado = emprego,
                        empregoApelido = emprego.apelido,
                        empregoLogo = emprego.logo,
                        marcadores = marcadores
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar marcadores do emprego: ${emprego.id}")
            }
        }
    }

    private fun alterarObservacao(observacao: String) {
        _uiState.update { it.copy(observacao = observacao) }
    }

    private fun alterarNsr(nsr: String) {
        _uiState.update { it.copy(nsr = nsr) }
    }

    private fun alterarFoto(relativePath: String?) {
        _uiState.update { it.copy(fotoRelativePath = relativePath, fotoRemovida = false) }
    }

    /**
     * Só MARCA a foto para remoção. O arquivo físico é apagado ao salvar: apagar aqui tornaria o "Descartar"
     * incapaz de devolver a foto (padrão de salvar, C-92).
     */
    private fun removerFoto() {
        if (_uiState.value.fotoRelativePath == null) return
        _uiState.update { it.copy(fotoRelativePath = null, fotoRemovida = true) }
    }

    /** Descartar: relê o ponto gravado (campos, emprego, marcadores) e some com os destaques do OCR. */
    private fun descartar() {
        // Foto nova tirada nesta edição e nunca gravada: o arquivo vira órfão ao descartar. O original fica.
        val state = _uiState.value
        val fotoNova = state.fotoRelativePath
        if (!fotoNova.isNullOrBlank() && fotoNova != state.ponto?.fotoComprovantePath) {
            viewModelScope.launch { apagarArquivoDeFoto(fotoNova) }
        }
        carregarDados(mostrarCarregando = false)
    }

    /** Apaga um arquivo de foto que não é mais referenciado (já depois de gravar, ou ao descartar). Falha só vira log. */
    private suspend fun apagarArquivoDeFoto(relativePath: String?) {
        if (relativePath.isNullOrBlank()) return
        try {
            if (!imageStorage.delete(relativePath)) Timber.w("Arquivo físico não removido: $relativePath")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Erro ao remover foto: $relativePath")
        }
    }

    // ========================================================================
    // OCR
    // ========================================================================

    private fun processarOcr(uri: Uri?) {
        val empregoId = _uiState.value.empregoSelecionado?.id ?: return
        val fotoPath = _uiState.value.fotoRelativePath

        // Resolve URI: usa uri passada ou constrói a partir do path salvo
        val targetUri: Uri = uri ?: fotoPath?.let { path ->
            Uri.fromFile(File(context.filesDir, path))
        } ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(ocrProcessando = true, ocrDivergenciaMinutos = null) }
            try {
                val resultados = ocrService.extrairDadosMultiplosComprovantes(
                    uri = targetUri,
                    horariosHabituais = emptyList(),
                    empregoId = empregoId
                )
                val resultado = resultados.firstOrNull()
                if (resultado != null) {
                    val camposDestacados = mutableSetOf<String>()
                    var novaHora = _uiState.value.hora
                    var novoNsr = _uiState.value.nsr

                    if (resultado.hora != null) {
                        novaHora = resultado.hora
                        camposDestacados.add("hora")
                    }
                    if (!resultado.nsr.isNullOrBlank()) {
                        novoNsr = resultado.nsr
                        camposDestacados.add("nsr")
                    }

                    // Calcula divergência entre hora OCR e hora atual do ponto
                    val divergencia = resultado.hora?.let { horaOcr ->
                        abs(ChronoUnit.MINUTES.between(_uiState.value.hora, horaOcr)).toInt()
                    }

                    _uiState.update {
                        it.copy(
                            hora = novaHora,
                            nsr = novoNsr,
                            ocrProcessando = false,
                            ocrCamposDestacados = camposDestacados,
                            ocrDivergenciaMinutos = if ((divergencia ?: 0) > 5) divergencia else null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            ocrProcessando = false,
                            erro = context.resources.getString(R.string.edit_erro_extrair)
                        )
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro no processamento OCR")
                _uiState.update {
                    it.copy(ocrProcessando = false, erro = context.resources.getString(R.string.edit_erro_processar))
                }
            }
        }
    }

    // ========================================================================
    // SALVAR / EXCLUIR
    // ========================================================================

    /**
     * Grava o ponto. Fica na tela e relê o banco (o gravado vira o novo "salvo"); com [sair] volta só se gravar.
     */
    private fun salvar(sair: Boolean) {
        val state = _uiState.value
        val pontoOriginal = state.ponto ?: return
        if (state.isSalvando) return

        if (state.empregoSelecionado == null) {
            _uiState.update { it.copy(erro = context.resources.getString(R.string.edit_selecione_emprego)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSalvando = true) }
            try {
                val pontoAtualizado = pontoOriginal.copy(
                    empregoId = state.empregoSelecionado.id,
                    dataHora = LocalDateTime.of(state.data, state.hora),
                    // C-62: mudar a data muda também o dia da jornada.
                    data = jornadaAposEdicao(pontoOriginal, state.data),
                    observacao = state.observacao.trim().ifBlank { null },
                    nsr = state.nsr.trim().ifBlank { null },
                    fotoComprovantePath = if (state.fotoRemovida) null else state.fotoRelativePath
                )

                // C-61: só confere quando data, hora ou emprego mudam; o próprio ponto não conta.
                val mudouHorarioOuEmprego = pontoAtualizado.empregoId != pontoOriginal.empregoId ||
                        pontoAtualizado.dataHora != pontoOriginal.dataHora.truncatedTo(ChronoUnit.MINUTES)
                if (mudouHorarioOuEmprego) {
                    val conflito = IntervaloMinimoPontosRegra.buscarConflito(
                        pontoRepository, pontoAtualizado.empregoId, pontoAtualizado.dataHora,
                        ignorarPontoId = pontoOriginal.id
                    )
                    if (conflito != null) {
                        val existente = conflito.ponto.dataHora
                        _uiState.update {
                            it.copy(
                                isSalvando = false,
                                erro = context.resources.getString(
                                    R.string.edit_conflito, textos.de(conflito.tipo.texto()),
                                    existente.format(DateFormatters.HORA), existente.format(DateFormatters.DATA)
                                )
                            )
                        }
                        return@launch
                    }
                }

                pontoRepository.atualizar(pontoAtualizado)

                Timber.i("Ponto $pontoId atualizado com sucesso")
                // Cobre remover e substituir: a foto antiga só sai do disco depois de o ponto gravado sem ela.
                val fotoAntiga = pontoOriginal.fotoComprovantePath
                if (!fotoAntiga.isNullOrBlank() && fotoAntiga != pontoAtualizado.fotoComprovantePath) {
                    apagarArquivoDeFoto(fotoAntiga)
                }
                if (sair) {
                    _uiState.update { it.copy(isSalvando = false, isSalvo = true) }
                } else {
                    _uiState.update { it.copy(isSalvando = false, mensagem = context.resources.getString(R.string.msg_ponto_atualizado)) }
                    carregarDados(mostrarCarregando = false)
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao salvar ponto")
                _uiState.update { it.copy(isSalvando = false, erro = context.resources.getString(R.string.edit_erro_salvar, textos.deFalha(e))) }
            }
        }
    }

    /** C-68: mesmo caminho da Home — o ponto vai para a Lixeira, com o motivo. */
    private fun excluir(motivo: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val resultado = excluirPontoUseCase(ExcluirPontoUseCase.Parametros(pontoId, motivo))) {
                is ExcluirPontoUseCase.Resultado.Sucesso ->
                    _uiState.update { it.copy(isLoading = false, isSalvo = true) }

                is ExcluirPontoUseCase.Resultado.Erro -> falharExclusao(textos.de(resultado.texto))
                is ExcluirPontoUseCase.Resultado.Validacao -> falharExclusao(resultado.erros.joinToString("\n") { textos.de(it) })
                is ExcluirPontoUseCase.Resultado.NaoEncontrado -> falharExclusao(context.resources.getString(R.string.home_ponto_nao_encontrado))
            }
        }
    }

    private fun falharExclusao(mensagem: String) {
        _uiState.update { it.copy(isLoading = false, erro = mensagem) }
    }

    private fun limparErro() {
        _uiState.update { it.copy(erro = null) }
    }
}
