// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeModaisPonto.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.usecase.ponto.IntervaloMinimoPontosRegra
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.domain.model.MotivoEdicao
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoUseCase
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import android.content.Context
import br.com.tlmacedo.meuponto.R

/**
 * Modais de ponto da Home: edição, exclusão, localização e visualização/edição de foto.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeModaisPonto(
    private val context: Context,
    private val textos: ResolvedorTextos,
    /** Em português fixo: só para o motivo que entra na observação gravada do ponto editado. */
    private val textosPtBr: Textos,
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val viewModelScope: CoroutineScope,
    private val excluirPontoUseCase: ExcluirPontoUseCase,
    private val comprovanteImageStorage: ComprovanteImageStorage,
    private val pontoRepository: PontoRepository,
    private val fotoComprovanteDao: FotoComprovanteDao,
    private val atualizarWidget: () -> Unit,
    private val carregarBancoHoras: () -> Unit,
    private val carregarPontosDoDia: () -> Unit,
    private val registrarSnapshotFotoComprovante: suspend (Long, String, br.com.tlmacedo.meuponto.domain.model.FotoOrigem) -> Unit
) {
    internal fun abrirEdicaoModal(ponto: Ponto) {
        val indice = _uiState.value.getIndicePonto(ponto.id)

        val fotoPathAbsoluto = ponto.fotoComprovantePath?.let { relativePath ->
            if (relativePath.startsWith("/")) relativePath
            else comprovanteImageStorage.getComprovantesDirectory()
                ?.resolve(relativePath)?.absolutePath
        }

        _uiState.update {
            it.copy(
                edicaoModal = EdicaoModalState(
                    ponto = ponto,
                    indicePonto = indice,
                    fotoPathAbsoluto = fotoPathAbsoluto
                )
            )
        }
    }

    /** Limpa o aviso de qualquer dos modais de ponto, que continuam abertos. */
    internal fun fecharAvisoRegistro() {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(aviso = null),
                edicaoModal = state.edicaoModal?.copy(aviso = null)
            )
        }
    }

    internal fun fecharEdicaoModal() {
        _uiState.update { it.copy(edicaoModal = null) }
    }

    internal fun salvarEdicaoModal(
        pontoId: Long,
        hora: LocalTime,
        nsr: String?,
        motivo: MotivoEdicao,
        detalhes: String?,
        observacao: String? = null
    ) {
        viewModelScope.launch {
            val modalState = _uiState.value.edicaoModal ?: return@launch

            _uiState.update { state ->
                state.copy(
                    edicaoModal = state.edicaoModal?.copy(isSaving = true)
                )
            }

            try {
                val motivoCompleto = when {
                    motivo == MotivoEdicao.OUTRO -> detalhes ?: ""
                    motivo.requerDetalhes && !detalhes.isNullOrBlank() ->
                        "${textosPtBr.de(motivo.texto())}: $detalhes"

                    else -> textosPtBr.de(motivo.texto())
                }

                // Buscar o ponto atual
                val pontoAtual = _uiState.value.pontosHoje.find { it.id == pontoId }

                if (pontoAtual != null) {
                    // C-61: só confere quando a hora muda, e antes de mexer em qualquer foto.
                    if (hora != pontoAtual.hora) {
                        val tentativa = dataHoraEditada(pontoAtual, hora)
                        val conflito = IntervaloMinimoPontosRegra.buscarConflito(
                            pontoRepository, pontoAtual.empregoId, tentativa, ignorarPontoId = pontoId
                        )
                        if (conflito != null) {
                            _uiState.update { state ->
                                state.copy(
                                    edicaoModal = state.edicaoModal?.copy(
                                        isSaving = false,
                                        aviso = AvisoRegistro.IntervaloMinimo(conflito, tentativa)
                                    )
                                )
                            }
                            return@launch
                        }
                    }

                    var novoPath = pontoAtual.fotoComprovantePath

                    // Lógica de foto
                    if (modalState.fotoRemovida) {
                        novoPath = null
                        fotoComprovanteDao.excluirPorPontoId(pontoId)
                    }

                    modalState.fotoUri?.let { uri ->
                        val dataHoraPonto = dataHoraEditada(pontoAtual, hora)
                        val relativePath = comprovanteImageStorage.saveFromUri(
                            uri = uri,
                            empregoId = _uiState.value.empregoAtivo?.id ?: 0L,
                            pontoId = pontoId,
                            dataHora = dataHoraPonto
                        )
                        if (relativePath != null) {
                            novoPath = relativePath
                        }
                    }

                    val pontoAtualizado = pontoAtual.copy(
                        dataHora = dataHoraEditada(pontoAtual, hora),
                        horaConsiderada = hora,
                        nsr = nsr,
                        fotoComprovantePath = novoPath,
                        fotoOrigem = modalState.fotoOrigem,
                        isEditadoManualmente = true,
                        nsrAutoFilled = if (nsr != pontoAtual.nsr) false else pontoAtual.nsrAutoFilled,
                        horaAutoFilled = if (hora != pontoAtual.hora) false else pontoAtual.horaAutoFilled,
                        dataAutoFilled = pontoAtual.dataAutoFilled,
                        observacao = buildString {
                            observacao?.let { append(it).append(" | ") }
                            append("[Editado: $motivoCompleto]")
                        }.take(500),
                        atualizadoEm = LocalDateTime.now()
                    )

                    pontoRepository.atualizar(pontoAtualizado)

                    // Atualizar snapshot se houver foto
                    novoPath?.let { path ->
                        registrarSnapshotFotoComprovante(pontoId, path, modalState.fotoOrigem)
                    }
                }

                _uiState.update { it.copy(edicaoModal = null) }
                _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_ponto_atualizado_com_sucesso)))
                carregarPontosDoDia()
                carregarBancoHoras()
                atualizarWidget()

            } catch (e: Exception) {
                Timber.e(e, "Erro ao salvar edição")
                _uiState.update { state ->
                    state.copy(
                        edicaoModal = state.edicaoModal?.copy(isSaving = false)
                    )
                }
                _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_erro_ao_atualizar, textos.deFalha(e))))
            }
        }
    }

    internal fun abrirExclusaoModal(ponto: Ponto) {
        val indice = _uiState.value.getIndicePonto(ponto.id)
        _uiState.update {
            it.copy(
                exclusaoModal = ExclusaoModalState(
                    ponto = ponto,
                    indicePonto = indice
                )
            )
        }
    }

    internal fun fecharExclusaoModal() {
        _uiState.update { it.copy(exclusaoModal = null) }
    }

    internal fun confirmarExclusaoModal(pontoId: Long, motivo: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    exclusaoModal = state.exclusaoModal?.copy(isDeleting = true)
                )
            }

            try {
                val parametros = ExcluirPontoUseCase.Parametros(
                    pontoId = pontoId,
                    motivo = motivo
                )

                when (val resultado = excluirPontoUseCase(parametros)) {
                    is ExcluirPontoUseCase.Resultado.Sucesso -> {
                        _uiState.update { it.copy(exclusaoModal = null) }
                        _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_ponto_movido_para_a_lixeira)))
                        carregarPontosDoDia()
                        carregarBancoHoras()
                        atualizarWidget()
                    }

                    is ExcluirPontoUseCase.Resultado.Erro -> {
                        _uiState.update { state ->
                            state.copy(
                                exclusaoModal = state.exclusaoModal?.copy(isDeleting = false)
                            )
                        }
                        _uiEvent.emit(HomeUiEvent.MostrarErro(textos.de(resultado.texto)))
                    }

                    is ExcluirPontoUseCase.Resultado.NaoEncontrado -> {
                        _uiState.update { it.copy(exclusaoModal = null) }
                        _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_ponto_nao_encontrado)))
                    }

                    is ExcluirPontoUseCase.Resultado.Validacao -> {
                        _uiState.update { state ->
                            state.copy(
                                exclusaoModal = state.exclusaoModal?.copy(isDeleting = false)
                            )
                        }
                        _uiEvent.emit(HomeUiEvent.MostrarErro(resultado.erros.joinToString("\n") { textos.de(it) }))
                    }
                }
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        exclusaoModal = state.exclusaoModal?.copy(isDeleting = false)
                    )
                }
                _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_erro_ao_excluir, textos.deFalha(e))))
            }
        }
    }

    internal fun abrirLocalizacaoModal(ponto: Ponto) {
        val indice = _uiState.value.getIndicePonto(ponto.id)
        _uiState.update {
            it.copy(
                localizacaoModal = LocalizacaoModalState(
                    ponto = ponto,
                    indicePonto = indice
                )
            )
        }
    }

    internal fun fecharLocalizacaoModal() {
        _uiState.update { it.copy(localizacaoModal = null) }
    }

    internal fun abrirFotoModal(ponto: Ponto) {
        val indice = _uiState.value.getIndicePonto(ponto.id)

        // Usar o caminho da foto armazenado no próprio ponto
        val fotoPath = ponto.fotoComprovantePath?.let { relativePath ->
            // Se for caminho absoluto, usar diretamente
            if (relativePath.startsWith("/")) {
                relativePath
            } else {
                // Construir caminho completo a partir do diretório base
                comprovanteImageStorage.getComprovantesDirectory()
                    ?.resolve(relativePath)
                    ?.absolutePath
            }
        }

        _uiState.update {
            it.copy(
                fotoModal = FotoModalState(
                    ponto = ponto,
                    indicePonto = indice,
                    fotoPath = fotoPath
                )
            )
        }
    }

    internal fun fecharFotoModal() {
        _uiState.update { it.copy(fotoModal = null) }
    }

    internal fun salvarFotoModal(pontoId: Long, path: String) {
        viewModelScope.launch {
            // Ao salvar no modal, o arquivo já é sobrescrito no disco.
            // Precisamos atualizar a origem da foto para "EDITADA" no banco de dados.
            try {
                // Se o path for absoluto, converter para relativo se estiver dentro do dir de comprovantes
                val relativePath = if (path.startsWith("/")) {
                    val baseDir = comprovanteImageStorage.getComprovantesDirectory()?.absolutePath
                    if (baseDir != null && path.startsWith(baseDir)) {
                        path.substring(baseDir.length).removePrefix("/")
                    } else {
                        path
                    }
                } else {
                    path
                }

                pontoRepository.atualizarFotoComprovante(
                    pontoId = pontoId,
                    fotoPath = relativePath,
                    fotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.EDITADA
                )

                // Registrar Snapshot atualizado
                registrarSnapshotFotoComprovante(
                    pontoId,
                    relativePath,
                    br.com.tlmacedo.meuponto.domain.model.FotoOrigem.EDITADA
                )

                _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_foto_editada_e_salva_com_sucesso)))
                carregarPontosDoDia()
            } catch (e: Exception) {
                Timber.e(e, "Erro ao atualizar foto editada")
                _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_erro_ao_salvar_edicao_da_foto)))
            }
        }
    }
}
