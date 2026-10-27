package br.com.tlmacedo.meuponto.presentation.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Tipo de conteúdo de uma tela, usado para escolher a largura máxima legível
 * em janelas largas (tablet, dobrável, paisagem).
 */
enum class TipoConteudo { Formulario, Lista, Painel }

/** A partir desta escala de fonte o app trata a fonte como "muito grande". */
const val FONT_SCALE_MUITO_GRANDE = 1.6f

@Immutable
data class AdaptiveInfo(
    val widthClass: WindowWidthSizeClass,
    val heightClass: WindowHeightSizeClass,
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val fontScale: Float
) {
    val isCompactWidth: Boolean = widthClass == WindowWidthSizeClass.Compact
    val isMediumWidth: Boolean = widthClass == WindowWidthSizeClass.Medium
    val isExpandedWidth: Boolean = widthClass == WindowWidthSizeClass.Expanded
    val isShortHeight: Boolean =
        screenHeightDp < 700 || heightClass == WindowHeightSizeClass.Compact
    val isLargeFont: Boolean = fontScale >= 1.3f
    val isVeryLargeFont: Boolean = fontScale >= FONT_SCALE_MUITO_GRANDE
    val isHugeFont: Boolean = fontScale >= 2.0f
    val isCompactHeight: Boolean = heightClass == WindowHeightSizeClass.Compact
    val isCompactLayout: Boolean = isCompactWidth || isShortHeight
    val isStackedLayout: Boolean = isCompactWidth || isLargeFont
    val isSingleColumnLayout: Boolean = isCompactWidth || isVeryLargeFont

    val adaptiveMaxDialogHeight: Float
        get() = if (isShortHeight || isVeryLargeFont) 0.96f else 0.94f

    val screenHorizontalPadding: Dp
        get() = when {
            isHugeFont -> 10.dp
            isCompactWidth && isVeryLargeFont -> 12.dp
            isCompactWidth -> 16.dp
            isMediumWidth -> 24.dp
            else -> 32.dp
        }

    val screenVerticalPadding: Dp
        get() = when {
            isHugeFont -> 8.dp
            isShortHeight -> 10.dp
            isCompactWidth -> 14.dp
            else -> 18.dp
        }

    val cardPadding: Dp
        get() = when {
            isHugeFont -> 12.dp
            isVeryLargeFont -> 14.dp
            isLargeFont -> 16.dp
            else -> 18.dp
        }

    val cardSpacing: Dp
        get() = when {
            isHugeFont -> 8.dp
            isShortHeight || isVeryLargeFont -> 10.dp
            isLargeFont -> 12.dp
            else -> 16.dp
        }

    val iconTileSize: Dp
        get() = when {
            isVeryLargeFont && isCompactWidth -> 40.dp
            isLargeFont -> 44.dp
            else -> 48.dp
        }

    val iconSize: Dp
        get() = when {
            isVeryLargeFont && isCompactWidth -> 20.dp
            isLargeFont -> 22.dp
            else -> 24.dp
        }

    val maxDialogWidth: Dp
        get() = when {
            isExpandedWidth -> 560.dp
            isMediumWidth -> 520.dp
            else -> 460.dp
        }

    /** Número de colunas de conteúdo: 1 em tela estreita ou fonte muito grande. */
    val columns: Int
        get() = when {
            isVeryLargeFont || isCompactWidth -> 1
            isMediumWidth -> 2
            else -> 3
        }

    /** Largura máxima do conteúdo, centralizado, conforme o tipo de tela. */
    fun contentMaxWidth(tipo: TipoConteudo): Dp = when (tipo) {
        TipoConteudo.Formulario -> 560.dp
        TipoConteudo.Lista -> 720.dp
        TipoConteudo.Painel -> 1200.dp
    }
}

val LocalAdaptiveInfo = compositionLocalOf {
    AdaptiveInfo(
        widthClass = WindowWidthSizeClass.Compact,
        heightClass = WindowHeightSizeClass.Medium,
        screenWidthDp = 360,
        screenHeightDp = 720,
        fontScale = 1f
    )
}

@Composable
fun ProvideAdaptiveInfo(content: @Composable () -> Unit) {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp
    val heightDp = configuration.screenHeightDp
    val adaptiveInfo = AdaptiveInfo(
        widthClass = when {
            widthDp < 600 -> WindowWidthSizeClass.Compact
            widthDp < 840 -> WindowWidthSizeClass.Medium
            else -> WindowWidthSizeClass.Expanded
        },
        heightClass = when {
            heightDp < 480 -> WindowHeightSizeClass.Compact
            heightDp < 900 -> WindowHeightSizeClass.Medium
            else -> WindowHeightSizeClass.Expanded
        },
        screenWidthDp = widthDp,
        screenHeightDp = heightDp,
        fontScale = configuration.fontScale
    )

    CompositionLocalProvider(LocalAdaptiveInfo provides adaptiveInfo) {
        content()
    }
}

@Composable
fun AdaptiveTwoColumnLayout(
    modifier: Modifier = Modifier,
    columnWeight: Float = 1f,
    spacing: Dp = LocalAdaptiveInfo.current.cardSpacing,
    leftColumn: @Composable ColumnScope.() -> Unit,
    rightColumn: @Composable ColumnScope.() -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    if (adaptive.isSingleColumnLayout) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = {
                leftColumn()
                rightColumn()
            }
        )
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(columnWeight), content = leftColumn)
            Column(modifier = Modifier.weight(1f), content = rightColumn)
        }
    }
}

@Composable
fun adaptiveScreenPadding(): Dp = LocalAdaptiveInfo.current.screenHorizontalPadding

@Composable
fun adaptiveCardSpacing(): Dp = LocalAdaptiveInfo.current.cardSpacing

@Composable
fun adaptiveIconSize(): Dp = LocalAdaptiveInfo.current.iconSize

@Composable
fun isCompactLayout(): Boolean = LocalAdaptiveInfo.current.isCompactLayout

@Composable
fun isStackedLayout(): Boolean = LocalAdaptiveInfo.current.isStackedLayout

@Composable
fun AdaptiveRowOrColumn(
    modifier: Modifier = Modifier,
    forceStacked: Boolean = false,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(LocalAdaptiveInfo.current.cardSpacing),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(LocalAdaptiveInfo.current.cardSpacing),
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    rowContent: @Composable RowScope.() -> Unit,
    columnContent: @Composable ColumnScope.() -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    if (forceStacked || adaptive.isStackedLayout) {
        Column(
            modifier = modifier,
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = columnContent
        )
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = verticalAlignment,
            content = rowContent
        )
    }
}

@Composable
fun AdaptiveActionRow(
    modifier: Modifier = Modifier,
    forceStacked: Boolean = false,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(12.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(10.dp),
    content: @Composable RowScope.() -> Unit,
    stackedContent: @Composable ColumnScope.() -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    if (forceStacked || adaptive.isStackedLayout) {
        Column(
            modifier = modifier,
            verticalArrangement = verticalArrangement,
            content = stackedContent
        )
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun AdaptiveMetricGrid(
    modifier: Modifier = Modifier,
    itemSpacing: Dp = LocalAdaptiveInfo.current.cardSpacing,
    preferRowInCompact: Boolean = false,
    minRowWidth: Dp = 340.dp,
    content: @Composable RowScope.() -> Unit,
    stackedContent: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        val adaptive = LocalAdaptiveInfo.current
        val shouldStack = when {
            maxWidth < minRowWidth -> true
            preferRowInCompact -> adaptive.isVeryLargeFont && maxWidth < 420.dp
            else -> adaptive.isStackedLayout
        }
        if (shouldStack) {
            Column(
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                content = stackedContent
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalAlignment = Alignment.Top,
                content = content
            )
        }
    }
}
