package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.AjusteSalarial
import br.com.tlmacedo.meuponto.domain.model.HistoricoCargo
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.presentation.components.BotaoMaisAcoes
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.EtiquetaAcento
import br.com.tlmacedo.meuponto.presentation.components.ItemMenuAcao
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import br.com.tlmacedo.meuponto.util.pluralizar
import kotlinx.coroutines.flow.collectLatest
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Tela de listagem de cargos e salários de um emprego.
 *
 * Exibe o histórico completo de cargos com:
 * - Função/cargo
 * - Salário inicial
 * - Ajustes e dissídios (expansível)
 * - Período (início e fim)
 *
 * @author Thiago
 * @since 29.0.0
 */
@Composable
fun CargosScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEditarCargo: (Long, Long) -> Unit,
    onNavigateToNovoCargo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CargosViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is CargosEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                is CargosEvent.NavegarParaEditar -> onNavigateToEditarCargo(
                    evento.empregoId,
                    evento.cargoId
                )

                is CargosEvent.NavegarParaNovo -> onNavigateToNovoCargo(evento.empregoId)
            }
        }
    }

    CargosContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )
}

@Composable
internal fun CargosContent(
    uiState: CargosUiState,
    onAction: (CargosAction) -> Unit,
    onNavigateBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Cargos e Salários",
                subtitle = uiState.apelidoEmprego?.uppercase() ?: uiState.nomeEmprego,
                logo = uiState.logoEmprego,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        floatingActionButton = {
            // Único elemento verde (primary) da tela, conforme a regra 60/30/10.
            ExtendedFloatingActionButton(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = { onAction(CargosAction.NovoCargo) },
                icon = { Icon(IconesApp.Adicionar, contentDescription = null) },
                text = { Text("Novo cargo") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.cargos.isEmpty() -> {
                EmptyStateCargos(modifier = Modifier.padding(paddingValues))
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        // Folga embaixo para o último cartão não ficar atrás do botão "Novo cargo".
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    item {
                        ResumoCargos(
                            totalCargos = uiState.cargos.size,
                            cargoAtual = uiState.cargoAtual?.funcao
                        )
                    }

                    items(items = uiState.cargos, key = { it.id }) { cargo ->
                        CargoCard(
                            cargo = cargo,
                            ajustes = uiState.ajustesPorCargo[cargo.id] ?: emptyList(),
                            salarioAtual = uiState.salarioAtualPorCargo[cargo.id] ?: cargo.salarioInicial,
                            divergencias = uiState.divergenciasPorAjuste,
                            isAtual = cargo.id == uiState.cargoAtual?.id,
                            onEditar = { onAction(CargosAction.EditarCargo(cargo)) },
                            onExcluir = { onAction(CargosAction.SolicitarExclusao(cargo)) }
                        )
                    }
                }
            }
        }
    }

    // Dialog de confirmação de exclusão
    uiState.cargoParaExcluir?.let { cargo ->
        ThemedAlertDialog(
            onDismissRequest = { onAction(CargosAction.CancelarExclusao) },
            title = { Text("Excluir cargo") },
            text = {
                Text(
                    "Tem certeza que deseja excluir o cargo \"${cargo.funcao}\"?\n\n" +
                            "Todos os ajustes salariais associados também serão removidos."
                )
            },
            confirmButton = {
                if (uiState.isExcluindo) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.error,
                        strokeWidth = 2.dp
                    )
                } else {
                    BotaoPerigo(texto = "Excluir", onClick = { onAction(CargosAction.ConfirmarExclusao) })
                }
            },
            dismissButton = {
                BotaoTexto(texto = "Cancelar", onClick = { onAction(CargosAction.CancelarExclusao) })
            }
        )
    }
}

// ════════════════════════════════════════════════════════════════════════════════
// COMPONENTES
// ════════════════════════════════════════════════════════════════════════════════

/** Resumo em texto simples (sem cartão colorido): total de cargos e cargo atual. */
@Composable
private fun ResumoCargos(
    totalCargos: Int,
    cargoAtual: String?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            text = pluralizar(totalCargos, "cargo registrado", "cargos registrados"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (cargoAtual != null) {
            Text(
                text = "Cargo atual: $cargoAtual",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Cartão neutro de um cargo: tocar abre a edição; o ⋮ abre o menu com "Editar" e "Excluir" (perigo, com a
 * confirmação da tela). O cargo atual leva a etiqueta "Atual" em `acentoSecundario()`; o verde fica só no botão
 * "Novo cargo". Os registros salariais continuam expansíveis.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CargoCard(
    cargo: HistoricoCargo,
    ajustes: List<AjusteSalarial>,
    salarioAtual: Double,
    divergencias: Map<Long, CalculosSalariais.DivergenciaCascata>,
    isAtual: Boolean,
    onEditar: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))
    var expandido by rememberSaveable(cargo.id) { mutableStateOf(isAtual) }
    var menuAberto by rememberSaveable(cargo.id) { mutableStateOf(false) }

    CartaoNeutro(modifier = modifier) {
        Column(modifier = Modifier.weight(1f).padding(start = 16.dp, bottom = 8.dp)) {
            // Cabeçalho: o toque (Role.Button) cobre ícone e textos; o ⋮ fica fora, no canto, com seu alvo de 48dp.
            // Os registros salariais abaixo usam a largura inteira do cartão (importante com fonte 2.0×).
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Button, onClickLabel = "Editar ${cargo.funcao}", onClick = onEditar)
                        .padding(top = 14.dp, bottom = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = IconesApp.Cargo,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = cargo.funcao,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (isAtual) {
                        Spacer(modifier = Modifier.height(6.dp))
                        EtiquetaAcento("Atual")
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Período
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = IconesApp.Calendario,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = buildString {
                                append(cargo.dataInicio.format(dateFormatter))
                                append(" → ")
                                append(cargo.dataFim?.format(dateFormatter) ?: "atual")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Salário inicial: ${currencyFormat.format(cargo.salarioInicial)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                BotaoMaisAcoes(
                    nome = cargo.funcao,
                    aberto = menuAberto,
                    onAbrir = { menuAberto = true },
                    onFechar = { menuAberto = false }
                ) {
                    ItemMenuAcao("Editar", IconesApp.Editar) { menuAberto = false; onEditar() }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ItemMenuAcao("Excluir", IconesApp.Lixeira, erro = true) { menuAberto = false; onExcluir() }
                }
            }

            // Ajustes e dissídios (só mostra se houver); recuo à direita para alinhar com o corpo do cartão.
            if (ajustes.isNotEmpty()) {
              Column(modifier = Modifier.padding(end = 16.dp)) {
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Linha inteira expande/recolhe os registros (alvo de toque de 48dp).
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = if (expandido) "Recolher registros salariais" else "Expandir registros salariais"
                        ) { expandido = !expandido }
                ) {
                    Text(
                        text = pluralizar(ajustes.size, "registro salarial", "registros salariais"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    if (ajustes.any { divergencias.containsKey(it.id) }) {
                        Icon(
                            imageVector = IconesApp.Alerta,
                            contentDescription = "Há divergência de cascata",
                            tint = MaterialTheme.appColors.warning,
                            modifier = Modifier
                                .size(18.dp)
                        )
                    }
                    Icon(
                        imageVector = if (expandido) IconesApp.Recolher else IconesApp.Expandir,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .size(18.dp)
                    )
                }

                AnimatedVisibility(
                    visible = expandido,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        ajustes.sortedWith(compareBy({ it.dataAjuste }, { it.id })).forEach { ajuste ->
                            AjusteRow(
                                ajuste = ajuste,
                                divergencia = divergencias[ajuste.id],
                                dateFormatter = dateFormatter,
                                currencyFormat = currencyFormat
                            )
                        }
                        // Salário atual (ignora premiações, que são pontuais)
                        if (ajustes.any { it.alteraSalario }) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                shape = MaterialTheme.shapes.small
                            ) {
                                // FlowRow: com fonte grande o valor desce para a linha de baixo em vez de espremer o rótulo.
                                FlowRow(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Salário atual:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = currencyFormat.format(salarioAtual),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
              }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AjusteRow(
    ajuste: AjusteSalarial,
    divergencia: CalculosSalariais.DivergenciaCascata?,
    dateFormatter: DateTimeFormatter,
    currencyFormat: NumberFormat,
    modifier: Modifier = Modifier
) {
    var mostrarDetalhe by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        // FlowRow: com fonte 2.0× o valor desce para a linha de baixo e a data não quebra no meio.
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = MaterialTheme.colorScheme.outline,
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier.size(6.dp)
            ) {}
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = ajuste.dataAjuste.format(dateFormatter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = buildString {
                        append(ajuste.tipo.rotulo)
                        if (!ajuste.alteraSalario) append(" (pontual)")
                        ajuste.percentual?.let {
                            append(" · ${MascaraCampo.formatarPercentual((it * 100).roundToInt())}%")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
            if (divergencia != null) {
                IconButton(
                    onClick = { mostrarDetalhe = !mostrarDetalhe },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = IconesApp.Alerta,
                        contentDescription = divergencia.texto(),
                        tint = MaterialTheme.appColors.warning,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = currencyFormat.format(ajuste.novoSalario),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            }
        }
        if (divergencia != null && mostrarDetalhe) {
            Text(
                text = divergencia.texto(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.appColors.warning,
                modifier = Modifier.padding(start = 22.dp, top = 2.dp)
            )
        }
    }
}

@Composable
private fun EmptyStateCargos(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize()
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Icon(
                    imageVector = IconesApp.Cargo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Nenhum cargo registrado",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Adicione o histórico de cargos e salários para acompanhar sua evolução profissional. " +
                            "Toque em \"Novo cargo\" para começar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════════
// PREVIEWS
// ════════════════════════════════════════════════════════════════════════════════

//@Preview(showBackground = true)
@Composable
private fun CargosScreenPreview() {
    val sampleCargos = listOf(
        HistoricoCargo(
            id = 1,
            empregoId = 1,
            funcao = "Desenvolvedor Android Senior",
            salarioInicial = 8000.0,
            dataInicio = LocalDate.now().minusYears(1)
        ),
        HistoricoCargo(
            id = 2,
            empregoId = 1,
            funcao = "Desenvolvedor Android Pleno",
            salarioInicial = 6000.0,
            dataInicio = LocalDate.now().minusYears(2),
            dataFim = LocalDate.now().minusYears(1).minusDays(1)
        )
    )

    val sampleAjustes = mapOf(
        1L to listOf(
            AjusteSalarial(
                id = 1,
                historicoCargoId = 1,
                dataAjuste = LocalDate.now().minusMonths(6),
                novoSalario = 8500.0
            ),
            AjusteSalarial(
                id = 2,
                historicoCargoId = 1,
                dataAjuste = LocalDate.now().minusMonths(2),
                novoSalario = 9000.0
            )
        )
    )

    val uiState = CargosUiState(
        isLoading = false,
        nomeEmprego = "Empresa de Tecnologia LTDA",
        cargos = sampleCargos,
        cargoAtual = sampleCargos[0],
        ajustesPorCargo = sampleAjustes
    )

    MeuPontoTheme {
        CargosContent(
            uiState = uiState,
            onAction = {},
            onNavigateBack = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

//@Preview(showBackground = true)
@Composable
private fun CargosEmptyPreview() {
    val uiState = CargosUiState(
        isLoading = false,
        nomeEmprego = "Empresa de Tecnologia LTDA",
        cargos = emptyList()
    )

    MeuPontoTheme {
        CargosContent(
            uiState = uiState,
            onAction = {},
            onNavigateBack = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}
