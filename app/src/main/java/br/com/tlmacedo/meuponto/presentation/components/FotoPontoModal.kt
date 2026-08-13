// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/FotoPontoModal.kt
package br.com.tlmacedo.meuponto.presentation.components

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rotate90DegreesCcw
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.tlmacedo.meuponto.presentation.components.theme.safeDialogBounds
import br.com.tlmacedo.meuponto.presentation.util.criarIntentCompartilhamento
import br.com.tlmacedo.meuponto.presentation.util.prepararArquivoParaCompartilhar
import br.com.tlmacedo.meuponto.util.foto.ExifDataWriter
import br.com.tlmacedo.meuponto.util.foto.FotoExifMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

@Composable
fun FotoPontoModal(
    tipoDescricao: String,
    subtitulo: String? = null,
    fotoPath: String?,
    onDismiss: () -> Unit,
    onSalvarFoto: ((String) -> Unit)? = null
) {
    val temFoto = !fotoPath.isNullOrBlank() && File(fotoPath).exists()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var isSaving by remember { mutableStateOf(false) }
    var bitmapOriginal by remember { mutableStateOf<Bitmap?>(null) }
    var bitmapAtual by remember { mutableStateOf<Bitmap?>(null) }
    var hasChanges by remember { mutableStateOf(false) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    fun resetVisualizacao() {
        scale = 1f
        offset = Offset.Zero
    }

    fun girarImagem() {
        val atual = bitmapAtual ?: return

        val matrix = Matrix().apply { postRotate(90f) }
        val girada = Bitmap.createBitmap(
            atual,
            0,
            0,
            atual.width,
            atual.height,
            matrix,
            true
        )

        bitmapAtual = girada
        hasChanges = true
        resetVisualizacao()
    }

    fun compartilharFoto() {
        val atual = bitmapAtual
        val path = fotoPath
        if (atual == null || path.isNullOrBlank()) return

        scope.launch {
            try {
                val exifWriter = ExifDataWriter()
                val metadata = FotoExifMetadata(
                    description = tipoDescricao + (subtitulo?.let { " - $it" } ?: "")
                )

                val arquivoParaCompartilhar = withContext(Dispatchers.IO) {
                    if (hasChanges) {
                        // A rotação feita pelo usuário só existe em memória até "Salvar";
                        // gera um arquivo temporário em cache para compartilhar a versão atual.
                        val tempFile = File(
                            context.cacheDir,
                            "share_comprovante_${System.currentTimeMillis()}.jpg"
                        )
                        FileOutputStream(tempFile).use { out ->
                            atual.compress(Bitmap.CompressFormat.JPEG, 92, out)
                        }
                        exifWriter.writeMetadata(tempFile, metadata)
                        tempFile
                    } else {
                        prepararArquivoParaCompartilhar(context, File(path), exifWriter, metadata)
                    }
                }

                val intent =
                    criarIntentCompartilhamento(context, arquivoParaCompartilhar, tipoDescricao)
                context.startActivity(Intent.createChooser(intent, "Compartilhar Comprovante"))
                Timber.i("evento=foto_comprovante_compartilhar_sucesso path=$path hasChanges=$hasChanges")
            } catch (e: Exception) {
                Timber.e(e, "evento=foto_comprovante_compartilhar_falha path=$path")
                Toast.makeText(context, "Erro ao compartilhar: ${e.message}", Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }

    LaunchedEffect(fotoPath) {
        if (temFoto) {
            val decoded = withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(fotoPath)
            }

            bitmapOriginal = decoded
            bitmapAtual = decoded
        } else {
            bitmapOriginal = null
            bitmapAtual = null
        }

        hasChanges = false
        isSaving = false
        resetVisualizacao()
    }

    Dialog(
        onDismissRequest = {
            if (!isSaving) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !isSaving,
            dismissOnClickOutside = !isSaving,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f)
                .safeDialogBounds(horizontal = 12.dp, vertical = 12.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                FotoModalHeader(
                    tipoDescricao = tipoDescricao,
                    subtitulo = subtitulo,
                    isSaving = isSaving,
                    canShare = temFoto && bitmapAtual != null,
                    onShare = ::compartilharFoto,
                    onDismiss = onDismiss
                )

                HorizontalDivider()

                if (temFoto && bitmapAtual != null) {
                    FotoModalToolbar(
                        canEdit = onSalvarFoto != null && !isSaving,
                        onZoomOut = {
                            scale = (scale / 1.25f).coerceIn(0.5f, 6f)
                        },
                        onZoomIn = {
                            scale = (scale * 1.25f).coerceIn(0.5f, 6f)
                        },
                        onRotate = ::girarImagem,
                        onReset = ::resetVisualizacao
                    )

                    HorizontalDivider()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        bitmapAtual?.let { bitmap ->
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Imagem",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = scale,
                                        scaleY = scale,
                                        translationX = offset.x,
                                        translationY = offset.y
                                    )
                                    .pointerInput(isSaving) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            if (!isSaving) {
                                                scale = (scale * zoom).coerceIn(0.5f, 6f)
                                                offset += pan
                                            }
                                        }
                                    }
                            )
                        }

                        if (isSaving) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Color.White)
                            }
                        }
                    }
                } else {
                    FotoIndisponivelContent()
                }

                HorizontalDivider()

                FotoModalFooter(
                    temFoto = temFoto,
                    isSaving = isSaving,
                    hasChanges = hasChanges && onSalvarFoto != null,
                    onDismiss = onDismiss,
                    onSalvar = {
                        val atual = bitmapAtual
                        val path = fotoPath

                        if (atual == null || path.isNullOrBlank() || onSalvarFoto == null) {
                            onDismiss()
                            return@FotoModalFooter
                        }

                        isSaving = true

                        scope.launch {
                            try {
                                val novoPath = withContext(Dispatchers.IO) {
                                    val originalFile = File(path)
                                    val parent = originalFile.parentFile ?: originalFile.parentFile
                                    val timestamp = System.currentTimeMillis()
                                    val outputFile = File(
                                        parent,
                                        "IMG_EDIT_$timestamp.jpg"
                                    )

                                    FileOutputStream(outputFile).use { out ->
                                        atual.compress(
                                            Bitmap.CompressFormat.JPEG,
                                            92,
                                            out
                                        )
                                    }

                                    outputFile.absolutePath
                                }

                                onSalvarFoto.invoke(novoPath)
                                onDismiss()
                            } catch (e: Exception) {
                                Timber.e(e, "Erro ao salvar imagem editada")
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FotoModalHeader(
    tipoDescricao: String,
    subtitulo: String?,
    isSaving: Boolean,
    canShare: Boolean,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.Photo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Column {
                Text(
                    text = tipoDescricao,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                if (!subtitulo.isNullOrBlank()) {
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        IconButton(
            onClick = onShare,
            enabled = canShare && !isSaving
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Compartilhar"
            )
        }

        IconButton(
            onClick = onDismiss,
            enabled = !isSaving
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Fechar"
            )
        }
    }
}

@Composable
private fun FotoModalToolbar(
    canEdit: Boolean,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onRotate: () -> Unit,
    onReset: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onZoomOut) {
            Icon(
                imageVector = Icons.Default.ZoomOut,
                contentDescription = "Diminuir zoom"
            )
        }

        IconButton(onClick = onZoomIn) {
            Icon(
                imageVector = Icons.Default.ZoomIn,
                contentDescription = "Aumentar zoom"
            )
        }

        VerticalDivider(
            modifier = Modifier.height(28.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        IconButton(
            onClick = onRotate,
            enabled = canEdit
        ) {
            Icon(
                imageVector = Icons.Default.Rotate90DegreesCcw,
                contentDescription = "Girar imagem"
            )
        }

        IconButton(onClick = onReset) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Resetar visualização"
            )
        }
    }
}

@Composable
private fun ColumnScope.FotoIndisponivelContent() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.HideImage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(64.dp)
            )

            Text(
                text = "Imagem não disponível",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "O arquivo não foi encontrado ou foi removido.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FotoModalFooter(
    temFoto: Boolean,
    isSaving: Boolean,
    hasChanges: Boolean,
    onDismiss: () -> Unit,
    onSalvar: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onDismiss,
            enabled = !isSaving
        ) {
            Text(if (hasChanges) "Cancelar" else "Fechar")
        }

        if (hasChanges) {
            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onSalvar,
                enabled = !isSaving && temFoto
            ) {
                Text(if (isSaving) "Salvando..." else "Salvar")
            }
        }
    }
}
