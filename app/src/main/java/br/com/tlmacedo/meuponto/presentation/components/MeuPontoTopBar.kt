// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/MeuPontoTopBar.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedTopBarSurface
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Ação que pode ir para o menu overflow (MoreVert) ou ser exibida diretamente,
 * dependendo do espaço disponível na TopBar.
 *
 * @param label   Texto exibido no DropdownMenuItem (e como contentDescription quando direta).
 * @param icon    Ícone obrigatório para exibição direta; opcional no DropdownMenuItem.
 * @param tint    Cor do ícone — suporta cores dinâmicas (ex.: status de sincronização).
 *   `null` usa [LocalContentColor].
 * @param onClick Callback ao selecionar o item.
 * @param enabled Controla se o item está habilitado.
 */
data class TopBarOverflowAction(
    val label: String,
    val icon: ImageVector? = null,
    val tint: Color? = null,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
)

// ── Botões built-in com prioridade decrescente de overflow ────────────────
// TODAY (mais prioritário) → HISTORY → SETTINGS (vai para overflow primeiro)
private enum class BuiltInBtn(@StringRes val label: Int, val icon: ImageVector) {
    TODAY(R.string.comp_ir_para_hoje, IconesApp.Calendario),
    HISTORY(R.string.comp_historico, IconesApp.Historico),
    SETTINGS(R.string.comp_configuracoes, IconesApp.Ajustes),
}

/**
 * TopBar customizada do app Meu Ponto — com centralização adaptativa e responsiva.
 *
 * O título e subtítulo são **sempre centralizados**. A largura mínima reservada
 * para o título equivale a 55 % da largura da tela (ou 120 dp × fontScale em
 * telas muito pequenas), garantindo que em smartphones comuns (360–414 dp) os
 * botões built-in migrem para o MoreVert, enquanto em tablets largos (840 dp+)
 * alguns ficam visíveis diretamente.
 *
 * ### Hierarquia de ações
 * 1. **`actions` lambda** — sempre visível (ações primárias/fixas do call-site).
 * 2. **`overflowActions`** — *adaptativas*: aparecem diretamente quando o título
 *    teria espaço suficiente (≥ minTitleWidthPx); caso contrário, vão para o MoreVert.
 * 3. **Built-in buttons** — prioridade decrescente: Today → History → Settings.
 *    Migram para MoreVert conforme o espaço diminui.
 * 4. **MoreVert** — aparece automaticamente quando há itens em overflow.
 *
 * @param shortTitle Título abreviado exibido quando o layout está comprimido
 *   (todos os built-ins foram para o MoreVert e há overflow).
 * @param overflowActions Ações secundárias: exibidas diretamente quando há espaço,
 *   ou no MoreVert quando o espaço é insuficiente.
 *
 * @author Thiago
 * @since 3.0.0
 * @updated 13.0.0 – Centralização adaptativa, overflow automático e design responsivo
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeuPontoTopBar(
    title: String,
    subtitle: String? = null,
    shortTitle: String? = null,
    showBackButton: Boolean = false,
    showTodayButton: Boolean = false,
    showHistoryButton: Boolean = false,
    showSettingsButton: Boolean = false,
    logo: String? = null,
    onBackClick: () -> Unit = {},
    onTodayClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    actions: @Composable (RowScope.() -> Unit)? = null,
    overflowActions: List<TopBarOverflowAction> = emptyList(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
    modifier: Modifier = Modifier,
) {
    val rotulosDosBotoes = BuiltInBtn.entries.associateWith { stringResource(it.label) }
    // ── Ler locals ANTES do SubcomposeLayout (só funciona em @Composable) ──
    val fontScale = LocalConfiguration.current.fontScale
    val density = LocalDensity.current
    val adaptive = LocalAdaptiveInfo.current

    // Cada IconButton Material3 ocupa exatamente 48 dp de área de toque
    val iconPx = with(density) { 48.dp.roundToPx() }
    val compactIconPx = with(density) { 44.dp.roundToPx() }

    // Estimativa do slot de navegação — usado no check adaptativo de overflowActions
    val navEstimatedPx = with(density) {
        when {
            showBackButton && logo != null -> 96.dp.roundToPx()
            showBackButton || logo != null -> 48.dp.roundToPx()
            else -> 0
        }
    }

    SubcomposeLayout(modifier = modifier) { constraints ->

        // ── Fase 1: medir a largura real do lambda `actions` ────────────────
        // Probe descartado após medição — apenas o width é retido.
        val measuredActionsWidthPx = if (actions != null) {
            subcompose("actions_probe") {
                Row { actions.invoke(this) }
            }.firstOrNull()
                ?.measure(Constraints())   // sem restrições → width natural
                ?.width ?: 0
        } else 0

        // ── Fase 2: calcular a largura mínima do título e o orçamento ────────
        // CenterAlignedTopAppBar espelha o lado mais largo:
        //   title_width = screenWidth − 2 × max(navWidth, actionsWidth)
        // Para title_width ≥ minTitleWidthPx:
        //   actionsWidth ≤ (screenWidth − minTitleWidthPx) / 2
        val screenPx = constraints.maxWidth.takeIf { it > 0 } ?: (iconPx * 6)
        val minTitleWidthPx = maxOf(
            (screenPx * if (adaptive.isLargeFont) 0.62f else 0.55f).toInt(),
            with(density) {
                ((if (adaptive.isVeryLargeFont) 150.dp else 120.dp) * fontScale.coerceAtLeast(1f))
                    .roundToPx()
            }
        ).coerceAtMost((screenPx * 0.82f).toInt())
        val maxActionsTotalPx = (screenPx - minTitleWidthPx) / 2

        // ── Fase 3: decidir se overflowActions cabem diretamente ─────────────
        // Se primary (lambda) + secondary (overflowActions) caberem sem MoreVert,
        // o título terá espaço suficiente → mostrar todos diretamente.
        val overflowEstimatedPx =
            overflowActions.size * if (adaptive.isLargeFont) compactIconPx else iconPx
        val titleWidthIfDirect = screenPx -
                2 * maxOf(navEstimatedPx, measuredActionsWidthPx + overflowEstimatedPx)
        val showOverflowDirectly = !adaptive.isStackedLayout &&
                overflowActions.isNotEmpty() &&
                titleWidthIfDirect >= minTitleWidthPx

        // ── Fase 4: separar built-ins em visível e overflow ──────────────────
        // Quando overflowActions cabem diretos, o MoreVert só existe para built-ins.
        // Quando overflowActions vão para MoreVert, reservamos um slot para ele.
        val builtInOrdered = buildList {
            if (showTodayButton) add(BuiltInBtn.TODAY)
            if (showHistoryButton) add(BuiltInBtn.HISTORY)
            if (showSettingsButton) add(BuiltInBtn.SETTINGS)
        }
        val hasBuiltInOverflowCandidates = builtInOrdered.isNotEmpty()
        val moreVertReservePx = when {
            // MoreVert já está garantido (overflow de overflowActions)
            !showOverflowDirectly && overflowActions.isNotEmpty() -> iconPx
            // MoreVert pode aparecer se algum built-in transbordar
            hasBuiltInOverflowCandidates -> iconPx
            else -> 0
        }

        val budgetForBuiltInPx = (maxActionsTotalPx - measuredActionsWidthPx - moreVertReservePx)
            .coerceAtLeast(0)
        val maxBuiltInVisible = if (adaptive.isStackedLayout) 0 else budgetForBuiltInPx / iconPx

        val visibleBuiltIn = builtInOrdered.take(maxBuiltInVisible)
        val overflowBuiltIn = builtInOrdered.drop(maxBuiltInVisible)

        // ── Fase 5: montar lista unificada de overflow ───────────────────────
        val allOverflowItems: List<TopBarOverflowAction> = buildList {
            // Built-ins que não couberam → sempre no MoreVert
            overflowBuiltIn.forEach { btn ->
                add(
                    TopBarOverflowAction(
                        label = rotulosDosBotoes.getValue(btn),
                        icon = btn.icon,
                        onClick = when (btn) {
                            BuiltInBtn.TODAY -> onTodayClick
                            BuiltInBtn.HISTORY -> onHistoryClick
                            BuiltInBtn.SETTINGS -> onSettingsClick
                        },
                    )
                )
            }
            // overflowActions vão para o MoreVert apenas quando NÃO cabem diretos
            if (!showOverflowDirectly) addAll(overflowActions)
        }

        // ── Fase 6: selecionar título (curto quando layout está comprimido) ──
        val isTightLayout =
            adaptive.isStackedLayout || (visibleBuiltIn.isEmpty() && allOverflowItems.isNotEmpty())
        val displayTitle = if (isTightLayout && shortTitle != null) shortTitle else title

        // ── Fase 7: compor e medir o TopBar final ────────────────────────────
        val topBarPlaceable = subcompose("topbar") {
            ThemedTopBarSurface {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = displayTitle,
                                style = if (adaptive.isLargeFont) {
                                    MaterialTheme.typography.titleMedium
                                } else {
                                    MaterialTheme.typography.titleLarge
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            subtitle?.let {
                                Text(
                                    text = it.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 4.dp),
                        ) {
                            if (showBackButton) {
                                IconButton(onClick = onBackClick) {
                                    Icon(
                                        imageVector = IconesApp.Voltar,
                                        contentDescription = stringResource(R.string.comp_voltar),
                                    )
                                }
                            }
                            logo?.let {
                                Box(
                                    modifier = Modifier.padding(
                                        start = if (showBackButton) 0.dp else 8.dp,
                                    )
                                ) {
                                    LocalImage(
                                        imagePath = it,
                                        contentDescription = stringResource(R.string.comp_logo),
                                        modifier = Modifier
                                            .size(if (adaptive.isLargeFont) 28.dp else 32.dp)
                                            .clip(MaterialTheme.shapes.small),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        // 1. Lambda de ações primárias — SEMPRE visível
                        actions?.invoke(this)

                        // 2. overflowActions mostrados diretamente quando há espaço
                        if (showOverflowDirectly) {
                            overflowActions.forEach { item ->
                                if (item.icon != null) {
                                    IconButton(onClick = item.onClick, enabled = item.enabled) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label,
                                            tint = item.tint ?: LocalContentColor.current,
                                        )
                                    }
                                }
                            }
                        }

                        // 3. Built-ins que cabem no orçamento de espaço
                        visibleBuiltIn.forEach { btn ->
                            IconButton(
                                onClick = when (btn) {
                                    BuiltInBtn.TODAY -> onTodayClick
                                    BuiltInBtn.HISTORY -> onHistoryClick
                                    BuiltInBtn.SETTINGS -> onSettingsClick
                                },
                            ) {
                                Icon(
                                    imageVector = btn.icon,
                                    contentDescription = stringResource(btn.label),
                                )
                            }
                        }

                        // 4. MoreVert — aparece somente quando há itens em overflow
                        if (allOverflowItems.isNotEmpty()) {
                            var overflowExpanded by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { overflowExpanded = true }) {
                                    Icon(
                                        imageVector = IconesApp.MaisAcoes,
                                        contentDescription = stringResource(R.string.comp_mais_opcoes),
                                    )
                                }
                                DropdownMenu(
                                    expanded = overflowExpanded,
                                    onDismissRequest = { overflowExpanded = false },
                                ) {
                                    allOverflowItems.forEach { item ->
                                        DropdownMenuItem(
                                            text = { Text(item.label) },
                                            onClick = {
                                                overflowExpanded = false
                                                item.onClick()
                                            },
                                            enabled = item.enabled,
                                            leadingIcon = item.icon?.let { icon ->
                                                {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = null,
                                                        tint = item.tint
                                                            ?: LocalContentColor.current,
                                                    )
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
                )
            }
        }.first().measure(constraints)

        layout(topBarPlaceable.width, topBarPlaceable.height) {
            topBarPlaceable.place(0, 0)
        }
    }
}
