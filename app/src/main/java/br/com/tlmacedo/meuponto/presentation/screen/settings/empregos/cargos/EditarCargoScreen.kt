package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.mutableStateOf
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraCriar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraSalvar
import br.com.tlmacedo.meuponto.presentation.components.botoes.DialogoSairSemSalvar
import androidx.compose.runtime.setValue
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoMoeda
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoPercentual
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import br.com.tlmacedo.meuponto.util.pluralizar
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

/**
 * Tela de criação/edição de cargo e salário.
 *
 * Permite configurar:
 * - Função/cargo
 * - Salário inicial
 * - Data de início e fim
 * - Ajustes e dissídios salariais
 *
 * @author Thiago
 * @since 29.0.0
 */
@Composable
fun EditarCargoScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditarCargoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is EditarCargoEvent.SalvoComSucesso -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                    onNavigateBack()
                }

                // Edição gravada: a tela continua aberta e a barra de salvar some.
                is EditarCargoEvent.Salvo -> snackbarHostState.showSnackbar(evento.mensagem)

                is EditarCargoEvent.MostrarErro -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }

                is EditarCargoEvent.Voltar -> onNavigateBack()
            }
        }
    }

    EditarCargoContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditarCargoContent(
    uiState: EditarCargoUiState,
    onAction: (EditarCargoAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    // Sair com alterações não salvas (só na edição): o voltar do topo e o do sistema passam pelo mesmo aviso.
    val totalAlteracoes = uiState.totalAlteracoes
    var pedindoSaida by remember { mutableStateOf(false) }
    BackHandler(enabled = totalAlteracoes > 0) { pedindoSaida = true }
    if (pedindoSaida) {
        DialogoSairSemSalvar(
            quantidade = totalAlteracoes,
            podeSalvar = uiState.formularioValido,
            onSalvarESair = {
                pedindoSaida = false
                onAction(EditarCargoAction.SalvarESair)
            },
            onContinuar = { pedindoSaida = false },
            onDescartar = {
                pedindoSaida = false
                onAction(EditarCargoAction.Descartar)
                onAction(EditarCargoAction.Cancelar)
            },
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = if (uiState.isNovoCargo) "Novo Cargo" else "Editar Cargo",
                subtitle = uiState.nomeEmprego.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = {
                    if (totalAlteracoes > 0) pedindoSaida = true else onAction(EditarCargoAction.Cancelar)
                }
            )
        },
        bottomBar = {
            if (!uiState.isLoading) {
                if (uiState.isNovoCargo) {
                    BarraCriar(
                        texto = "Criar cargo",
                        habilitado = uiState.formularioValido,
                        salvando = uiState.isSaving,
                        onClick = { onAction(EditarCargoAction.Salvar) },
                    )
                } else {
                    BarraSalvar(
                        quantidade = totalAlteracoes,
                        salvando = uiState.isSaving,
                        podeSalvar = uiState.formularioValido,
                        onDescartar = { onAction(EditarCargoAction.Descartar) },
                        onSalvar = { onAction(EditarCargoAction.Salvar) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) { CircularProgressIndicator() }
        } else {
            EditarCargoForm(
                uiState = uiState,
                onAction = onAction,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        }
    }
}

@Composable
private fun EditarCargoForm(
    uiState: EditarCargoUiState,
    onAction: (EditarCargoAction) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
    ) {
        // ── DADOS DO CARGO ──────────────────────────────────────────
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Work, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Dados do Cargo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    CampoTexto(
                        valor = uiState.funcao,
                        onValorChange = { onAction(EditarCargoAction.AlterarFuncao(it)) },
                        rotulo = "Função / Cargo",
                        dica = "Ex: Analista Pleno, Gerente...",
                        erro = uiState.funcaoErro,
                        valorAnterior = uiState.anterior(CampoCargo.FUNCAO),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    CampoMoeda(
                        centavos = uiState.salarioInicialCentavos,
                        onCentavosChange = { onAction(EditarCargoAction.AlterarSalarioInicial(it)) },
                        rotulo = "Salário Inicial",
                        erro = uiState.salarioErro,
                        valorAnterior = uiState.anterior(CampoCargo.SALARIO),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // ── PERÍODO ─────────────────────────────────────────────────
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CalendarMonth, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Período",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    CampoData(
                        data = uiState.dataInicio,
                        onDataChange = { onAction(EditarCargoAction.AlterarDataInicio(it)) },
                        rotulo = "Data de Início",
                        erro = uiState.dataInicioErro,
                        valorAnterior = uiState.anterior(CampoCargo.DATA_INICIO),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // "Cargo atual": a marca de alteração do término aparece aqui quando o que mudou foi o interruptor.
                    LinhaSwitch(
                        titulo = "Cargo atual",
                        subtitulo = "Sem data de término (cargo em exercício)",
                        checked = uiState.isCargoAtual,
                        onCheckedChange = { onAction(EditarCargoAction.ToggleCargoAtual(it)) },
                        valorAnterior = uiState.anteriorCargoAtual(),
                    )

                    AnimatedVisibility(
                        visible = !uiState.isCargoAtual,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            CampoData(
                                data = uiState.dataFim,
                                onDataChange = { onAction(EditarCargoAction.AlterarDataFim(it)) },
                                // Mantém o "Limpar" que o seletor antigo oferecia (data de término opcional).
                                onLimpar = { onAction(EditarCargoAction.AlterarDataFim(null)) },
                                // O término não pode ser antes do início: o calendário desabilita esses dias.
                                minimo = uiState.dataInicio,
                                rotulo = "Data de Término",
                                valorAnterior = uiState.anteriorDataFim(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // ── REAJUSTES E PREMIAÇÕES ──────────────────────────────────
        item {
            var menuAberto by remember { mutableStateOf(false) }
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.BarChart, contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Reajustes e Premiações",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Box {
                            TextButton(onClick = { menuAberto = true }) {
                                Icon(
                                    Icons.Default.Add, contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Adicionar")
                            }
                            DropdownMenu(
                                expanded = menuAberto,
                                onDismissRequest = { menuAberto = false }
                            ) {
                                TipoAjusteSalarial.entries.forEach { tipo ->
                                    DropdownMenuItem(
                                        text = { Text(tipo.rotulo) },
                                        onClick = {
                                            menuAberto = false
                                            onAction(EditarCargoAction.AdicionarAjuste(tipo))
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.ajustes.isEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Nenhum registro salarial. Adicione aumentos, ajustes, dissídios ou premiações.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (uiState.totalDivergencias > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.appColors.warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = pluralizar(
                                    uiState.totalDivergencias,
                                    "ajuste com divergência",
                                    "ajustes com divergência"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.appColors.warning
                            )
                        }
                    }
                }
            }
        }

        // Ajustes individuais
        itemsIndexed(uiState.ajustes) { index, ajuste ->
            AjusteFormCard(
                index = index,
                ajuste = ajuste,
                situacao = uiState.situacaoDoAjuste(ajuste),
                onAlterarTipo = { onAction(EditarCargoAction.AlterarTipoAjuste(index, it)) },
                onAlterarData = { onAction(EditarCargoAction.AlterarDataAjuste(index, it)) },
                onAlterarPercentual = { onAction(EditarCargoAction.AlterarPercentualAjuste(index, it)) },
                onAlterarValor = { onAction(EditarCargoAction.AlterarValorAjuste(index, it)) },
                onRemover = { onAction(EditarCargoAction.RemoverAjuste(index)) }
            )
        }

        // Espaço final: a barra de salvar fica no rodapé da tela (não há botão no fim da lista).
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

//@Preview(showBackground = true)
@Composable
private fun EditarCargoContentPreview() {
    val uiState = EditarCargoUiState(
        isLoading = false,
        isNovoCargo = false,
        nomeEmprego = "Empresa de Tecnologia",
        funcao = "Desenvolvedor Android",
        salarioInicialCentavos = 500000L,
        dataInicio = LocalDate.of(2023, 1, 1),
        isCargoAtual = true,
        ajustes = listOf(
            AjusteFormItem(
                id = 1,
                tipo = TipoAjusteSalarial.AUMENTO,
                dataAjuste = LocalDate.of(2023, 7, 1),
                valorCentavos = 550000L,
                percentual = 10.0,
                baseVigente = 5000.0
            )
        ),
        formularioValido = true
    )

    MeuPontoTheme {
        EditarCargoContent(
            uiState = uiState,
            onAction = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}
