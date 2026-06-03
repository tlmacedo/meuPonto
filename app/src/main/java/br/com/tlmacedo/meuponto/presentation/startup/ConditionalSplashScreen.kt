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
                LaunchedEffect(Unit) {
                    delay(ConditionalSplashResolver.SPLASH_DURATION_MILLIS)
                    onSplashFinished()
                }
                ConditionalSplashScreen(modifier = modifier)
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
        // Se não houver vídeos, sempre Imagem (0)
        mutableStateOf(if (videoResIds.isEmpty()) 0 else Random.nextInt(videoResIds.size + 1))
    }

    println("DEBUG_SPLASH: Total vídeos encontrados = ${videoResIds.size}, Escolhido selection = $selection")

    if (selection == 0) {
        ImageSplashScreen(modifier = modifier)
    } else {
        // selection 1 corresponde ao vídeo de índice 0, e assim por diante
        VideoSplashScreen(
            modifier = modifier,
            videoResId = videoResIds[selection - 1]
        )
    }
}

@Composable
fun ImageSplashScreen(
    modifier: Modifier = Modifier
) {
    println("DEBUG_SPLASH: Exibindo ImageSplashScreen")
    val scale = remember { Animatable(0.7f) }
    val alpha = remember { Animatable(0f) }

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
    videoResId: Int
) {
    println("DEBUG_SPLASH: Exibindo VideoSplashScreen com ID $videoResId")
    val context = LocalContext.current

    if (videoResId == 0) {
        ImageSplashScreen(modifier = modifier)
        return
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            val mediaItem =
                MediaItem.fromUri("android.resource://${context.packageName}/$videoResId")
            setMediaItem(mediaItem)
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = true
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
    val finished: Boolean = false
)
