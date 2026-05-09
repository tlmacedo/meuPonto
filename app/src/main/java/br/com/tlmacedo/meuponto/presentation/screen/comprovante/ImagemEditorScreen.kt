package br.com.tlmacedo.meuponto.presentation.screen.comprovante

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Estrutura de dados para o realçador
private data class HighlightStroke(val color: Color, val points: List<Offset>)

/**
 * Editor universal de imagem — suporta comprovantes de ponto e de ausência.
 *
 * O contexto (ponto / ausência) é lido via [ImagemEditorViewModel] que recebe
 * os argumentos de navegação (editorType, editorId) via [SavedStateHandle].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagemEditorScreen(
    onNavigateBack: () -> Unit,
    viewModel: ImagemEditorViewModel = hiltViewModel()
) {
    val estadoImagem by viewModel.estadoImagem.collectAsStateWithLifecycle()
    val salvando by viewModel.salvando.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current // Adicionado para toPx()

    BackHandler { onNavigateBack() }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var rotationVisual by remember { mutableFloatStateOf(0f) }
    var isImproved by remember { mutableStateOf(false) }
    var isDrawMode by remember { mutableStateOf(false) }
    var isCropMode by remember { mutableStateOf(false) }

    // REMOVIDOS: isTextMode, textAnnotations, showTextDialog, textInputPendingOffset, textInputTemp

    // ADICIONADOS: Estados para o realçador
    var isHighlightMode by remember { mutableStateOf(false) }
    val highlightStrokes = remember { mutableStateListOf<HighlightStroke>() }
    var currentHighlightPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val highlightColors = remember {
        listOf(
            Color(0xFFFFFF00), // amarelo
            Color(0xFF00FF00), // verde
            Color(0xFFFF69B4), // rosa
            Color(0xFF00FFFF)  // ciano
        )
    }
    var highlightColorIndex by remember { mutableIntStateOf(0) }
    val highlightColor = highlightColors[highlightColorIndex]


    var bitmapOriginal by remember { mutableStateOf<Bitmap?>(null) }
    var bitmapAtual by remember { mutableStateOf<Bitmap?>(null) }

    val drawStrokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    var imageLayoutRect by remember { mutableStateOf(Rect.Zero) }
    var cropRect by remember { mutableStateOf<Rect?>(null) }
    var cropActive by remember { mutableStateOf(false) }

    var doubleTapZoom by remember { mutableStateOf(false) }
    val animatedScale by animateFloatAsState(
        targetValue = if (doubleTapZoom) 2.5f else 1f,
        animationSpec = tween(250),
        label = "double_tap_zoom"
    )

    LaunchedEffect(estadoImagem) {
        if (estadoImagem is ImagemEditorViewModel.EstadoImagem.Carregada) {
            val bmp = viewModel.carregarBitmapEditavel()
            bitmapOriginal = bmp
            bitmapAtual = bmp
        }
    }

    LaunchedEffect(animatedScale) { if (doubleTapZoom) scale = animatedScale }

    val topBarState = rememberEmpregoTopBarState()

    fun resetarTudo() {
        scale = 1f; offset = Offset.Zero; rotationVisual = 0f
        isImproved = false; isCropMode = false; isDrawMode = false; isHighlightMode = false // Atualizado
        drawStrokes.clear(); currentStrokePoints = emptyList()
        highlightStrokes.clear(); currentHighlightPoints = emptyList() // Adicionado
        // REMOVIDO: textAnnotations = emptyList(); showTextDialog = false
        cropRect = null; cropActive = false; doubleTapZoom = false
        bitmapAtual = bitmapOriginal
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Editor de Imagem",
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    if (bitmapAtual != null) {
                        IconButton(onClick = {
                            scope.launch {
                                val bmpFinal = processarESalvar(
                                    bitmapOriginal = bitmapAtual!!,
                                    rotation = rotationVisual,
                                    improved = isImproved,
                                    cropRect = if (cropActive) cropRect else null,
                                    imageLayoutRect = imageLayoutRect,
                                    drawStrokes = drawStrokes,
                                    highlightStrokes = highlightStrokes.toList() // Passando highlights
                                )
                                val ok = viewModel.salvarBitmapEditado(bmpFinal)
                                if (ok) onNavigateBack()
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
            when (val estado = estadoImagem) {
                is ImagemEditorViewModel.EstadoImagem.Carregando -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
                is ImagemEditorViewModel.EstadoImagem.SemImagem -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Sem imagem disponível", color = Color.White)
                    }
                }
                is ImagemEditorViewModel.EstadoImagem.Erro -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Erro: ${estado.mensagem}", color = Color.Red)
                    }
                }
                is ImagemEditorViewModel.EstadoImagem.Carregada -> {
                    if (bitmapAtual == null) {
                        // Mostra preview via Coil (do cache) enquanto o bitmap decodifica em background
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(File(estado.caminhoAbsoluto))
                                    .diskCacheKey("${estado.caminhoAbsoluto}_${File(estado.caminhoAbsoluto).lastModified()}")
                                    .memoryCacheKey("${estado.caminhoAbsoluto}_${File(estado.caminhoAbsoluto).lastModified()}")
                                    .allowHardware(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            CircularProgressIndicator(
                                color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(isCropMode, isDrawMode, isHighlightMode) { // Atualizado chaves
                                    when {
                                        isDrawMode -> detectDragGestures(
                                            onDragStart = { currentStrokePoints = listOf(it) },
                                            onDrag = { change, _ ->
                                                currentStrokePoints = currentStrokePoints + change.position
                                                change.consume()
                                            },
                                            onDragEnd = {
                                                if (currentStrokePoints.size > 1) {
                                                    drawStrokes.add(currentStrokePoints)
                                                }
                                                currentStrokePoints = emptyList()
                                            }
                                        )
                                        isHighlightMode -> detectDragGestures( // Adicionado
                                            onDragStart = { currentHighlightPoints = listOf(it) },
                                            onDrag = { change, _ ->
                                                currentHighlightPoints = currentHighlightPoints + change.position
                                                change.consume()
                                            },
                                            onDragEnd = {
                                                if (currentHighlightPoints.size > 1) {
                                                    highlightStrokes.add(HighlightStroke(highlightColor, currentHighlightPoints))
                                                }
                                                currentHighlightPoints = emptyList()
                                            }
                                        )
                                        !isCropMode -> detectTransformGestures { _, pan, zoom, _ -> // Simplificado
                                            scale = (scale * zoom).coerceIn(0.5f, 5f)
                                            offset = Offset(offset.x + pan.x, offset.y + pan.y)
                                        }
                                        else -> Unit
                                    }
                                }
                                .pointerInput(isDrawMode, isCropMode, isHighlightMode) { // Atualizado chaves
                                    detectTapGestures(
                                        // REMOVIDO: onTap para texto
                                        onDoubleTap = {
                                            if (!isDrawMode && !isCropMode && !isHighlightMode) { // Atualizado
                                                doubleTapZoom = !doubleTapZoom
                                                if (!doubleTapZoom) { scale = 1f; offset = Offset.Zero }
                                            }
                                        }
                                    )
                                }
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(bitmapAtual)
                                    .allowHardware(false) // Canvas ops exigem bitmap em software
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                colorFilter = if (isImproved)
                                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                                else null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = scale, scaleY = scale,
                                        translationX = offset.x, translationY = offset.y,
                                        rotationZ = rotationVisual
                                    )
                                    .onGloballyPositioned { coords ->
                                        val pos = coords.positionInRoot()
                                        imageLayoutRect = Rect(
                                            left = pos.x, top = pos.y,
                                            right = pos.x + coords.size.width,
                                            bottom = pos.y + coords.size.height
                                        )
                                        if (cropRect == null) cropRect = imageLayoutRect
                                    }
                            )

                            // Overlay de desenho livre e highlight
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                // Highlights salvos e atual
                                val highlightStrokeStyle = Stroke(width = with(density) { 36.dp.toPx() }, cap = StrokeCap.Square, join = StrokeJoin.Round)

                                (highlightStrokes + if (currentHighlightPoints.size > 1)
                                    listOf(HighlightStroke(highlightColor, currentHighlightPoints)) else emptyList()
                                        ).forEach { (color, pts) ->
                                        if (pts.size > 1) {
                                            val path = Path().apply {
                                                moveTo(pts[0].x, pts[0].y)
                                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                                            }
                                            drawPath(path, color.copy(alpha = 0.4f), style = highlightStrokeStyle)
                                        }
                                    }

                                // Traços de pincel (existentes)
                                val strokeStyle = Stroke(with(density) { 4.dp.toPx() })
                                (drawStrokes + if (currentStrokePoints.size > 1)
                                    listOf(currentStrokePoints) else emptyList()
                                        ).forEach { pts ->
                                        if (pts.size > 1) {
                                            val path = Path().apply {
                                                moveTo(pts[0].x, pts[0].y)
                                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                                            }
                                            drawPath(path, Color.Red, style = strokeStyle)
                                        }
                                    }
                                // REMOVIDO: Bloco de texto
                            }

                            if (isCropMode && cropRect != null) {
                                CropOverlay(
                                    cropRect = cropRect!!,
                                    onCropChange = { cropRect = it },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // REMOVIDO: AlertDialog de texto

                        // Seletor de cores para o realçador
                        if (isHighlightMode) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 96.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                highlightColors.forEachIndexed { index, color ->
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .then(
                                                if (highlightColorIndex == index)
                                                    Modifier.border(3.dp, Color.White, CircleShape)
                                                else Modifier
                                            )
                                            .pointerInput(Unit) {
                                                detectTapGestures { highlightColorIndex = index }
                                            }
                                    )
                                }
                            }
                        }

                        // Barra de ferramentas flutuante
                        Card(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 24.dp),
                            shape = RoundedCornerShape(32.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            ),
                            elevation = CardDefaults.cardElevation(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ToolButton(Icons.Default.Brush, "Desenhar", active = isDrawMode) {
                                    isDrawMode = !isDrawMode; isCropMode = false; isHighlightMode = false // Atualizado
                                }
                                // REMOVIDO: ToolButton de texto
                                ToolButton(Icons.Default.Highlight, "Realçar", active = isHighlightMode) { // Adicionado
                                    isHighlightMode = !isHighlightMode; isDrawMode = false; isCropMode = false
                                }
                                ToolButton(Icons.Default.Crop, "Recortar", active = isCropMode) {
                                    isCropMode = !isCropMode; isDrawMode = false; isHighlightMode = false // Atualizado
                                    cropActive = isCropMode
                                    if (isCropMode) cropRect = imageLayoutRect
                                }
                                ToolButton(Icons.Default.AutoAwesome, "Melhorar", active = isImproved) {
                                    isImproved = !isImproved
                                }
                                ToolButton(Icons.AutoMirrored.Filled.RotateLeft, "Girar") {
                                    rotationVisual = (rotationVisual - 90f) % 360f
                                }
                                ToolButton(
                                    Icons.AutoMirrored.Filled.Undo, "Desfazer",
                                    enabled = drawStrokes.isNotEmpty() || highlightStrokes.isNotEmpty() // Atualizado
                                ) {
                                    if (isHighlightMode && highlightStrokes.isNotEmpty()) { // Lógica de desfazer para highlight
                                        highlightStrokes.removeLastOrNull()
                                    } else if (drawStrokes.isNotEmpty()) { // Lógica de desfazer para desenho
                                        drawStrokes.removeLastOrNull()
                                    }
                                }
                                ToolButton(Icons.Default.Refresh, "Resetar") { resetarTudo() }
                            }
                        }
                    }
                }
            }

            if (salvando) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black.copy(alpha = 0.6f)) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color.White)
                            Spacer(Modifier.height(12.dp))
                            Text("Salvando...", color = Color.White, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .clip(CircleShape)
            .then(
                if (active) Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                else Modifier
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = when {
                !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                active -> MaterialTheme.colorScheme.primary
                else -> LocalContentColor.current
            }
        )
    }
}

@Composable
private fun CropOverlay(
    cropRect: Rect,
    onCropChange: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Color.Black.copy(alpha = 0.5f))
            drawRect(Color.Transparent, topLeft = cropRect.topLeft, size = cropRect.size)
            val border = Stroke(2.dp.toPx()) // Usando o density do DrawScope
            drawRect(Color.White, topLeft = cropRect.topLeft, size = cropRect.size, style = border)
            val thirdW = cropRect.width / 3f
            val thirdH = cropRect.height / 3f
            repeat(2) { i ->
                val x = cropRect.left + thirdW * (i + 1)
                val y = cropRect.top + thirdH * (i + 1)
                drawLine(Color.White.copy(alpha = 0.4f), Offset(x, cropRect.top), Offset(x, cropRect.bottom), strokeWidth = 0.5.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.4f), Offset(cropRect.left, y), Offset(cropRect.right, y), strokeWidth = 0.5.dp.toPx())
            }
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.7f))
                .pointerInput(cropRect) {
                    detectDragGestures { _, drag ->
                        onCropChange(
                            Rect(
                                cropRect.left + drag.x, cropRect.top + drag.y,
                                cropRect.right + drag.x, cropRect.bottom + drag.y
                            )
                        )
                    }
                }
        )
    }
}

private suspend fun processarESalvar(
    bitmapOriginal: Bitmap,
    rotation: Float,
    improved: Boolean,
    cropRect: Rect?,
    imageLayoutRect: Rect,
    drawStrokes: List<List<Offset>>,
    highlightStrokes: List<HighlightStroke>  // novo parâmetro
): Bitmap = withContext(Dispatchers.IO) {
    var result = bitmapOriginal.copy(bitmapOriginal.config ?: Bitmap.Config.ARGB_8888, true)

    // 1. Rotação
    if (rotation != 0f) {
        val m = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(result, 0, 0, result.width, result.height, m, true)
        result.recycle(); result = rotated
    }

    // 2. Crop: coordenadas de tela → bitmap
    if (cropRect != null && imageLayoutRect.width > 0f && imageLayoutRect.height > 0f) {
        val sx = result.width / imageLayoutRect.width
        val sy = result.height / imageLayoutRect.height
        val left = ((cropRect.left - imageLayoutRect.left) * sx).toInt().coerceAtLeast(0)
        val top = ((cropRect.top - imageLayoutRect.top) * sy).toInt().coerceAtLeast(0)
        val right = ((cropRect.right - imageLayoutRect.left) * sx).toInt().coerceAtMost(result.width)
        val bottom = ((cropRect.bottom - imageLayoutRect.top) * sy).toInt().coerceAtMost(result.height)
        if (right > left && bottom > top) {
            val cropped = Bitmap.createBitmap(result, left, top, right - left, bottom - top)
            result.recycle(); result = cropped
        }
    }

    // 3. Melhoria (escala de cinza)
    if (improved) {
        val dst = Bitmap.createBitmap(result.width, result.height, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(dst)
        val cm = android.graphics.ColorMatrix().apply { setSaturation(0f) }
        val paint = Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(cm) }
        canvas.drawBitmap(result, 0f, 0f, paint)
        result.recycle(); result = dst
    }

    // 4. Highlights: coordenadas de tela → bitmap (antes do pincel)
    if (highlightStrokes.isNotEmpty() && imageLayoutRect.width > 0f) {
        val mutable = result.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = AndroidCanvas(mutable)
        val sx = result.width / imageLayoutRect.width
        val sy = result.height / imageLayoutRect.height
        val ox = imageLayoutRect.left
        val oy = imageLayoutRect.top
        highlightStrokes.forEach { (color, pts) ->
            if (pts.size > 1) {
                val paint = Paint().apply {
                    this.color = android.graphics.Color.argb(
                        100, // Alpha para semi-transparente
                        (color.red * 255).toInt(),
                        (color.green * 255).toInt(),
                        (color.blue * 255).toInt()
                    )
                    strokeWidth = 36f * sx.coerceAtLeast(1f) // Ajusta a largura do traço com base na escala
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.SQUARE
                    strokeJoin = Paint.Join.ROUND
                    isAntiAlias = true
                }
                val path = android.graphics.Path()
                path.moveTo((pts[0].x - ox) * sx, (pts[0].y - oy) * sy)
                pts.drop(1).forEach { p -> path.lineTo((p.x - ox) * sx, (p.y - oy) * sy) }
                canvas.drawPath(path, paint)
            }
        }
        result.recycle(); result = mutable
    }

    // 5. Desenhos: coordenadas de tela → bitmap (renumerado de 4 para 5)
    if (drawStrokes.isNotEmpty() && imageLayoutRect.width > 0f) {
        val mutable = result.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = AndroidCanvas(mutable)
        val sx = result.width / imageLayoutRect.width
        val sy = result.height / imageLayoutRect.height
        val ox = imageLayoutRect.left
        val oy = imageLayoutRect.top
        val paint = Paint().apply {
            color = android.graphics.Color.RED
            strokeWidth = 8f * sx.coerceAtLeast(1f) // Ajusta a largura do traço com base na escala
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        drawStrokes.forEach { pts ->
            if (pts.size > 1) {
                val path = android.graphics.Path()
                path.moveTo((pts[0].x - ox) * sx, (pts[0].y - oy) * sy)
                pts.drop(1).forEach { p -> path.lineTo((p.x - ox) * sx, (p.y - oy) * sy) }
                canvas.drawPath(path, paint)
            }
        }
        result.recycle(); result = mutable
    }

    result
}