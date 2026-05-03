package br.com.tlmacedo.meuponto.presentation.components.imagem

import androidx.compose.ui.geometry.Offset
import br.com.tlmacedo.meuponto.domain.model.imagem.ImagemEditAction

/**
 * Estado visual do editor de imagem.
 *
 * Mantém transformações de visualização e trilhas de desenho.
 */
data class ImageEditorState(
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val offset: Offset = Offset.Zero,
    val drawingPaths: List<List<Offset>> = emptyList(),
    val currentPath: List<Offset> = emptyList(),
    val actions: List<ImagemEditAction> = emptyList()
)

