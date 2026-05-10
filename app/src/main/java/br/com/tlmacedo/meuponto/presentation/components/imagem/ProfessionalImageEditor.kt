package br.com.tlmacedo.meuponto.presentation.components.imagem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.imagem.ImagemEditAction
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.io.File

/**
 * Editor visual de imagem para comprovantes.
 *
 * Recursos atuais:
 * - zoom;
 * - pan;
 * - rotação;
 * - desenho/anotação;
 * - reset visual;
 * - ação de salvar delegada ao chamador.
 *
 * Crop real e persistência são tratados fora do componente visual,
 * para manter UI separada da camada de armazenamento.
 */
@Composable
fun ProfessionalImageEditor(
    imageFile: File,
    modifier: Modifier = Modifier,
    onSave: (ImageEditorState) -> Unit,
    onCropRequested: () -> Unit = {}
) {
    var state by remember { mutableStateOf(ImageEditorState()) }
    var drawingMode by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(imageFile)
                .diskCacheKey("${imageFile.absolutePath}_${imageFile.lastModified()}")
                .memoryCacheKey("${imageFile.absolutePath}_${imageFile.lastModified()}")
                .allowHardware(false)
                .build(),
            contentDescription = "Editor de imagem",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(drawingMode) {
                    if (!drawingMode) {
                        detectTransformGestures { _, pan, zoom, rotate ->
                            state = state.copy(
                                scale = (state.scale * zoom).coerceIn(0.5f, 6f),
                                rotation = state.rotation + rotate,
                                offset = state.offset + pan,
                                actions = state.actions + ImagemEditAction.ZOOM_VISUAL
                            )
                        }
                    }
                }
                .graphicsLayer {
                    scaleX = state.scale
                    scaleY = state.scale
                    rotationZ = state.rotation
                    translationX = state.offset.x
                    translationY = state.offset.y
                }
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(drawingMode) {
                    if (drawingMode) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                state = state.copy(currentPath = listOf(offset))
                            },
                            onDrag = { change, _ ->
                                state = state.copy(
                                    currentPath = state.currentPath + change.position
                                )
                            },
                            onDragEnd = {
                                state = state.copy(
                                    drawingPaths = state.drawingPaths + listOf(state.currentPath),
                                    currentPath = emptyList(),
                                    actions = state.actions + ImagemEditAction.DESENHAR
                                )
                            }
                        )
                    }
                }
        ) {
            fun drawOffsets(offsets: List<Offset>) {
                if (offsets.size < 2) return

                val path = Path().apply {
                    moveTo(offsets.first().x, offsets.first().y)
                    offsets.drop(1).forEach { lineTo(it.x, it.y) }
                }

                drawPath(
                    path = path,
                    color = Color.Yellow,
                    style = Stroke(width = 5f)
                )
            }

            state.drawingPaths.flatten().forEach { _ -> }
            state.drawingPaths.forEach { drawOffsets(it) }
            drawOffsets(state.currentPath)
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FloatingActionButton(
                    onClick = {
                        state = state.copy(
                            rotation = state.rotation + 90f,
                            actions = state.actions + ImagemEditAction.ROTACIONAR
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Rotate90DegreesCw, contentDescription = "Girar")
                }

                FloatingActionButton(
                    onClick = {
                        drawingMode = !drawingMode
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp),
                    containerColor = if (drawingMode) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Icon(Icons.Default.Brush, contentDescription = "Desenhar")
                }

                FloatingActionButton(
                    onClick = {
                        state = state.copy(actions = state.actions + ImagemEditAction.RECORTAR)
                        onCropRequested()
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Crop, contentDescription = "Recortar")
                }

                FloatingActionButton(
                    onClick = {
                        state = ImageEditorState(actions = state.actions + ImagemEditAction.RESETAR)
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Resetar")
                }

                FloatingActionButton(
                    onClick = {
                        onSave(
                            state.copy(
                                actions = state.actions + ImagemEditAction.SALVAR_VERSAO_EDITADA
                            )
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Salvar")
                }
            }
        }
    }
}

