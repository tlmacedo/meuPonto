package br.com.tlmacedo.meuponto.presentation.components.theme

import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController

/**
 * Altura de tela, em dp, a partir da qual a janela encolhe com o teclado. Separa os retratos medidos (780dp ou mais)
 * das paisagens medidas (411dp ou menos), onde encolher esconde o campo.
 */
private const val ALTURA_MINIMA_PARA_ENCOLHER = 480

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

/**
 * O teclado não pode cobrir os botões da janela: com ele aberto, a janela encolhe e só o meio rola.
 *
 * Sem este pedido vale o do tema de janelas do Android, `ADJUST_PAN`, que desloca a janela sem diminuí-la. A 360dp com
 * fonte 2,0× ela ocupa a tela toda: o título saía pelo topo e os botões ficavam atrás do teclado.
 *
 * Em tela baixa (paisagem) fica o deslocamento, porque encolher esconde o campo: medido no aparelho em 2027-01-02 (Excluir ponto), a
 * 411dp de altura sobravam só o título e os botões, e a pessoa digitava sem ver. Girar recria a tela e a janela; se a
 * janela sobreviver a uma mudança de configuração, o modo que ela tinha é devolvido.
 *
 * Chame de dentro da janela, porque fora dela a `View` é a da tela.
 *
 * Por que `ADJUST_RESIZE`, obsoleto, ainda vale aqui (fontes do Android 16): com `targetSdk` 36 no Android 15 ou mais
 * novo, `PhoneWindow.generateLayout` força `decorFitsSystemWindows = false` também nesta janela, então não é ele que a
 * redimensiona. Quem age é `ViewRootImpl.adjustLayoutParamsForCompatibility`: a janela flutuante ainda ajusta as barras
 * do sistema e, com `ADJUST_RESIZE`, o teclado é somado aos `fitInsetsTypes` dela.
 *
 * Prevenção de regressão: não troque por `imePadding` no conteúdo. Aqui dentro ele mede só o pedaço da janela que o
 * teclado cobre, e esse pedaço muda quando a janela muda de tamanho.
 */
@Composable
internal fun JanelaEncolheComTeclado() {
    val janela = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    // Lido uma vez por janela, antes do primeiro pedido: depois dele, o valor lido já seria o nosso.
    val ajusteOriginal = remember(janela) {
        janela.attributes.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST
    }
    val encolhe = LocalConfiguration.current.screenHeightDp >= ALTURA_MINIMA_PARA_ENCOLHER
    SideEffect {
        val atual = janela.attributes.softInputMode
        @Suppress("DEPRECATION")
        val ajuste = if (encolhe) WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE else ajusteOriginal
        val desejado = (atual and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or ajuste
        if (atual != desejado) janela.setSoftInputMode(desejado)
    }
}

/**
 * Janela padrão do app. Título e botões ficam fixos; o corpo ([text]) rola quando não cabe (fonte grande, teclado
 * aberto), e com o teclado a janela encolhe em vez de ir para trás dele (C-155, ver [JanelaEncolheComTeclado]).
 *
 * @param corpoRola passe `false` quando o corpo tem lista preguiçosa (`LazyColumn`), rolagem própria ou precisa se
 * ajustar à altura da janela, como uma foto. Rolagem dentro de rolagem, sem teto de altura, derruba o app ao abrir;
 * `RolagemDuplaTest` barra os casos escritos na própria chamada, mas não vê os que estão em função chamada pelo corpo.
 */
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
    textContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    corpoRola: Boolean = true
) {
    val theme = LocalAppThemeController.current
    val shape = RoundedCornerShape(if (theme.isPremium) 28.dp else 24.dp)

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            // Aqui, e não no corpo, porque o corpo pode ser nulo e este espaço existe sempre. Não desenha nada.
            JanelaEncolheComTeclado()
            confirmButton()
        },
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        // Box, como o Material3 já faz com o corpo: um Column empilharia itens soltos.
        text = text?.let { corpo ->
            { if (corpoRola) Box(Modifier.verticalScroll(rememberScrollState())) { corpo() } else corpo() }
        },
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
