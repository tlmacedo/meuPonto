package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.presentation.components.BotaoMaisAcoes
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.EtiquetaAcento
import br.com.tlmacedo.meuponto.presentation.components.ItemMenuAcao
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.SelectionTopAppBar
import br.com.tlmacedo.meuponto.presentation.components.SwitchPadrao
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.pluralizar
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

@Composable
fun VersoesJornadaScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEditar: (Long, Long) -> Unit,
    onNavigateToComparar: (Long, Long, Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VersoesJornadaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is VersoesJornadaEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }

                is VersoesJornadaEvent.NavegarParaEditar -> {
                    onNavigateToEditar(uiState.empregoId, evento.versaoId)
                }

                is VersoesJornadaEvent.NavegarParaComparar -> {
                    onNavigateToComparar(evento.empregoId, evento.v1, evento.v2)
                }

                is VersoesJornadaEvent.Voltar -> {
                    onNavigateBack()
                }

                else -> Unit
            }
        }
    }

    VersoesJornadaContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}

/**
 * Conteúdo da tela de listagem de versões de jornada, desacoplado do ViewModel.
 *
 * Cartões neutros com o menu ⋮ (Editar, Definir como vigente, Excluir); o verde fica só no botão "Nova versão".
 * Toque longo seleciona versões para comparar (comportamento mantido).
 */
@Composable
fun VersoesJornadaContent(
    uiState: VersoesJornadaUiState,
    onAction: (VersoesJornadaAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    ThemedScaffold(
        topBar = {
            if (uiState.modoSelecao) {
                SelectionTopBar(
                    count = uiState.versoesSelecionadas.size,
                    onComparar = { onAction(VersoesJornadaAction.CompararSelecionadas) },
                    onClose = { onAction(VersoesJornadaAction.LimparSelecao) }
                )
            } else {
                MeuPontoTopBar(
                    title = "Versões de Jornada",
                    subtitle = (uiState.empregoApelido ?: uiState.nomeEmprego).uppercase(),
                    logo = uiState.empregoLogo,
                    showBackButton = true,
                    onBackClick = onNavigateBack
                )
            }
        },
        floatingActionButton = {
            if (!uiState.isLoading && !uiState.modoSelecao) {
                // Único elemento verde (primary) da tela, conforme a regra 60/30/10.
                ExtendedFloatingActionButton(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = { onAction(VersoesJornadaAction.CriarNovaVersao) },
                    icon = { Icon(IconesApp.Adicionar, contentDescription = null) },
                    text = { Text("Nova versão") }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    CircularProgressIndicator(modifier = Modifier.padding(24.dp))
                }
            }

            uiState.errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    Text(
                        text = uiState.errorMessage ?: "Erro desconhecido",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }

            !uiState.temVersoes -> {
                EmptyStateVersoes(modifier = Modifier.padding(paddingValues))
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        // Folga embaixo para o último cartão não ficar atrás do botão "Nova versão".
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    item {
                        VersoesResumo(
                            nomeEmprego = uiState.nomeEmprego,
                            totalVersoes = uiState.totalVersoes
                        )
                    }

                    uiState.versaoVigente?.let { vigente ->
                        item { TituloSecao("Versão vigente") }
                        item {
                            VersaoCartao(
                                versao = vigente,
                                isVigente = true,
                                uiState = uiState,
                                onAction = onAction
                            )
                        }
                    }

                    val historicas = uiState.versoes.filterNot { it.vigente }
                    if (historicas.isNotEmpty()) {
                        item { TituloSecao("Histórico") }
                        items(historicas, key = { it.id }) { versao ->
                            VersaoCartao(
                                versao = versao,
                                isVigente = false,
                                uiState = uiState,
                                onAction = onAction
                            )
                        }
                    }
                }
            }
        }

        if (uiState.mostrarDialogNovaVersao) {
            NovaVersaoDialog(
                dataInicio = uiState.dataInicioNovaVersao,
                descricao = uiState.descricaoNovaVersao,
                copiarHorarios = uiState.copiarHorariosNovaVersao,
                isSaving = uiState.isCriando,
                onDataInicioChange = { onAction(VersoesJornadaAction.AlterarDataInicioNovaVersao(it)) },
                onDescricaoChange = { onAction(VersoesJornadaAction.AlterarDescricaoNovaVersao(it)) },
                onCopiarHorariosToggle = { onAction(VersoesJornadaAction.ToggleCopiarHorariosNovaVersao(it)) },
                onConfirmar = { onAction(VersoesJornadaAction.ConfirmarNovaVersao) },
                onDismiss = { onAction(VersoesJornadaAction.FecharDialogNovaVersao) }
            )
        }

        uiState.versaoParaExcluir?.let { versao ->
            ThemedAlertDialog(
                onDismissRequest = { onAction(VersoesJornadaAction.FecharDialogExcluir) },
                title = { Text("Excluir versão") },
                text = {
                    Text("Tem certeza que deseja excluir a versão \"${versao.titulo}\"? Esta ação não pode ser desfeita.")
                },
                confirmButton = {
                    if (uiState.isExcluindo) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.error,
                            strokeWidth = 2.dp
                        )
                    } else {
                        BotaoPerigo(texto = "Excluir", onClick = { onAction(VersoesJornadaAction.ConfirmarExclusao) })
                    }
                },
                dismissButton = {
                    BotaoTexto(texto = "Cancelar", onClick = { onAction(VersoesJornadaAction.FecharDialogExcluir) })
                }
            )
        }
    }
}

@Composable
private fun TituloSecao(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp)
    )
}

/** Diálogo de nova versão: campos e interruptor padrão do app; "Criar versão" é o botão principal do diálogo. */
@Composable
private fun NovaVersaoDialog(
    dataInicio: LocalDate,
    descricao: String,
    copiarHorarios: Boolean,
    isSaving: Boolean,
    onDataInicioChange: (LocalDate) -> Unit,
    onDescricaoChange: (String) -> Unit,
    onCopiarHorariosToggle: (Boolean) -> Unit,
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova versão de jornada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "A nova versão passará a valer a partir da data de início selecionada. A versão anterior será encerrada automaticamente um dia antes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                CampoData(
                    data = dataInicio,
                    onDataChange = onDataInicioChange,
                    rotulo = "Data de início",
                    modifier = Modifier.fillMaxWidth()
                )

                CampoTexto(
                    valor = descricao,
                    onValorChange = onDescricaoChange,
                    rotulo = "Descrição",
                    dica = "Ex: Horário de Verão, Promoção...",
                    modifier = Modifier.fillMaxWidth()
                )

                // Linha inteira alterna o interruptor (alvo de toque de 48dp) e o texto quebra com fonte grande.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(value = copiarHorarios, role = Role.Switch, onValueChange = onCopiarHorariosToggle)
                ) {
                    Text(
                        text = "Copiar horários da versão atual",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    SwitchPadrao(checked = copiarHorarios, onCheckedChange = null)
                }
            }
        },
        confirmButton = {
            BotaoPrincipal(texto = "Criar versão", onClick = onConfirmar, enabled = !isSaving)
        },
        dismissButton = {
            BotaoTexto(texto = "Cancelar", onClick = onDismiss)
        }
    )
}

/** Resumo em texto simples (sem cartão colorido): emprego e total de versões. */
@Composable
private fun VersoesResumo(
    nomeEmprego: String,
    totalVersoes: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            text = nomeEmprego,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = pluralizar(totalVersoes, "versão cadastrada", "versões cadastradas"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    count: Int,
    onComparar: () -> Unit,
    onClose: () -> Unit
) {
    SelectionTopAppBar(
        title = { Text(pluralizar(count, "selecionada", "selecionadas")) },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(IconesApp.Fechar, contentDescription = "Limpar seleção")
            }
        },
        actions = {
            if (count == 2) {
                IconButton(onClick = onComparar) {
                    Icon(IconesApp.Comparar, contentDescription = "Comparar")
                }
            }
        }
    )
}

/** Liga um cartão às ações da tela: toque edita (ou alterna a seleção), toque longo seleciona, ⋮ abre o menu. */
@Composable
private fun VersaoCartao(
    versao: VersaoJornada,
    isVigente: Boolean,
    uiState: VersoesJornadaUiState,
    onAction: (VersoesJornadaAction) -> Unit
) {
    VersaoJornadaCard(
        versao = versao,
        isVigente = isVigente,
        isSelected = uiState.versoesSelecionadas.contains(versao.id),
        modoSelecao = uiState.modoSelecao,
        onEditar = { onAction(VersoesJornadaAction.EditarVersao(versao.id)) },
        onAlternarSelecao = { onAction(VersoesJornadaAction.AlternarSelecaoVersao(versao.id)) },
        onDefinirVigente = { onAction(VersoesJornadaAction.DefinirComoVigente(versao.id)) },
        onExcluir = { onAction(VersoesJornadaAction.AbrirDialogExcluir(versao)) }
    )
}

/**
 * Cartão neutro de uma versão de jornada. A versão vigente leva a etiqueta "Vigente" em `acentoSecundario()` e o
 * menu só com "Editar"; as históricas oferecem também "Definir como vigente" e "Excluir" (perigo, com a confirmação
 * da tela). Em modo de seleção o menu some e o toque alterna a seleção.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun VersaoJornadaCard(
    versao: VersaoJornada,
    isVigente: Boolean,
    isSelected: Boolean,
    modoSelecao: Boolean,
    onEditar: () -> Unit,
    onAlternarSelecao: () -> Unit,
    onDefinirVigente: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuAberto by rememberSaveable(versao.id) { mutableStateOf(false) }

    CartaoNeutro(modifier = modifier, selecionado = isSelected) {
        // Todo o cartão é o alvo de toque (editar / alternar seleção); o ⋮ fica no canto superior, com seu próprio
        // alvo de 48dp, e as métricas usam a largura inteira (importante com fonte 2.0×).
        Column(
            modifier = Modifier
                .weight(1f)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = if (modoSelecao) "Alternar seleção de ${versao.titulo}" else "Editar ${versao.titulo}",
                    onLongClickLabel = "Selecionar ${versao.titulo} para comparar",
                    onLongClick = onAlternarSelecao,
                    onClick = { if (modoSelecao) onAlternarSelecao() else onEditar() }
                )
                .padding(start = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 14.dp, end = if (modoSelecao) 16.dp else 0.dp)
                ) {
                    Text(
                        text = versao.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = versao.periodoFormatado,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isVigente) {
                        Spacer(modifier = Modifier.height(6.dp))
                        EtiquetaAcento("Vigente")
                    }
                }
                if (!modoSelecao) {
                    BotaoMaisAcoes(
                        nome = versao.titulo,
                        aberto = menuAberto,
                        onAbrir = { menuAberto = true },
                        onFechar = { menuAberto = false }
                    ) {
                        ItemMenuAcao("Editar", IconesApp.Editar) { menuAberto = false; onEditar() }
                        if (!isVigente) {
                            ItemMenuAcao("Definir como vigente", IconesApp.UsarItem) { menuAberto = false; onDefinirVigente() }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ItemMenuAcao("Excluir", IconesApp.Lixeira, erro = true) { menuAberto = false; onExcluir() }
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(end = 16.dp, bottom = 14.dp)) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                // FlowRow: com fonte 2.0× as três métricas descem para a linha de baixo em vez de espremer.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Metrica(valor = versao.jornadaMaximaFormatada, rotulo = "Jornada máx.")
                    Metrica(valor = versao.intervaloInterjornadaFormatado, rotulo = "Interjornada")
                    Metrica(valor = "${versao.numeroVersao}", rotulo = "Versão")
                }
            }
        }
    }
}

@Composable
private fun Metrica(valor: String, rotulo: String) {
    Column {
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyStateVersoes(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Nenhuma versão cadastrada",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Crie a primeira versão de jornada para começar a configurar horários e regras específicas deste emprego. " +
                            "Toque em \"Nova versão\" para começar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
