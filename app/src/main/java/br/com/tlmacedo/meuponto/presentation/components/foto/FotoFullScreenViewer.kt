// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/foto/FotoFullScreenViewer.kt
package br.com.tlmacedo.meuponto.presentation.components.foto

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.memory.MemoryCache
import coil.request.ImageRequest
import java.io.File

/**
 * Visualizador de foto em tela cheia com zoom, pan e double-tap.
 *
 * Aceita caminho de arquivo local (fotoPath) ou URI arbitrária (imagemUri).
 * Quando imagemUri é fornecida, ela tem prioridade sobre fotoPath.
 *
 * @author Thiago
 * @since 10.0.0
 * @updated 13.0.0 - Suporte a imagemUri, double-tap zoom e botão Editar
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FotoFullScreenViewer(
    fotoPath: String = "",
    imagemUri: String? = null,
    onDismiss: () -> Unit,
    onShare: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var doubleTapZoomed by remember { mutableStateOf(false) }

    val animatedScale by animateFloatAsState(
        targetValue = if (doubleTapZoomed) 2.5f else scale,
        animationSpec = tween(durationMillis = 250),
        label = "zoom"
    )

    val imageModel = remember(fotoPath, imagemUri) {
        when {
            imagemUri != null -> when {
                imagemUri.startsWith("content://") || imagemUri.startsWith("file://") ->
                    Uri.parse(imagemUri)
                imagemUri.startsWith("/") -> File(imagemUri)
                else -> File(imagemUri)
            }
            fotoPath.isNotEmpty() -> File(fotoPath)
            else -> null
        }
    }

    val cacheKey = remember(fotoPath, imagemUri) {
        when {
            imagemUri != null -> imagemUri
            fotoPath.isNotEmpty() -> {
                val f = File(fotoPath)
                "${fotoPath}_${f.lastModified()}"
            }
            else -> null
        }
    }

    // Intercepta o botão/gesto de voltar do sistema — sem isso o usuário fica preso
    BackHandler { onDismiss() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    onEdit?.let {
                        IconButton(onClick = it) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar",
                                tint = Color.White
                            )
                        }
                    }

                    onShare?.let {
                        IconButton(onClick = it) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Compartilhar",
                                tint = Color.White
                            )
                        }
                    }

                    onDelete?.let {
                        IconButton(
                            onClick = it,
                            colors = IconButtonDefaults.iconButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Excluir"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black.copy(alpha = 0.7f)
                ),
                modifier = Modifier.statusBarsPadding()
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (!doubleTapZoomed) {
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            doubleTapZoomed = !doubleTapZoomed
                            if (!doubleTapZoomed) {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageModel)
                    .crossfade(300)
                    .diskCacheKey(cacheKey)
                    .memoryCacheKey(cacheKey)
                    .placeholderMemoryCacheKey(cacheKey?.let { MemoryCache.Key(it) })
                    .allowHardware(true)
                    .build(),
                contentDescription = "Foto em tela cheia",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = animatedScale,
                        scaleY = animatedScale,
                        translationX = if (doubleTapZoomed) 0f else offsetX,
                        translationY = if (doubleTapZoomed) 0f else offsetY
                    ),
                contentScale = ContentScale.Fit
            )
        }
    }
}
