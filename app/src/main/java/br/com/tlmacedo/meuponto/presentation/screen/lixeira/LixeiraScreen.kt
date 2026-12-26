// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/lixeira/LixeiraScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.lixeira

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.SelectionTopAppBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.platform.LocalContext

/**
 * Tela de Lixeira.
 *
 * Exibe pontos excluídos (soft delete) com opções de restaurar
 * ou excluir permanentemente.
 *
 * @author Thiago
 * @since 9.2.0
 * @updated 11.0.0 - Refatorado para soft delete
 */
@Composable
fun LixeiraScreen(
    onNavigateBack: () -> Unit,
    viewModel: LixeiraViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Eventos
    val recursos = LocalContext.current.resources
    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is LixeiraUiEvent.Erro -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }

                is LixeiraUiEvent.Voltar -> onNavigateBack()

                is LixeiraUiEvent.ItemRestaurado -> {
                    snackbarHostState.showSnackbar(recursos.getString(R.string.lix_registro_restaurado, evento.dataFormatada))
                }

                is LixeiraUiEvent.ItensRestaurados -> {
                    snackbarHostState.showSnackbar(
                        recursos.getQuantityString(
                            R.plurals.lix_registros_restaurados, formaPlural(evento.quantidade), evento.quantidade
                        )
                    )
                }

                is LixeiraUiEvent.ItemExcluido -> {
                    snackbarHostState.showSnackbar(recursos.getString(R.string.lix_registro_excluido, evento.dataFormatada))
                }

                is LixeiraUiEvent.ItensExcluidos -> {
                    snackbarHostState.showSnackbar(
                        recursos.getQuantityString(
                            R.plurals.lix_registros_excluidos, formaPlural(evento.quantidade), evento.quantidade
                        )
                    )
                }

                is LixeiraUiEvent.LixeiraEsvaziada -> {
                    snackbarHostState.showSnackbar(recursos.getString(R.string.lix_esvaziada))
                }

                is LixeiraUiEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }
            }
        }
    }

    // Back handler para modo seleção
    BackHandler(enabled = uiState.modoSelecao) {
        viewModel.onAction(LixeiraAction.DesativarModoSelecao)
    }

    LixeiraContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LixeiraContent(
    uiState: LixeiraUiState,
    snackbarHostState: SnackbarHostState,
    onAction: (LixeiraAction) -> Unit
) {
    ThemedScaffold(
        topBar = {
            if (uiState.modoSelecao) {
                SelectionTopBar(
                    quantidadeSelecionados = uiState.quantidadeSelecionados,
                    todosSelecionados = uiState.todosSelecionados,
                    onSelecionarTodos = { onAction(LixeiraAction.SelecionarTodos) },
                    onLimparSelecao = { onAction(LixeiraAction.LimparSelecao) },
                    onRestaurarSelecionados = { onAction(LixeiraAction.RestaurarSelecionados) },
                    onExcluirSelecionados = { onAction(LixeiraAction.ExcluirSelecionados) },
                    onFechar = { onAction(LixeiraAction.DesativarModoSelecao) }
                )
            } else {
                MeuPontoTopBar(
                    title = stringResource(R.string.lix_titulo),
                    subtitle = uiState.empregoApelido?.uppercase(),
                    logo = uiState.empregoLogo,
                    showBackButton = true,
                    onBackClick = { onAction(LixeiraAction.Voltar) },
                    actions = {
                        // Ordenação
                        var showMenuOrdenacao by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showMenuOrdenacao = true }) {
                                Icon(
                                    imageVector = IconesApp.Ordenar,
                                    contentDescription = stringResource(R.string.lix_ordenar)
                                )
                            }

                            DropdownMenu(
                                expanded = showMenuOrdenacao,
                                onDismissRequest = { showMenuOrdenacao = false }
                            ) {
                                OrdenacaoLixeira.entries.forEach { opcao ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(opcao.labelRes),
                                                fontWeight = if (opcao == uiState.ordenacao) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onAction(LixeiraAction.AlterarOrdenacao(opcao))
                                            showMenuOrdenacao = false
                                        }
                                    )
                                }
                            }
                        }

                        // Menu de opções
                        var showMenuOpcoes by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showMenuOpcoes = true }) {
                                Icon(
                                    imageVector = IconesApp.MaisAcoes,
                                    contentDescription = stringResource(R.string.lix_mais_opcoes)
                                )
                            }

                            DropdownMenu(
                                expanded = showMenuOpcoes,
                                onDismissRequest = { showMenuOpcoes = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.lix_esvaziar_lixeira)) },
                                    onClick = {
                                        showMenuOpcoes = false
                                        onAction(LixeiraAction.SolicitarEsvaziarLixeira)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = IconesApp.LimparTudo,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    enabled = uiState.pontosNaLixeira.isNotEmpty()
                                )
                            }
                        }
                    }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LixeiraCorpo(uiState = uiState, onAction = onAction)
        }
    }

    // Diálogos
    if (uiState.showConfirmacaoRestaurar && uiState.pontoParaAcao != null) {
        ConfirmacaoRestaurarDialog(
            dataFormatada = uiState.pontoParaAcao.dataFormatada,
            onConfirmar = { onAction(LixeiraAction.ConfirmarRestaurar) },
            onCancelar = { onAction(LixeiraAction.CancelarRestaurar) }
        )
    }

    if (uiState.showConfirmacaoExcluir && uiState.pontoParaAcao != null) {
        ConfirmacaoExcluirDialog(
            dataFormatada = uiState.pontoParaAcao.dataFormatada,
            onConfirmar = { onAction(LixeiraAction.ConfirmarExcluir) },
            onCancelar = { onAction(LixeiraAction.CancelarExcluir) }
        )
    }

    if (uiState.showConfirmacaoEsvaziar) {
        ConfirmacaoEsvaziarDialog(
            quantidade = uiState.quantidadeItens,
            onConfirmar = { onAction(LixeiraAction.ConfirmarEsvaziarLixeira) },
            onCancelar = { onAction(LixeiraAction.CancelarEsvaziarLixeira) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    quantidadeSelecionados: Int,
    todosSelecionados: Boolean,
    onSelecionarTodos: () -> Unit,
    onLimparSelecao: () -> Unit,
    onRestaurarSelecionados: () -> Unit,
    onExcluirSelecionados: () -> Unit,
    onFechar: () -> Unit
) {
    SelectionTopAppBar(
        title = {
            Text(pluralStringResource(R.plurals.lix_selecionados, formaPlural(quantidadeSelecionados), quantidadeSelecionados))
        },
        navigationIcon = {
            IconButton(onClick = onFechar) {
                Icon(
                    imageVector = IconesApp.Fechar,
                    contentDescription = stringResource(R.string.lix_fechar_selecao)
                )
            }
        },
        actions = {
            // Selecionar todos
            IconButton(
                onClick = if (todosSelecionados) onLimparSelecao else onSelecionarTodos
            ) {
                Icon(
                    imageVector = IconesApp.SelecionarTudo,
                    contentDescription = stringResource(
                        if (todosSelecionados) R.string.lix_limpar_selecao else R.string.lix_selecionar_todos
                    )
                )
            }

            // Restaurar selecionados
            IconButton(
                onClick = onRestaurarSelecionados,
                enabled = quantidadeSelecionados > 0
            ) {
                Icon(
                    imageVector = IconesApp.Restaurar,
                    contentDescription = stringResource(R.string.lix_restaurar_selecionados),
                    tint = if (quantidadeSelecionados > 0)
                        acentoSecundario()
                    else
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }

            // Excluir selecionados
            IconButton(
                onClick = onExcluirSelecionados,
                enabled = quantidadeSelecionados > 0
            ) {
                Icon(
                    imageVector = IconesApp.Lixeira,
                    contentDescription = stringResource(R.string.lix_excluir_selecionados),
                    tint = if (quantidadeSelecionados > 0)
                        MaterialTheme.colorScheme.error
                    else
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }
        }
    )
}

/**
 * Corpo da tela (banner de erro, carregando, vazio ou lista), sem Scaffold, ViewModel nem diálogos.
 * Separado para poder ser capturado em testes de captura sem Hilt.
 */
@Composable
internal fun LixeiraCorpo(
    uiState: LixeiraUiState,
    onAction: (LixeiraAction) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Erro: faixa no topo, empurrando o conteúdo (não sobrepõe a lista)
        uiState.mensagemErro?.let { erro ->
            ErrorBanner(
                mensagem = erro,
                onDismiss = { onAction(LixeiraAction.LimparErro) }
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            when {
                uiState.isLoading -> LoadingState()
                uiState.isEmpty -> EmptyState()
                else -> LixeiraList(
                    itens = uiState.pontosFiltrados,
                    pontosSelecionados = uiState.pontosSelecionados,
                    modoSelecao = uiState.modoSelecao,
                    quantidadeExpirandoEmBreve = uiState.quantidadeExpirandoEmBreve,
                    onItemClick = { item ->
                        if (uiState.modoSelecao) {
                            onAction(LixeiraAction.ToggleSelecao(item.id))
                        }
                    },
                    onItemLongClick = { item ->
                        if (!uiState.modoSelecao) {
                            onAction(LixeiraAction.AtivarModoSelecao)
                        }
                        onAction(LixeiraAction.ToggleSelecao(item.id))
                    },
                    onRestaurar = { item -> onAction(LixeiraAction.SolicitarRestaurar(item.ponto)) },
                    onExcluir = { item -> onAction(LixeiraAction.SolicitarExcluir(item.ponto)) }
                )
            }
        }
    }
}
