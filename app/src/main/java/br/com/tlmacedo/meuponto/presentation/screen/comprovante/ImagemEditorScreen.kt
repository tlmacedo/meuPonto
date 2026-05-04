package br.com.tlmacedo.meuponto.presentation.screen.comprovante

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Tela de edição moderna de imagens (comprovantes e registros).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagemEditorScreen(
    pontoId: Long,
    onNavigateBack: () -> Unit,
    viewModel: ComprovanteVisualizacaoViewModel = hiltViewModel()
) {
    val ponto by viewModel.ponto.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var rotationVisual by remember { mutableFloatStateOf(0f) }
    var isSaving by remember { mutableStateOf(false) }
    var isImproved by remember { mutableStateOf(false) }
    var isCropMode by remember { mutableStateOf(false) }
    var isDrawMode by remember { mutableStateOf(false) }

    var bitmapOriginal by remember { mutableStateOf<Bitmap?>(null) }
    var bitmapEditado by remember { mutableStateOf<Bitmap?>(null) }

    val drawPaths = remember { mutableStateListOf<PathInfo>() }
    var currentPath by remember { mutableStateOf<Path?>(null) }

    LaunchedEffect(ponto) {
        ponto?.fotoComprovantePath?.let { path ->
            withContext(Dispatchers.IO) {
                val file = File(path)
                if (file.exists()) {
                    bitmapOriginal = BitmapFactory.decodeFile(path)
                    bitmapEditado = bitmapOriginal
                }
            }
        }
    }

    val topBarState = rememberEmpregoTopBarState()

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Editor de Imagem",
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    if (bitmapEditado != null) {
                        IconButton(onClick = {
                            scope.launch {
                                isSaving = true
                                val resBmp = bitmapEditado!!
                                val resultPath = withContext(Dispatchers.IO) {
                                    processarESalvar(resBmp, rotationVisual, isImproved, ponto?.fotoComprovantePath, drawPaths)
                                }
                                viewModel.salvarFoto(pontoId, resultPath)
                                isSaving = false
                                onNavigateBack()
                            }
                        }) {
                            Icon(Icons.Default.Save, "Salvar")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).background(Color.Black)) {
            if (bitmapEditado != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isCropMode, isDrawMode) {
                            if (isDrawMode) {
                                detectDragGestures(
                                    onDragStart = { currentPath = Path().apply { moveTo(it.x, it.y) } },
                                    onDrag = { change, _ -> currentPath?.lineTo(change.position.x, change.position.y); change.consume() },
                                    onDragEnd = { currentPath?.let { drawPaths.add(PathInfo(it, Color.Red)) }; currentPath = null }
                                )
                            } else if (!isCropMode) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(0.5f, 5f)
                                    offset = Offset(offset.x + pan.x, offset.y + pan.y)
                                }
                            }
                        }
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(bitmapEditado).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (isImproved) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
                        modifier = Modifier.fillMaxSize().graphicsLayer(
                            scaleX = scale, scaleY = scale,
                            translationX = offset.x, translationY = offset.y,
                            rotationZ = rotationVisual
                        )
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawPaths.forEach { drawPath(it.path, it.color, style = Stroke(4.dp.toPx())) }
                        currentPath?.let { drawPath(it, Color.Red, style = Stroke(4.dp.toPx())) }
                    }
                }

                Card(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
                    shape = CircleShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                ) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconButton(onClick = { isDrawMode = !isDrawMode; isCropMode = false }) {
                            Icon(Icons.Default.Brush, "Desenhar", tint = if (isDrawMode) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                        }
                        IconButton(onClick = { isImproved = !isImproved }) {
                            Icon(Icons.Default.AutoAwesome, "Melhorar", tint = if (isImproved) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                        }
                        IconButton(onClick = { rotationVisual = (rotationVisual - 90f) % 360f }) {
                            Icon(Icons.AutoMirrored.Filled.RotateLeft, "Girar")
                        }
                        IconButton(onClick = {
                            scale = 1f; offset = Offset.Zero; rotationVisual = 0f
                            isImproved = false; isCropMode = false; isDrawMode = false
                            drawPaths.clear(); bitmapEditado = bitmapOriginal
                        }) {
                            Icon(Icons.Default.Refresh, "Resetar")
                        }
                    }
                }
            }

            if (isSaving) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black.copy(alpha = 0.5f)) {
                    Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }
        }
    }
}

private suspend fun processarESalvar(
    bitmap: Bitmap,
    rotation: Float,
    improved: Boolean,
    originalPath: String?,
    drawPaths: List<PathInfo>
): String {
    return withContext(Dispatchers.IO) {
        var resultBmp = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
        if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            val rotated = Bitmap.createBitmap(resultBmp, 0, 0, resultBmp.width, resultBmp.height, matrix, true)
            resultBmp.recycle(); resultBmp = rotated
        }
        // (Nota: Aplicação real de melhoria e desenhos no bitmap requer mapeamento de coordenadas)
        val file = File(originalPath ?: "")
        val newFile = File(file.parentFile, "IMG_EDIT_${System.currentTimeMillis()}.jpg")
        FileOutputStream(newFile).use { resultBmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        resultBmp.recycle(); newFile.absolutePath
    }
}

private data class PathInfo(val path: Path, val color: Color)
