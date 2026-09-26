package br.com.tlmacedo.meuponto.presentation.screen.settings.search

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun rememberSearchTargetHighlight(target: String?): String? {
    var highlighted by remember(target) { mutableStateOf(target) }
    LaunchedEffect(target) {
        if (target != null) {
            delay(2_200)
            highlighted = null
        }
    }
    return highlighted
}

fun Modifier.searchTargetHighlight(active: Boolean, color: Color): Modifier = composed {
    if (active) border(2.dp, color, RoundedCornerShape(28.dp)) else this
}
