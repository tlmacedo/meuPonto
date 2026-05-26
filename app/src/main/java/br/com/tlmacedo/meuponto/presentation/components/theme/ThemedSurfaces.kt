package br.com.tlmacedo.meuponto.presentation.components.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.LocalPremiumTokens

@Composable
fun ThemedPageColumn(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = horizontalAlignment,
        content = content
    )
}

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
fun ThemedTopBarSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val shape = RoundedCornerShape(if (theme.isPremium) 22.dp else 18.dp)
    val borderColor = when {
        theme.isPremium -> premium.cardBorder
        darkSurface -> MaterialTheme.colorScheme.outline.copy(alpha = 0.58f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(
                elevation = if (darkSurface) 0.dp else 10.dp,
                shape = shape,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            )
            .background(
                brush = if (theme.isPremium) {
                    premium.cardBrush
                } else {
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = if (darkSurface) 0.74f else 0.98f),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (darkSurface) 0.18f else 0.20f)
                        )
                    )
                },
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
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val shape = RoundedCornerShape(if (theme.isPremium) 22.dp else 18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(
                elevation = if (darkSurface) 0.dp else 10.dp,
                shape = shape,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            )
            .background(
                brush = if (theme.isPremium) {
                    premium.cardBrush
                } else {
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = if (darkSurface) 0.78f else 0.98f),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (darkSurface) 0.16f else 0.18f)
                        )
                    )
                },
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
    shape: RoundedCornerShape = RoundedCornerShape(18.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val borderColor = when {
        selected -> accentColor.copy(alpha = 0.52f)
        theme.isPremium -> premium.cardBorder
        else -> MaterialTheme.colorScheme.outline.copy(alpha = if (darkSurface) 0.46f else 0.18f)
    }

    Box(
        modifier = modifier
            .background(
                brush = if (theme.isPremium) {
                    if (selected) premium.elevatedCardBrush else premium.cardBrush
                } else {
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = if (darkSurface) 0.74f else 0.98f),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (darkSurface) 0.18f else 0.20f)
                        )
                    )
                },
                shape = shape
            )
            .border(1.dp, borderColor, shape)
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}

@Composable
fun ThemedMetricCard(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable BoxScope.() -> Unit
) {
    ThemedOutlinedSurface(
        modifier = modifier,
        accentColor = accentColor,
        shape = RoundedCornerShape(16.dp),
        content = content
    )
}

@Composable
fun ThemedStatusChip(
    text: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val alpha = if (enabled) 1f else 0.48f
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(
                enabled = enabled,
                onClick = onClick
            ) else Modifier
        ),
        shape = RoundedCornerShape(50),
        color = if (selected) accentColor.copy(alpha = 0.14f * alpha) else Color.Transparent,
        contentColor = if (selected) accentColor.copy(alpha = alpha) else MaterialTheme.colorScheme.onSurfaceVariant.copy(
            alpha = alpha
        ),
        border = BorderStroke(
            1.dp,
            if (selected) accentColor.copy(alpha = 0.62f * alpha) else MaterialTheme.colorScheme.outline.copy(
                alpha = 0.34f * alpha
            )
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingIcon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun ThemedSectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        ThemedIconTile(icon = icon, tint = accentColor, size = 34.dp, iconSize = 18.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        trailing()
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

@Composable
fun ThemedInfoPanel(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null
) {
    ThemedSectionSurface(
        modifier = modifier.fillMaxWidth(),
        accentColor = accentColor,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemedIconTile(icon = icon, tint = accentColor, size = 56.dp, iconSize = 28.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            trailingIcon?.let {
                Spacer(Modifier.width(12.dp))
                ThemedIconTile(icon = it, tint = accentColor, size = 44.dp, iconSize = 22.dp)
            }
        }
    }
}
