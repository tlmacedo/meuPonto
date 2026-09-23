package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brightness2
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.ViewTimeline
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.EstiloVisualizacaoTurno
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.PremiumBadge
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionSurface
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.AppTheme
import br.com.tlmacedo.meuponto.presentation.theme.AppVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AparenciaScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAssinatura: () -> Unit = {},
    initialSearchTarget: String? = null,
    modifier: Modifier = Modifier,
    viewModel: AparenciaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    LaunchedEffect(initialSearchTarget, uiState.temaExpandido) {
        val index = when (initialSearchTarget) {
            SettingsSearchTargets.APARENCIA_PERSONALIZACAO -> 0
            SettingsSearchTargets.APARENCIA_SPLASH -> 1
            SettingsSearchTargets.APARENCIA_TEMA -> 2
            SettingsSearchTargets.APARENCIA_VISUALIZACAO_TURNO -> 3
            SettingsSearchTargets.APARENCIA_MATERIAL_YOU -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 4 else 0
            SettingsSearchTargets.APARENCIA_ACESSIBILIDADE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 5 else 4
            else -> null
        }
        if (initialSearchTarget == SettingsSearchTargets.APARENCIA_TEMA && !uiState.temaExpandido) {
            viewModel.onAction(AparenciaAction.ToggleTemaExpandido)
        }
        index?.let { listState.animateScrollToItem(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is AparenciaEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                AparenciaEvent.NavParaAssinatura -> onNavigateToAssinatura()
            }
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Aparência",
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Column(
                        modifier = Modifier.searchTargetHighlight(
                            highlightedTarget == SettingsSearchTargets.APARENCIA_PERSONALIZACAO,
                            MaterialTheme.colorScheme.primary,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SectionHeader(title = "Personalização", icon = Icons.Default.Person)
                        ThemedSectionSurface(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Seu Apelido",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Usado para habilitar recursos especiais no app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                CleanOutlinedTextField(
                                    value = uiState.apelidoUsuario,
                                    onValueChange = {
                                        viewModel.onAction(
                                            AparenciaAction.AtualizarApelidoUsuario(
                                                it
                                            )
                                        )
                                    },
                                    label = "Apelido",
                                    placeholder = "Ex: thiago",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        enabled = !uiState.isSavingApelido &&
                                                uiState.apelidoUsuario.trim() != uiState.apelidoUsuarioSalvo,
                                        onClick = {
                                            viewModel.onAction(AparenciaAction.SalvarApelidoUsuario)
                                        }
                                    ) {
                                        Text(
                                            if (uiState.isSavingApelido) {
                                                "Salvando..."
                                            } else {
                                                "Salvar apelido"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.searchTargetHighlight(
                            highlightedTarget == SettingsSearchTargets.APARENCIA_SPLASH,
                            MaterialTheme.colorScheme.primary,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SectionHeader(title = "Telas splash", icon = Icons.Outlined.AutoAwesome)
                        ThemedSectionSurface(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Exibir telas splash",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Mostra a animação de abertura do app. Pode ser desativado a qualquer momento.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Switch(
                                    checked = uiState.exibirTelaSplash,
                                    onCheckedChange = {
                                        viewModel.onAction(
                                            AparenciaAction.ToggleExibirTelaSplash(it)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.searchTargetHighlight(
                            highlightedTarget == SettingsSearchTargets.APARENCIA_TEMA,
                            MaterialTheme.colorScheme.primary,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SectionHeader(title = "Tema do aplicativo", icon = Icons.Outlined.Palette)

                        ThemedSectionSurface(
                            onClick = {
                                viewModel.onAction(AparenciaAction.ToggleTemaExpandido)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                ThemedIconTile(
                                    icon = Icons.Outlined.Palette,
                                    tint = MaterialTheme.colorScheme.primary
                                )

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = AppTheme.fromKey(uiState.temaSelecionado).titulo,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = if (uiState.temaExpandido) {
                                            "Toque para recolher a lista de temas"
                                        } else {
                                            "Toque para escolher outro tema"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Icon(
                                    imageVector = if (uiState.temaExpandido) {
                                        Icons.Default.KeyboardArrowUp
                                    } else {
                                        Icons.Default.KeyboardArrowDown
                                    },
                                    contentDescription = if (uiState.temaExpandido) {
                                        "Recolher temas"
                                    } else {
                                        "Expandir temas"
                                    },
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        AnimatedVisibility(visible = uiState.temaExpandido) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TemaOption(
                                    tema = AppTheme.LIGHT,
                                    icon = Icons.Outlined.LightMode,
                                    isSelected = uiState.temaSelecionado == AppTheme.LIGHT.key,
                                    isPremiumAtivo = uiState.isPremiumAtivo,
                                    onClick = {
                                        viewModel.onAction(
                                            AparenciaAction.PrevisualiarTema(
                                                AppTheme.LIGHT.key
                                            )
                                        )
                                    }
                                )

                                TemaOption(
                                    tema = AppTheme.DARK,
                                    icon = Icons.Outlined.DarkMode,
                                    isSelected = uiState.temaSelecionado == AppTheme.DARK.key,
                                    isPremiumAtivo = uiState.isPremiumAtivo,
                                    onClick = {
                                        viewModel.onAction(
                                            AparenciaAction.PrevisualiarTema(
                                                AppTheme.DARK.key
                                            )
                                        )
                                    }
                                )

                                TemaOption(
                                    tema = AppTheme.LIGHT_PREMIUM,
                                    icon = Icons.Outlined.LightMode,
                                    isSelected = uiState.temaSelecionado == AppTheme.LIGHT_PREMIUM.key,
                                    isPremiumAtivo = uiState.isPremiumAtivo,
                                    onClick = {
                                        viewModel.onAction(
                                            AparenciaAction.PrevisualiarTema(
                                                AppTheme.LIGHT_PREMIUM.key
                                            )
                                        )
                                    }
                                )

                                TemaOption(
                                    tema = AppTheme.DARK_PREMIUM,
                                    icon = Icons.Outlined.Contrast,
                                    isSelected = uiState.temaSelecionado == AppTheme.DARK_PREMIUM.key,
                                    isPremiumAtivo = uiState.isPremiumAtivo,
                                    onClick = {
                                        viewModel.onAction(
                                            AparenciaAction.PrevisualiarTema(
                                                AppTheme.DARK_PREMIUM.key
                                            )
                                        )
                                    }
                                )

                                TemaOption(
                                    tema = AppTheme.DARKULA,
                                    icon = Icons.Outlined.Code,
                                    isSelected = uiState.temaSelecionado == AppTheme.DARKULA.key,
                                    isPremiumAtivo = uiState.isPremiumAtivo,
                                    onClick = {
                                        viewModel.onAction(
                                            AparenciaAction.PrevisualiarTema(
                                                AppTheme.DARKULA.key
                                            )
                                        )
                                    }
                                )

                                TemaOption(
                                    tema = AppTheme.AMOLED_DARK,
                                    icon = Icons.Outlined.Brightness2,
                                    isSelected = uiState.temaSelecionado == AppTheme.AMOLED_DARK.key,
                                    isPremiumAtivo = uiState.isPremiumAtivo,
                                    onClick = {
                                        viewModel.onAction(
                                            AparenciaAction.PrevisualiarTema(
                                                AppTheme.AMOLED_DARK.key
                                            )
                                        )
                                    }
                                )

                                TemaOption(
                                    tema = AppTheme.SYSTEM,
                                    icon = Icons.Outlined.PhoneAndroid,
                                    isSelected = uiState.temaSelecionado == AppTheme.SYSTEM.key,
                                    isPremiumAtivo = uiState.isPremiumAtivo,
                                    onClick = {
                                        viewModel.onAction(
                                            AparenciaAction.PrevisualiarTema(
                                                AppTheme.SYSTEM.key
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(
                            title = "Visual do app",
                            icon = Icons.Outlined.Widgets
                        )
                        Text(
                            text = "Escolha a linguagem visual dos componentes — independente do tema claro/escuro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppVisualStyle.todos.forEach { estilo ->
                                EstiloVisualOption(
                                    estilo = estilo,
                                    isSelected = uiState.estiloVisualSelecionado == estilo.key,
                                    onClick = {
                                        viewModel.onAction(
                                            AparenciaAction.SelecionarEstiloVisual(estilo.key)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.searchTargetHighlight(
                            highlightedTarget == SettingsSearchTargets.APARENCIA_VISUALIZACAO_TURNO,
                            MaterialTheme.colorScheme.primary,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SectionHeader(
                            title = "Visualização de turnos",
                            icon = Icons.Outlined.ViewTimeline
                        )
                        Text(
                            text = "Escolha como os turnos (entrada/saída) do dia são exibidos na tela inicial.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            EstiloVisualizacaoTurno.entries.forEach { estilo ->
                                EstiloVisualizacaoTurnoOption(
                                    estilo = estilo,
                                    isSelected = uiState.estiloVisualizacaoTurnoSelecionado == estilo.key,
                                    onClick = {
                                        viewModel.onAction(
                                            AparenciaAction.SelecionarEstiloVisualizacaoTurno(estilo.key)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    item {
                        Column(
                            modifier = Modifier.searchTargetHighlight(
                                highlightedTarget == SettingsSearchTargets.APARENCIA_MATERIAL_YOU,
                                MaterialTheme.colorScheme.primary,
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SectionHeader(
                                title = "Material You",
                                icon = Icons.Outlined.AutoAwesome
                            )
                            ThemedSectionSurface(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Cores dinâmicas",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Adapta as cores ao papel de parede do sistema",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Switch(
                                        checked = uiState.corDinamicaAtiva,
                                        onCheckedChange = {
                                            viewModel.onAction(AparenciaAction.ToggleCorDinamica(it))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.searchTargetHighlight(
                            highlightedTarget == SettingsSearchTargets.APARENCIA_ACESSIBILIDADE,
                            MaterialTheme.colorScheme.primary,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SectionHeader(title = "Acessibilidade", icon = Icons.Outlined.Contrast)
                        ThemedSectionSurface(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "🚧 Em breve",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Opções de alto contraste e ajuste de tamanho de fonte estarão disponíveis em uma próxima atualização.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(96.dp)) }
            }

            AnimatedVisibility(
                visible = uiState.temaEmPrevia != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                uiState.temaEmPrevia?.let { temaPrevia ->
                    MeuPontoTheme(temaForcado = temaPrevia) {
                        TemaPreviewBar(
                            onConfirmar = { viewModel.onAction(AparenciaAction.ConfirmarPrevia) },
                            onCancelar = { viewModel.onAction(AparenciaAction.CancelarPrevia) }
                        )
                    }
                }
            }
        } // Box
    }
}

@Composable
private fun TemaPreviewBar(
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 8.dp,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Prévia do tema",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.secondary,
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.surface,
                    MaterialTheme.colorScheme.background
                ).forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(onClick = onCancelar, modifier = Modifier.weight(1f)) {
                    Text("Cancelar")
                }
                Button(onClick = onConfirmar, modifier = Modifier.weight(1f)) {
                    Text("Aplicar")
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun TemaOption(
    tema: AppTheme,
    icon: ImageVector,
    isSelected: Boolean,
    isPremiumAtivo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bloqueado = tema.isPremium && !isPremiumAtivo

    ThemedSectionSurface(
        onClick = onClick,
        selected = isSelected,
        modifier = modifier.fillMaxWidth()
    ) {
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
            ) {
                ThemedIconTile(
                    icon = icon,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tema.titulo,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tema.subtitulo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                when {
                    isSelected -> Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selecionado",
                        tint = MaterialTheme.colorScheme.primary
                    )

                    bloqueado -> PremiumBadge()
                }
            }
        }
    }
}

@Composable
private fun EstiloVisualOption(
    estilo: AppVisualStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedSectionSurface(
        onClick = onClick,
        selected = isSelected,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            ThemedIconTile(
                icon = Icons.Outlined.Widgets,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = estilo.titulo,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = estilo.subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selecionado",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun EstiloVisualizacaoTurnoOption(
    estilo: EstiloVisualizacaoTurno,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedSectionSurface(
        onClick = onClick,
        selected = isSelected,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            ThemedIconTile(
                icon = Icons.Outlined.ViewTimeline,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = estilo.titulo,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = estilo.subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selecionado",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
