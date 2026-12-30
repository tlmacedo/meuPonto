// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/AusenciasScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloTipoCompleto
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.components.FotoPontoModal
import br.com.tlmacedo.meuponto.presentation.screen.history.ESPACO_FIM_COM_FAB
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.CartaoDoAno
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.LinhaDaAusencia
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.BarraFiltrosAusencias
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.AusenciaFilterBottomSheet
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.YearMonth
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Tela de listagem de ausências.
 *
 * @author Thiago
 * @since 4.0.0
 * @updated 5.6.0 - Filtros múltiplos e lista unificada
 * @updated 12.2.0 - Adicionada visualização de calendário anual
 * @updated 1.2.20 - Removido resumo estatístico da lista de ausências
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AusenciasScreen(
    onVoltar: () -> Unit,
    onNovaAusencia: () -> Unit,
    onNovaAusenciaComData: (String) -> Unit,
    onEditarAusencia: (Long) -> Unit,
    onNavigateToDia: (LocalDate) -> Unit,
    viewModel: AusenciasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showFilterSheet by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    // Eventos
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is AusenciasUiEvent.Voltar -> onVoltar()
                is AusenciasUiEvent.NavegarParaNovaAusencia -> onNovaAusencia()
                is AusenciasUiEvent.NavegarParaEditarAusencia -> onEditarAusencia(event.ausenciaId)
                is AusenciasUiEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(
                        event.mensagem,
                        duration = SnackbarDuration.Short
                    )
                }

                is AusenciasUiEvent.MostrarErro -> {
                    snackbarHostState.showSnackbar(event.mensagem, duration = SnackbarDuration.Long)
                }
            }
        }
    }

    // Dialog de confirmação de exclusão
    if (uiState.showDeleteDialog && uiState.ausenciaParaExcluir != null) {
        ThemedAlertDialog(
            onDismissRequest = { viewModel.onAction(AusenciasAction.CancelarExclusao) },
            title = { Text(stringResource(R.string.ausencia_excluir)) },
            text = {
                Text(
                    stringResource(
                        R.string.ausencia_confirmar_exclusao_pergunta,
                        stringResource(uiState.ausenciaParaExcluir!!.tipo.rotuloRes()),
                        uiState.ausenciaParaExcluir!!.formatarPeriodo()
                    )
                )
            },
            confirmButton = {
                BotaoPerigo(
                    texto = stringResource(R.string.btn_excluir),
                    onClick = { viewModel.onAction(AusenciasAction.ConfirmarExclusao) }
                )
            },
            dismissButton = {
                BotaoTexto(
                    texto = stringResource(R.string.btn_cancelar),
                    onClick = { viewModel.onAction(AusenciasAction.CancelarExclusao) }
                )
            }
        )
    }

    uiState.ausenciaParaVerFoto?.let { ausencia ->
        val path = uiState.ausenciaFotoPathResolvido
        if (!path.isNullOrBlank()) {
            FotoPontoModal(
                tipoDescricao = ausencia.rotuloTipoCompleto(LocalContext.current.resources),
                fotoPath = path,
                onDismiss = { viewModel.onAction(AusenciasAction.FecharModalFoto) },
                onSalvarFoto = { novoPath ->
                    viewModel.onAction(AusenciasAction.SalvarFotoEditada(ausencia, novoPath))
                }
            )
        }
    }

    ThemedScaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                MeuPontoTopBar(
                    title = stringResource(R.string.ausencias_titulo),
                    subtitle = uiState.empregoAtivo?.apelido?.uppercase(),
                    logo = uiState.empregoAtivo?.logo,
                    showBackButton = true,
                    onBackClick = { viewModel.onAction(AusenciasAction.Voltar) },
                    actions = {
                        IconButton(onClick = { viewModel.onAction(AusenciasAction.ToggleVisualizacao) }) {
                            Icon(
                                imageVector = if (uiState.visualizacaoCalendario) IconesApp.Lista else IconesApp.Grade,
                                contentDescription = stringResource(
                                    if (uiState.visualizacaoCalendario) R.string.ausencia_ver_lista else R.string.ausencia_ver_calendario
                                )
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.onAction(AusenciasAction.NovaAusencia) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(IconesApp.Adicionar, contentDescription = null) },
                    text = { Text(stringResource(R.string.ausencia_adicionar)) }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (!uiState.visualizacaoCalendario) {
                    // Filtros (apenas na lista): chip que abre a folha e chips dos filtros ativos.
                    BarraFiltrosAusencias(
                        tipos = uiState.filtroTipos,
                        ano = uiState.filtroAno,
                        onAbrirFiltros = { showFilterSheet = true },
                        onRemoverTipo = { tipo ->
                            viewModel.onAction(
                                AusenciasAction.AplicarFiltros(uiState.filtroTipos - tipo, uiState.filtroAno, uiState.ordemData)
                            )
                        },
                        onRemoverAno = {
                            viewModel.onAction(
                                AusenciasAction.AplicarFiltros(uiState.filtroTipos, null, uiState.ordemData)
                            )
                        },
                        onLimpar = { viewModel.onAction(AusenciasAction.LimparFiltros) }
                    )
                } else {
                    // Seletor de Ano no Calendário
                    YearNavigator(
                        ano = uiState.filtroAno ?: java.time.LocalDate.now().year,
                        onAnoAnterior = {
                            viewModel.onAction(
                                AusenciasAction.FiltroAnoChange(
                                    (uiState.filtroAno ?: java.time.LocalDate.now().year) - 1
                                )
                            )
                        },
                        onProximoAno = {
                            viewModel.onAction(
                                AusenciasAction.FiltroAnoChange(
                                    (uiState.filtroAno ?: java.time.LocalDate.now().year) + 1
                                )
                            )
                        }
                    )
                }

                // Conteúdo
                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    !uiState.temEmpregoAtivo -> {
                        EmptyState(
                            icone = IconesApp.Empresa,
                            titulo = stringResource(R.string.ausencia_sem_emprego_titulo),
                            mensagem = stringResource(R.string.ausencia_sem_emprego_desc)
                        )
                    }

                    uiState.visualizacaoCalendario -> {
                        val listState = rememberLazyListState()
                        val ano = uiState.filtroAno ?: java.time.LocalDate.now().year
                        val months = remember(ano) { (1..12).map { YearMonth.of(ano, it) } }

                        // Scroll para o mês atual
                        LaunchedEffect(ano) {
                            val currentYearMonth = YearMonth.now()
                            if (currentYearMonth.year == ano) {
                                listState.scrollToItem(currentYearMonth.monthValue - 1)
                            } else {
                                listState.scrollToItem(0)
                            }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = ESPACO_FIM_COM_FAB)
                        ) {
                            itensCalendarioAusencias(
                                meses = months,
                                diasHistorico = uiState.diasHistorico,
                                onNovaAusencia = { data -> onNovaAusenciaComData(data.toString()) }
                            )
                        }
                    }

                    uiState.ausenciasFiltradas.isEmpty() -> {
                        EmptyState(
                            icone = IconesApp.Calendario,
                            titulo = if (uiState.temFiltrosAtivos) {
                                stringResource(R.string.ausencia_vazia_filtros_titulo)
                            } else {
                                stringResource(R.string.ausencia_vazia_titulo)
                            },
                            mensagem = if (uiState.temFiltrosAtivos) {
                                stringResource(R.string.ausencia_vazia_filtros_desc)
                            } else {
                                stringResource(R.string.ausencia_vazia_desc)
                            },
                            showLimparFiltros = uiState.temFiltrosAtivos,
                            onLimparFiltros = { viewModel.onAction(AusenciasAction.LimparFiltros) }
                        )
                    }

                    else -> {
                        // Um cartão por ano, recolhível; a ordem dos anos segue a ordenação escolhida nos filtros.
                        val porAno = remember(uiState.ausenciasFiltradas) {
                            uiState.ausenciasFiltradas.groupBy { it.dataInicio.year }.toList()
                        }
                        var anosRecolhidos by rememberSaveable { mutableStateOf(listOf<Int>()) }
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = ESPACO_FIM_COM_FAB
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(items = porAno, key = { it.first }) { (ano, doAno) ->
                                CartaoDoAno(
                                    ano = ano,
                                    ausencias = doAno,
                                    expandido = ano !in anosRecolhidos,
                                    onAlternar = {
                                        anosRecolhidos = if (ano in anosRecolhidos) anosRecolhidos - ano else anosRecolhidos + ano
                                    }
                                ) { ausencia ->
                                    LinhaDaAusencia(
                                        ausencia = ausencia,
                                        onEditar = { viewModel.onAction(AusenciasAction.EditarAusencia(ausencia)) },
                                        onExcluir = { viewModel.onAction(AusenciasAction.SolicitarExclusao(ausencia)) },
                                        onVisualizarImagem = if (!ausencia.imagemUri.isNullOrBlank()) {
                                            { viewModel.onAction(AusenciasAction.VisualizarFoto(ausencia)) }
                                        } else {
                                            null
                                        },
                                        /*
                                         * A inclusão da imagem permanece centralizada no
                                         * formulário de edição, que já controla seleção,
                                         * persistência e atualização do comprovante.
                                         */
                                        onAdicionarImagem = if (ausencia.imagemUri.isNullOrBlank()) {
                                            { viewModel.onAction(AusenciasAction.EditarAusencia(ausencia)) }
                                        } else {
                                            null
                                        },
                                        onClick = { onNavigateToDia(ausencia.dataInicio) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showFilterSheet) {
                    AusenciaFilterBottomSheet(
                        tiposSelecionados = uiState.filtroTipos,
                        anoSelecionado = uiState.filtroAno,
                        anosDisponiveis = uiState.anosDisponiveis,
                        ordemData = uiState.ordemData,
                        onDismissRequest = { showFilterSheet = false },
                        onApply = { tipos, ano, ordem ->
                            viewModel.onAction(AusenciasAction.AplicarFiltros(tipos, ano, ordem))
                            showFilterSheet = false
                        },
                        onClear = {
                            viewModel.onAction(AusenciasAction.LimparFiltros)
                        }
                    )
                }
            }
        }
}

@Composable
private fun YearNavigator(
    ano: Int,
    onAnoAnterior: () -> Unit,
    onProximoAno: () -> Unit
) {
    // Cartão neutro (mesma superfície dos cartões da lista): sem sombra, sem fundo próprio nos botões.
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            IconButton(onClick = onAnoAnterior) {
                Icon(IconesApp.Anterior, stringResource(R.string.ausencia_ano_anterior), tint = acentoSecundario())
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(IconesApp.Calendario, null, tint = acentoSecundario(), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ano.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
            IconButton(onClick = onProximoAno) {
                Icon(IconesApp.Avancar, stringResource(R.string.ausencia_proximo_ano), tint = acentoSecundario())
            }
        }
    }
}

@Composable
private fun EmptyState(
    icone: ImageVector,
    titulo: String,
    mensagem: String,
    showLimparFiltros: Boolean = false,
    onLimparFiltros: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier.size(72.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(36.dp))
            }
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = mensagem,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (showLimparFiltros) {
                TextButton(onClick = onLimparFiltros) {
                    Text(stringResource(R.string.ausencia_filtros_limpar))
                }
            }
        }
    }
}
