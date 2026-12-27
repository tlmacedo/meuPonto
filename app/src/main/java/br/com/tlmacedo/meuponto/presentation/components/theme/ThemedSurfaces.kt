package br.com.tlmacedo.meuponto.presentation.components.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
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
    val shape = RoundedCornerShape(20.dp)
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.35f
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
                    elevation = if (darkSurface) 0.dp else if (selected) 3.dp else 1.dp,
                    shape = shape
                )
                .background(
                    brush = if (selected) premium.elevatedCardBrush else premium.cardBrush,
                    shape = shape
                )
                .border(1.dp, borderColor, shape)
                .clip(shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick, role = Role.Button) else Modifier),
            content = content
        )
    } else {
        val container = MaterialTheme.colorScheme.surface
        if (onClick != null) {
            Card(
                modifier = modifier,
                shape = shape,
                colors = CardDefaults.cardColors(containerColor = container),
                border = BorderStroke(1.dp, borderColor),
                elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 3.dp else 1.dp),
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
                elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 3.dp else 1.dp)
            ) {
                Box(content = content)
            }
        }
    }
}

@Composable
fun ThemedTopBarSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val adaptive = LocalAdaptiveInfo.current
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val shape = RoundedCornerShape(20.dp)
    val borderColor = when {
        theme.isPremium -> premium.cardBorder
        darkSurface -> MaterialTheme.colorScheme.outline.copy(alpha = 0.58f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (adaptive.isCompactWidth) 12.dp else 16.dp,
                vertical = if (adaptive.isShortHeight) 6.dp else 8.dp
            )
            .shadow(elevation = if (darkSurface) 0.dp else 2.dp, shape = shape)
            .background(
                brush = if (theme.isPremium) premium.cardBrush else SolidColor(MaterialTheme.colorScheme.surface),
                shape = shape
            )
            .border(1.dp, borderColor, shape)
            .clip(shape),
        content = content
    )
}

@Composable
fun ThemedBottomBarSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val adaptive = LocalAdaptiveInfo.current
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (adaptive.isCompactWidth) 12.dp else 16.dp,
                vertical = if (adaptive.isShortHeight) 6.dp else 8.dp
            )
            .shadow(elevation = if (darkSurface) 0.dp else 2.dp, shape = shape)
            .background(
                brush = if (theme.isPremium) premium.cardBrush else SolidColor(MaterialTheme.colorScheme.surface),
                shape = shape
            )
            .border(
                1.dp,
                if (theme.isPremium) premium.cardBorder else MaterialTheme.colorScheme.outline.copy(
                    alpha = if (darkSurface) 0.48f else 0.12f
                ),
                shape
            )
            .clip(shape),
        content = content
    )
}

@Composable
fun ThemedOutlinedSurface(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val adaptive = LocalAdaptiveInfo.current
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val borderColor = when {
        selected -> accentColor.copy(alpha = 0.52f)
        theme.isPremium -> premium.cardBorder
        else -> MaterialTheme.colorScheme.outline.copy(alpha = if (darkSurface) 0.5f else 0.18f)
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .background(
                brush = if (theme.isPremium) {
                    if (selected) premium.elevatedCardBrush else premium.cardBrush
                } else {
                    SolidColor(MaterialTheme.colorScheme.surface)
                },
                shape = shape
            )
            .border(1.dp, borderColor, shape)
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick, role = Role.Button) else Modifier),
        contentAlignment = Alignment.CenterStart,
        content = content
    )
}

@Composable
fun ThemedIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp
) {
    val adaptive = LocalAdaptiveInfo.current
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val resolvedSize = if (adaptive.isVeryLargeFont && adaptive.isCompactWidth) {
        minOf(size, adaptive.iconTileSize)
    } else {
        size
    }
    val resolvedIconSize = if (adaptive.isVeryLargeFont && adaptive.isCompactWidth) {
        minOf(iconSize, adaptive.iconSize)
    } else {
        iconSize
    }
    val shape = RoundedCornerShape(resolvedSize / 4)

    Box(
        modifier = modifier
            .size(resolvedSize)
            .clip(shape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(resolvedIconSize),
            tint = tint
        )
    }
}
