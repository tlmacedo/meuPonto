package br.com.tlmacedo.meuponto.presentation.startup

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import br.com.tlmacedo.meuponto.R
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun ConditionalSplashGate(
    state: ConditionalSplashUiState,
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedContent(
        targetState = state,
        transitionSpec = {
            fadeIn(animationSpec = tween(800)) togetherWith
                    fadeOut(animationSpec = tween(800))
        },
        label = "SplashTransition"
    ) { targetState ->
        when {
            targetState.finished -> content()
            targetState.showSplash -> {
                ConditionalSplashScreen(
                    modifier = modifier,
                    remoteVideoPath = targetState.remoteVideoPath,
                    onSplashFinished = onSplashFinished
                )
            }

            else -> {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            }
        }
    }
}

@Composable
fun ConditionalSplashScreen(
    modifier: Modifier = Modifier,
    remoteVideoPath: String? = null,
    onSplashFinished: () -> Unit
) {
    val context = LocalContext.current

    /*
     * A splash remota só chega aqui quando já foi baixada e validada.
     * Se não houver vídeo remoto pronto, preservamos exatamente o fluxo local
     * atual: sorteio entre imagem e vídeos em res/raw.
     */
    if (!remoteVideoPath.isNullOrBlank()) {
        VideoSplashScreen(
            modifier = modifier,
            videoPath = remoteVideoPath,
            onFinished = onSplashFinished
        )
        return
    }
    val videoResIds = remember {
        var count = 0
        val ids = mutableListOf<Int>()
        while (true) {
            val resId = context.resources.getIdentifier(
                "splash_toma_sua_tela_splash_video_$count",
                "raw",
                context.packageName
            )
            if (resId == 0) break
            ids.add(resId)
            count++
        }
        ids
    }

    val selection by remember(videoResIds) {
        // Se houver vídeos, sorteia entre Imagem (0) ou um dos Vídeos (1..N)
        // Se houver N vídeos, o sorteio vai de 0 até N.
        // O valor 0 é a imagem. Os valores 1 até N são os vídeos.
        mutableStateOf(if (videoResIds.isEmpty()) 0 else Random.nextInt(videoResIds.size + 1))
    }

    println("DEBUG_SPLASH: Lista de IDs de vídeo = $videoResIds")
    println("DEBUG_SPLASH: Total vídeos encontrados = ${videoResIds.size}, Escolhido selection = $selection")

    if (selection == 0) {
        ImageSplashScreen(
            modifier = modifier,
            onFinished = onSplashFinished
        )
    } else {
        VideoSplashScreen(
            modifier = modifier,
            videoResId = videoResIds[selection - 1],
            onFinished = onSplashFinished
        )
    }
}

@Composable
fun ImageSplashScreen(
    modifier: Modifier = Modifier,
    onFinished: () -> Unit
) {
    println("DEBUG_SPLASH: Exibindo ImageSplashScreen")
    val scale = remember { Animatable(0.7f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(ConditionalSplashResolver.SPLASH_DURATION_MILLIS)
        onFinished()
    }

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }
    LaunchedEffect(Unit) {
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_toma_sua_tela_splash),
            contentDescription = "Splash",
            modifier = Modifier
                .fillMaxSize()
                .scale(scale.value)
                .graphicsLayer(alpha = alpha.value),
            contentScale = ContentScale.Crop
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoSplashScreen(
    modifier: Modifier = Modifier,
    videoResId: Int = 0,
    videoPath: String? = null,
    onFinished: () -> Unit
) {
    println("DEBUG_SPLASH: Exibindo VideoSplashScreen com ID $videoResId path=$videoPath")
    val context = LocalContext.current

    if (videoPath.isNullOrBlank() && videoResId == 0) {
        ImageSplashScreen(modifier = modifier, onFinished = onFinished)
        return
    }

    val mediaUri = videoPath
        ?: "android.resource://${context.packageName}/$videoResId"

    val exoPlayer = remember(mediaUri) {
        ExoPlayer.Builder(context).build().apply {
            val mediaItem = MediaItem.fromUri(mediaUri)
            setMediaItem(mediaItem)
            repeatMode = Player.REPEAT_MODE_OFF // Vídeo deve tocar apenas uma vez
            prepare()
            playWhenReady = true

            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_ENDED) {
                        println("DEBUG_SPLASH: Vídeo finalizado")
                        onFinished()
                    }
                }
            })
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = {
                PlayerView(context).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

data class ConditionalSplashUiState(
    val showSplash: Boolean = false,
    val finished: Boolean = false,

    /*
     * Se preenchido, aponta para um vídeo remoto já baixado e validado no cache.
     * Quando nulo, a tela usa a splash local atual como fallback.
     */
    val remoteVideoPath: String? = null,
    val remoteSplashId: String? = null,

    /*
     * showPreferenceDialog controla a pergunta que aparece depois da splash.
     * askPreferenceAfterFinish guarda que a pergunta deve abrir assim que a
     * tela splash terminar.
     */
    val showPreferenceDialog: Boolean = false,
    val askPreferenceAfterFinish: Boolean = false
)
