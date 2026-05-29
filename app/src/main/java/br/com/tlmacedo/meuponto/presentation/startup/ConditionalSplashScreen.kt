package br.com.tlmacedo.meuponto.presentation.startup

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import br.com.tlmacedo.meuponto.R
import kotlinx.coroutines.delay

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

data class ConditionalSplashUiState(
    val showSplash: Boolean = false,
    val finished: Boolean = false
)
