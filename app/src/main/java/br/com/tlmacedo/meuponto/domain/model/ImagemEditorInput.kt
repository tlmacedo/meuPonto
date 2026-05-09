package br.com.tlmacedo.meuponto.domain.model

import android.net.Uri
import java.io.File

/**
 * Entrada universal para o editor de imagem.
 *
 * Unifica comprovantes de ponto e de ausência num único editor.
 */
sealed class ImagemEditorInput {

    /** Comprovante de ponto — carregado via PontoRepository */
    data class ComprovatePonto(val pontoId: Long) : ImagemEditorInput()

    /** Comprovante de ausência — carregado via AusenciaRepository */
    data class ComprovantAusencia(val ausenciaId: Long) : ImagemEditorInput()

    fun toRouteType(): String = when (this) {
        is ComprovatePonto -> "ponto"
        is ComprovantAusencia -> "ausencia"
    }

    fun toRouteId(): Long = when (this) {
        is ComprovatePonto -> pontoId
        is ComprovantAusencia -> ausenciaId
    }

    companion object {
        fun fromRoute(type: String, id: Long): ImagemEditorInput = when (type) {
            "ausencia" -> ComprovantAusencia(id)
            else -> ComprovatePonto(id)
        }
    }
}
