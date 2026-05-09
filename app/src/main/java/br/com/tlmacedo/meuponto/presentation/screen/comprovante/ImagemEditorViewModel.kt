package br.com.tlmacedo.meuponto.presentation.screen.comprovante

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.ImagemEditorInput
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.util.foto.AusenciaImageStorage
import br.com.tlmacedo.meuponto.util.foto.ImageOrientationCorrector
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import javax.inject.Inject

/**
 * ViewModel universal do editor de imagem.
 *
 * Suporta comprovantes de ponto e de ausência via [ImagemEditorInput].
 */
@HiltViewModel
class ImagemEditorViewModel @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val ausenciaImageStorage: AusenciaImageStorage,
    private val orientationCorrector: ImageOrientationCorrector,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val MAX_EDIT_DIMENSION = 1920
    }

    val input: ImagemEditorInput = ImagemEditorInput.fromRoute(
        type = checkNotNull(savedStateHandle[MeuPontoDestinations.ARG_EDITOR_TYPE]),
        id = checkNotNull(savedStateHandle[MeuPontoDestinations.ARG_EDITOR_ID])
    )

    sealed class EstadoImagem {
        data object Carregando : EstadoImagem()
        data class Carregada(val caminhoAbsoluto: String) : EstadoImagem()
        data object SemImagem : EstadoImagem()
        data class Erro(val mensagem: String) : EstadoImagem()
    }

    private val _estadoImagem = MutableStateFlow<EstadoImagem>(EstadoImagem.Carregando)
    val estadoImagem = _estadoImagem.asStateFlow()

    private val _salvando = MutableStateFlow(false)
    val salvando = _salvando.asStateFlow()

    init {
        carregarImagem()
    }

    private fun carregarImagem() {
        viewModelScope.launch {
            try {
                val caminho = when (val inp = input) {
                    is ImagemEditorInput.ComprovatePonto -> {
                        val ponto = pontoRepository.buscarPorId(inp.pontoId)
                        ponto?.fotoComprovantePath
                    }
                    is ImagemEditorInput.ComprovantAusencia -> {
                        val ausencia = ausenciaRepository.buscarPorId(inp.ausenciaId)
                        ausencia?.imagemUri?.let { uri ->
                            // Se for caminho relativo de ausência, resolve para absoluto
                            if (uri.startsWith("ausencias/") || uri.startsWith("comprovantes/")) {
                                ausenciaImageStorage.getAbsoluteFile(uri).absolutePath
                            } else uri
                        }
                    }
                }
                _estadoImagem.value = if (!caminho.isNullOrBlank()) {
                    EstadoImagem.Carregada(resolverCaminhoAbsoluto(caminho))
                } else {
                    EstadoImagem.SemImagem
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar imagem no editor")
                _estadoImagem.value = EstadoImagem.Erro(e.message ?: "Erro desconhecido")
            }
        }
    }

    /**
     * Carrega o bitmap do arquivo para edição com inSampleSize correto e correção EXIF.
     * Deve ser chamado após [estadoImagem] emitir [EstadoImagem.Carregada].
     */
    suspend fun carregarBitmapEditavel(): Bitmap? = withContext(Dispatchers.IO) {
        val estado = _estadoImagem.value
        if (estado !is EstadoImagem.Carregada) return@withContext null
        val file = File(estado.caminhoAbsoluto)
        if (!file.exists()) return@withContext null

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)

        // Power-of-2 inSampleSize capped at MAX_EDIT_DIMENSION
        var sampleSize = 1
        if (options.outHeight > MAX_EDIT_DIMENSION || options.outWidth > MAX_EDIT_DIMENSION) {
            val halfH = options.outHeight / 2
            val halfW = options.outWidth / 2
            while (halfH / sampleSize >= MAX_EDIT_DIMENSION &&
                halfW / sampleSize >= MAX_EDIT_DIMENSION
            ) {
                sampleSize *= 2
            }
        }
        options.inJustDecodeBounds = false
        options.inSampleSize = sampleSize

        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: return@withContext null

        // Apply EXIF orientation correction (prevents rotated-image bug)
        val orientation = orientationCorrector.getOrientation(file)
        return@withContext if (orientation != ExifInterface.ORIENTATION_NORMAL) {
            val corrected = orientationCorrector.correctOrientation(bitmap, orientation)
            if (corrected !== bitmap) bitmap.recycle()
            corrected
        } else {
            bitmap
        }
    }

    /** Persiste o bitmap editado e atualiza o repositório correspondente. */
    suspend fun salvarBitmapEditado(bitmapEditado: Bitmap): Boolean {
        _salvando.value = true
        return try {
            val caminhoPersistido = when (val inp = input) {
                is ImagemEditorInput.ComprovatePonto -> {
                    val ponto = pontoRepository.buscarPorId(inp.pontoId) ?: return false
                    val original = (_estadoImagem.value as? EstadoImagem.Carregada)?.caminhoAbsoluto
                    val novoArquivo = criarArquivoEditado(original)
                    salvarBitmapEmArquivo(bitmapEditado, novoArquivo)
                    pontoRepository.atualizarFotoComprovante(
                        pontoId = ponto.id,
                        fotoPath = novoArquivo.absolutePath,
                        fotoOrigem = FotoOrigem.EDITADA
                    )
                    novoArquivo.absolutePath
                }
                is ImagemEditorInput.ComprovantAusencia -> {
                    val ausencia = ausenciaRepository.buscarPorId(inp.ausenciaId) ?: return false
                    val relativePath = ausenciaImageStorage.saveFromBitmap(
                        bitmap = bitmapEditado,
                        empregoId = ausencia.empregoId,
                        ausenciaId = ausencia.id,
                        data = ausencia.dataInicio
                    ) ?: return false
                    ausenciaRepository.atualizarImagemUri(
                        ausenciaId = ausencia.id,
                        imagemUri = relativePath,
                        fotoOrigem = FotoOrigem.EDITADA
                    )
                    ausenciaImageStorage.getAbsoluteFile(relativePath).absolutePath
                }
            }
            _estadoImagem.value = EstadoImagem.Carregada(caminhoPersistido)
            true
        } catch (e: Exception) {
            Timber.e(e, "Erro ao salvar imagem editada")
            false
        } finally {
            _salvando.value = false
        }
    }

    private fun resolverCaminhoAbsoluto(caminho: String): String {
        val file = File(caminho)
        return if (file.isAbsolute) caminho
        else ausenciaImageStorage.getAbsoluteFile(caminho).absolutePath
    }

    private fun criarArquivoEditado(originalPath: String?): File {
        val original = if (!originalPath.isNullOrBlank()) File(originalPath) else null
        val dir = original?.parentFile ?: ausenciaImageStorage.getRootDirectory()
        val ts = System.currentTimeMillis()
        val baseName = original?.nameWithoutExtension ?: "img"
        return File(dir, "${baseName}_editado_$ts.jpg")
    }

    private fun salvarBitmapEmArquivo(bitmap: Bitmap, file: File) {
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
    }
}
