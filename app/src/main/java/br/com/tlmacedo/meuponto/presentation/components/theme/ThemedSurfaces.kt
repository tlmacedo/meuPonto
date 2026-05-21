package br.com.tlmacedo.meuponto.presentation.components.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.LocalPremiumTokens

@Composable
fun ThemedSectionSurface(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val shape = RoundedCornerShape(if (theme.isPremium) 28.dp else 20.dp)
    val borderColor = when {
        selected -> accentColor.copy(alpha = 0.45f)
        theme.isPremium -> premium.cardBorder
        theme.isDarkula -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
    }

    if (theme.isPremium) {
        Box(
            modifier = modifier
                .shadow(
                    elevation = if (selected) 20.dp else 14.dp,
                    shape = shape,
                    ambientColor = accentColor.copy(alpha = if (selected) 0.24f else 0.14f),
                    spotColor = accentColor.copy(alpha = if (selected) 0.30f else 0.18f)
                )
                .background(
                    brush = if (selected) premium.elevatedCardBrush else premium.cardBrush,
                    shape = shape
                )
                .border(1.dp, borderColor, shape)
                .clip(shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            content = content
        )
    } else {
        val container = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        }
        if (onClick != null) {
            Card(
                modifier = modifier,
                shape = shape,
                colors = CardDefaults.cardColors(containerColor = container),
                border = BorderStroke(1.dp, borderColor),
                elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 4.dp else 2.dp),
                onClick = onClick
            ) {
                Box(content = content)
            }
        } else {
            Card(
                modifier = modifier,
                shape = shape,
                colors = CardDefaults.cardColors(containerColor = container),
                border = BorderStroke(1.dp, borderColor),
                elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 4.dp else 2.dp)
            ) {
                Box(content = content)
            }
        }
    }
}

@Composable
fun ThemedIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp
) {
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val shape = RoundedCornerShape(size / 4)
    val brush = if (theme.isPremium) {
        premium.iconContainerBrush
    } else {
        Brush.radialGradient(
            colors = listOf(
                tint.copy(alpha = 0.18f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(brush)
            .border(1.dp, tint.copy(alpha = 0.26f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = tint
        )
    }
}
