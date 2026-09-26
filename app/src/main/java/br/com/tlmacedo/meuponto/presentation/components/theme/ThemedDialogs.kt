package br.com.tlmacedo.meuponto.presentation.components.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController

@Composable
fun AdaptiveModalContainer(
    modifier: Modifier = Modifier,
    header: @Composable ColumnScope.() -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit = {},
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    val spacing = if (adaptive.isShortHeight) 12.dp else 18.dp

    ThemedOutlinedSurface(
        modifier = modifier
            .fillMaxWidth()
            .adaptiveDialogSize()
            .safeDialogBounds(),
        shape = RoundedCornerShape(28.dp),
        accentColor = accentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (adaptive.isVeryLargeFont) 14.dp else 20.dp)
        ) {
            header()

            Spacer(modifier = Modifier.height(spacing))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                content()
            }

            Spacer(modifier = Modifier.height(spacing))

            footer()
        }
    }
}

@Composable
fun Modifier.safeDialogBounds(
    horizontal: Dp = 16.dp,
    vertical: Dp = 16.dp
): Modifier {
    val adaptive = LocalAdaptiveInfo.current
    return this
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .navigationBarsPadding()
        .imePadding()
        .padding(
            horizontal = minOf(horizontal, adaptive.screenHorizontalPadding),
            vertical = if (adaptive.isShortHeight) minOf(vertical, 10.dp) else vertical
        )
}

@Composable
fun Modifier.adaptiveDialogSize(): Modifier {
    val adaptive = LocalAdaptiveInfo.current
    return this
        .widthIn(max = adaptive.maxDialogWidth)
        .fillMaxHeight(adaptive.adaptiveMaxDialogHeight)
        .heightIn(min = 0.dp)
}

@Composable
fun ThemedAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit = {},
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    iconContentColor: Color = MaterialTheme.colorScheme.primary,
    titleContentColor: Color = MaterialTheme.colorScheme.onSurface,
    textContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val theme = LocalAppThemeController.current
    val shape = RoundedCornerShape(if (theme.isPremium) 28.dp else 24.dp)

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        tonalElevation = if (theme.isPremium) 12.dp else 6.dp
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemedDatePickerDialog(
    state: DatePickerState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = stringResource(id = R.string.btn_confirmar),
    dismissLabel: String = stringResource(id = R.string.btn_cancelar),
    confirmEnabled: Boolean = true,
    secondaryDismissButton: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit = { DatePicker(state = state) }
) {
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            Column {
                secondaryDismissButton?.invoke()
                TextButton(onClick = onDismiss) {
                    Text(dismissLabel)
                }
            }
        }
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemedDateRangePickerDialog(
    state: DateRangePickerState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = stringResource(id = R.string.btn_confirmar),
    dismissLabel: String = stringResource(id = R.string.btn_cancelar),
    confirmEnabled: Boolean = true,
    content: @Composable () -> Unit = { DateRangePicker(state = state) }
) {
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel)
            }
        }
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemedModalBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalAppThemeController.current

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        tonalElevation = if (theme.isPremium) 12.dp else 6.dp,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.46f)
            )
        },
        contentWindowInsets = { WindowInsets.safeDrawing },
        shape = RoundedCornerShape(
            topStart = if (theme.isPremium) 30.dp else 24.dp,
            topEnd = if (theme.isPremium) 30.dp else 24.dp
        ),
        content = content
    )
}
