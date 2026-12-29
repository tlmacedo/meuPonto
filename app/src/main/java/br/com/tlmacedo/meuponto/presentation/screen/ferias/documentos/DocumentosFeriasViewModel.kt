// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/DocumentosFeriasViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.AdicionarDocumentoFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ExcluirDocumentoFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ObterDocumentosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ResultadoDocumento
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ResultadoExcluirDocumento
import br.com.tlmacedo.meuponto.util.foto.DocumentScannerWrapper
import br.com.tlmacedo.meuponto.util.foto.DocumentoFeriasStorage
import br.com.tlmacedo.meuponto.util.foto.PhotoCaptureManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * ViewModel da janela de documentos de uma férias.
 *
 * O escaneador e o gerenciador de câmera ficam expostos para a folha (que precisa de Activity e
 * launchers); a lógica de estado fica toda aqui, sem depender de Android além de [Uri].
 */
@HiltViewModel
class DocumentosFeriasViewModel @Inject constructor(
    private val obterDocumentos: ObterDocumentosFeriasUseCase,
    private val adicionarDocumento: AdicionarDocumentoFeriasUseCase,
    private val excluirDocumento: ExcluirDocumentoFeriasUseCase,
    val escaneador: DocumentScannerWrapper,
    val capturaFoto: PhotoCaptureManager,
    private val armazenamento: DocumentoFeriasStorage,
    private val textos: ResolvedorTextos
) : ViewModel() {

    private val _uiState = MutableStateFlow(DocumentosFeriasUiState())
    val uiState: StateFlow<DocumentosFeriasUiState> = _uiState.asStateFlow()

    private var observacao: Job? = null

    /** Passa a observar os documentos da férias [ausenciaId]; reinicia o estado se mudou de férias. */
    fun carregar(ausenciaId: Long) {
        if (observacao != null && _uiState.value.ausenciaId == ausenciaId) return
        observacao?.cancel()
        _uiState.value = DocumentosFeriasUiState(carregando = true, ausenciaId = ausenciaId)
        observacao = viewModelScope.launch {
            obterDocumentos.observar(ausenciaId).collect { lista ->
                // Defesa extra contra vazamento entre férias: só entra o que é desta ausência.
                val ordenada = lista
                    .filter { it.ausenciaId == ausenciaId }
                    .sortedWith(compareByDescending<DocumentoFerias> { it.criadoEm }.thenByDescending { it.id })
                _uiState.update { it.copy(carregando = false, documentos = ordenada) }
            }
        }
    }

    /** Arquivo absoluto do documento (para miniatura, visualizador e compartilhamento); null se inválido. */
    fun arquivoDe(doc: DocumentoFerias): File? = try {
        armazenamento.arquivo(doc.arquivoPath).takeIf { it.exists() }
    } catch (e: IllegalArgumentException) {
        null
    }

    /** Recebeu um arquivo: abre o diálogo de tipo/nome com o tipo sugerido pelo que já existe. */
    fun aoReceberArquivo(uri: Uri) {
        _uiState.update { estado ->
            estado.copy(pendente = DocumentoPendente(uri, sugerirTipo(estado.documentos)))
        }
    }

    private fun sugerirTipo(existentes: List<DocumentoFerias>): TipoDocumentoFerias = when {
        existentes.none { it.tipo == TipoDocumentoFerias.AVISO_FERIAS } -> TipoDocumentoFerias.AVISO_FERIAS
        existentes.none { it.tipo == TipoDocumentoFerias.RECIBO_FERIAS } -> TipoDocumentoFerias.RECIBO_FERIAS
        else -> TipoDocumentoFerias.OUTRO
    }

    fun confirmarAdicao(tipo: TipoDocumentoFerias, nome: String?) {
        val estado = _uiState.value
        val pendente = estado.pendente ?: return
        if (estado.adicionando) return
        // Marca antes de lançar: dois toques seguidos nunca gravam duas vezes.
        _uiState.update { it.copy(adicionando = true, pendente = null) }
        viewModelScope.launch {
            val resultado = adicionarDocumento(estado.ausenciaId, tipo, nome, pendente.uri)
            _uiState.update {
                when (resultado) {
                    is ResultadoDocumento.Sucesso -> it.copy(adicionando = false)
                    is ResultadoDocumento.Recusado -> it.copy(adicionando = false, mensagem = textos.de(resultado.texto))
                    is ResultadoDocumento.Erro -> it.copy(adicionando = false, mensagem = textos.de(resultado.texto))
                    // O armazenamento ainda devolve a frase pronta (C-88, PR 23).
                    is ResultadoDocumento.RecusadoPeloArmazenamento -> it.copy(adicionando = false, mensagem = resultado.mensagem)
                    is ResultadoDocumento.ErroDoArmazenamento -> it.copy(adicionando = false, mensagem = resultado.mensagem)
                }
            }
        }
    }

    fun cancelarAdicao() {
        _uiState.update { it.copy(pendente = null) }
    }

    fun abrir(doc: DocumentoFerias) {
        _uiState.update { it.copy(documentoAberto = doc) }
    }

    fun fecharDocumento() {
        _uiState.update { it.copy(documentoAberto = null) }
    }

    fun excluir(doc: DocumentoFerias) {
        viewModelScope.launch {
            when (val resultado = excluirDocumento(doc.id)) {
                is ResultadoExcluirDocumento.Sucesso -> _uiState.update {
                    if (it.documentoAberto?.id == doc.id) it.copy(documentoAberto = null) else it
                }
                is ResultadoExcluirDocumento.Erro -> _uiState.update { it.copy(mensagem = textos.de(resultado.texto)) }
            }
        }
    }

    fun mostrarMensagem(mensagem: String) {
        _uiState.update { it.copy(mensagem = mensagem) }
    }

    fun limparMensagem() {
        _uiState.update { it.copy(mensagem = null) }
    }
}
