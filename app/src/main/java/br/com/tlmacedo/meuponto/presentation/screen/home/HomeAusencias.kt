// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeAusencias.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import android.content.Context
import android.net.Uri
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ResultadoExcluirAusencia
import br.com.tlmacedo.meuponto.domain.usecase.foto.SalvarImagemAusenciaUseCase
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import br.com.tlmacedo.meuponto.worker.CloudSyncQueueWorker
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import br.com.tlmacedo.meuponto.R

/**
 * Ausências, feriados e comprovantes de ausência na Home: anexos de imagem (câmera, galeria,
 * edição e remoção), exclusão de ausência (com contagem de documentos das férias), exclusão de
 * feriado e atalhos de navegação para ausência/férias.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeAusencias(
    private val textos: ResolvedorTextos,
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val viewModelScope: CoroutineScope,
    private val context: Context,
    private val comprovanteImageStorage: ComprovanteImageStorage,
    private val ausenciaRepository: AusenciaRepository,
    private val feriadoRepository: FeriadoRepository,
    private val salvarImagemAusenciaUseCase: SalvarImagemAusenciaUseCase,
    private val contarDocumentosFeriasUseCase: br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ContarDocumentosFeriasUseCase,
    private val excluirAusenciaUseCase: br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ExcluirAusenciaUseCase,
    private val atualizarWidget: () -> Unit,
    private val carregarBancoHoras: () -> Unit,
    private val carregarPontosDoDia: () -> Unit,
    private val fotoComprovante: HomeFotoComprovante
) {
    internal fun editarFeriado(feriado: br.com.tlmacedo.meuponto.domain.model.feriado.Feriado) {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaEditarFeriado(feriado.id))
        }
    }

    internal fun excluirFeriado(feriado: br.com.tlmacedo.meuponto.domain.model.feriado.Feriado) {
        viewModelScope.launch {
            runCatching {
                _uiState.update {
                    it.copy(
                        isResumoDiaCalculando = true,
                        isBancoHorasCalculando = true
                    )
                }

                feriadoRepository.excluir(feriado)

                carregarPontosDoDia()
                carregarBancoHoras()
                atualizarWidget()

                _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_feriado_excluido)))
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(
                        isResumoDiaCalculando = false,
                        isBancoHorasCalculando = false,
                        erro = textos.mensagem(erro, R.string.home_erro_ao_excluir_feriado)
                    )
                }
            }
        }
    }

    internal fun adicionarImagemAusenciaCamera(ausencia: Ausencia) {
        _uiState.update {
            it.copy(ausenciaParaAdicionarImagem = ausencia, showCameraCapture = true)
        }
    }

    internal fun adicionarImagemAusenciaGaleria(ausencia: Ausencia) {
        _uiState.update {
            it.copy(ausenciaParaAdicionarImagem = ausencia, showFotoSourceDialog = true)
        }
    }

    internal fun removerImagemAusencia(ausencia: Ausencia) {
        solicitarRemocaoImagemAusencia(ausencia)
    }

    internal fun editarImagemAusencia(ausencia: Ausencia) {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaEditorImagemAusencia(ausencia.id))
        }
    }

    internal fun salvarImagemEditadaAusencia(ausenciaId: Long, path: String) {
        viewModelScope.launch {
            runCatching {
                val arquivo = File(path)
                val comprovantesDir = File(context.filesDir, "comprovantes")

                val imagemUri = if (
                    arquivo.absolutePath.startsWith(comprovantesDir.absolutePath)
                ) {
                    arquivo.name
                } else {
                    arquivo.absolutePath
                }

                ausenciaRepository.atualizarImagemUri(
                    ausenciaId = ausenciaId,
                    imagemUri = imagemUri,
                    fotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.EDITADA
                )

                _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_imagem_atualizada)))
            }.onFailure { erro ->
                Timber.e(erro, "Erro ao salvar imagem editada da ausência")
                _uiEvent.emit(
                    HomeUiEvent.MostrarErro(
                        textos.mensagem(erro, R.string.home_erro_ao_salvar_imagem_editada)
                    )
                )
            }
        }
    }

    internal fun salvarImagemDeAusencia(uri: Uri) {
        val ausencia = _uiState.value.ausenciaParaAdicionarImagem ?: return
        _uiState.update {
            it.copy(
                ausenciaParaAdicionarImagem = null,
                showCameraCapture = false,
                showFotoSourceDialog = false
            )
        }
        viewModelScope.launch {
            val relativePath = salvarImagemAusenciaUseCase(uri, ausencia)
            if (relativePath != null) {
                ausenciaRepository.atualizarImagemUri(
                    ausenciaId = ausencia.id,
                    imagemUri = relativePath,
                    fotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA
                )
                fotoComprovante.enfileirarUploadImagem(
                    entityType = CloudSyncQueueWorker.ENTITY_AUSENCIA_IMAGEM,
                    entityId = ausencia.id,
                    relativePath = relativePath
                )
                carregarPontosDoDia()
                _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_comprovante_salvo_com_sucesso)))
            } else {
                _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_erro_ao_salvar_comprovante)))
            }
        }
    }

    internal fun verAnexoAusencia(ausencia: Ausencia) {
        val imagemUri = ausencia.imagemUri
        if (imagemUri.isNullOrBlank()) {
            viewModelScope.launch {
                _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_esta_ausencia_nao_possui_comprovante)))
            }
            return
        }

        val resolvedPath = resolverPathAusencia(imagemUri)
        _uiState.update {
            it.copy(
                ausenciaParaVisualizarAnexo = ausencia,
                ausenciaAnexoPathResolvido = resolvedPath
            )
        }
    }

    private fun resolverPathAusencia(imagemUri: String): String = when {
        imagemUri.startsWith("content://") || imagemUri.startsWith("file://") -> imagemUri
        imagemUri.startsWith("/") -> imagemUri
        else -> File(
            comprovanteImageStorage.appContext.filesDir,
            "comprovantes/$imagemUri"
        ).absolutePath
    }

    internal fun solicitarRemocaoImagemAusencia(ausencia: Ausencia) {
        _uiState.update {
            it.copy(ausenciaParaRemoverImagem = ausencia)
        }
    }

    internal fun cancelarRemocaoImagemAusencia() {
        _uiState.update {
            it.copy(ausenciaParaRemoverImagem = null)
        }
    }

    internal fun confirmarRemocaoImagemAusencia(ausencia: Ausencia) {
        viewModelScope.launch {
            try {
                val ausenciaAtualizada = ausencia.copy(
                    imagemUri = null
                )

                ausenciaRepository.atualizar(ausenciaAtualizada)

                _uiState.update {
                    it.copy(ausenciaParaRemoverImagem = null)
                }

                _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_comprovante_removido_com_sucesso)))
                carregarPontosDoDia()
            } catch (e: Exception) {
                _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_erro_ao_remover_comprovante)))
            }
        }
    }

    internal fun abrirFerias() {
        val empregoId = _uiState.value.empregoAtivo?.id ?: return
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaFerias(empregoId))
        }
    }

    internal fun editarAusencia(ausencia: Ausencia) {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaEditarAusencia(ausencia.id))
        }
    }

    internal fun solicitarExcluirAusencia(ausencia: Ausencia) {
        if (ausencia.tipo != TipoAusencia.Ferias) {
            _uiState.update {
                it.copy(ausenciaParaExcluir = ausencia, documentosDaAusenciaParaExcluir = 0)
            }
            return
        }
        // Férias: a confirmação diz quantos documentos vão junto; se a contagem falhar, segue sem ela.
        viewModelScope.launch {
            val quantidade = try {
                contarDocumentosFeriasUseCase(ausencia.id)
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Falha ao contar documentos da férias")
                0
            }
            _uiState.update {
                it.copy(ausenciaParaExcluir = ausencia, documentosDaAusenciaParaExcluir = quantidade)
            }
        }
    }

    internal fun cancelarExcluirAusencia() {
        _uiState.update {
            it.copy(ausenciaParaExcluir = null, documentosDaAusenciaParaExcluir = 0)
        }
    }

    internal fun confirmarExcluirAusencia(ausencia: Ausencia) {
        viewModelScope.launch {
            // O caso de uso também apaga os arquivos dos documentos das férias (sem órfãos).
            when (excluirAusenciaUseCase(ausencia)) {
                is ResultadoExcluirAusencia.Sucesso -> {
                    _uiState.update {
                        it.copy(ausenciaParaExcluir = null, documentosDaAusenciaParaExcluir = 0)
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_ausencia_excluida_com_sucesso)))
                    carregarPontosDoDia()
                }

                is ResultadoExcluirAusencia.Erro -> {
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_erro_ao_excluir_ausencia)))
                }
            }
        }
    }

    internal fun fecharVisualizacaoAnexoAusencia() {
        _uiState.update {
            it.copy(ausenciaParaVisualizarAnexo = null, ausenciaAnexoPathResolvido = null)
        }
    }

    internal fun adicionarAnexoAusencia(ausencia: Ausencia) {
        adicionarImagemAusenciaCamera(ausencia)
    }

    internal fun excluirAusencia(ausencia: Ausencia) {
        solicitarExcluirAusencia(ausencia)
    }
}
