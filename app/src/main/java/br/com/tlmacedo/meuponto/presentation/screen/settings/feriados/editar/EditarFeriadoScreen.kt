// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/feriados/editar/EditarFeriadoScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.editar

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.feriado.AbrangenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraCriar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraSalvar
import br.com.tlmacedo.meuponto.presentation.components.botoes.DialogoSairSemSalvar
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.components.EmpregoSelectorDialog
import java.time.LocalDate
import java.time.Month
import java.time.MonthDay
import java.time.format.TextStyle
import java.util.Locale

/** Ações da tela, agrupadas para a [EditarFeriadoContent] não carregar duas dezenas de parâmetros. */
class EditarFeriadoAcoes(
    val onVoltar: () -> Unit,
    val onExcluir: () -> Unit,
    val onSalvar: () -> Unit,
    val onSalvarESair: () -> Unit,
    val onDescartar: () -> Unit,
    val onNomeChange: (String) -> Unit,
    val onTipoChange: (TipoFeriado) -> Unit,
    val onRecorrenciaChange: (RecorrenciaFeriado) -> Unit,
    val onDiaMesChange: (MonthDay) -> Unit,
    val onDataEspecificaChange: (LocalDate) -> Unit,
    val onUfChange: (String) -> Unit,
    val onMunicipioChange: (String) -> Unit,
    val onAbrangenciaChange: (AbrangenciaFeriado) -> Unit,
    val onEmpregoSelected: (Emprego) -> Unit,
    val onObservacaoChange: (String) -> Unit,
    val onAtivoChange: (Boolean) -> Unit,
    val onShowEmpregoSelector: () -> Unit,
    val onHideEmpregoSelector: () -> Unit,
    val onHideDeleteConfirmation: () -> Unit,
    val onConfirmDelete: () -> Unit,
)

/**
 * Tela de edição/criação de evento do calendário, no padrão de salvar (C-92): barra de salvar só com alterações (na
 * criação, "Criar evento"), aviso ao sair, marca de "não salvo" e "antes X" nos campos padrão.
 */
@Composable
fun EditarFeriadoScreen(
    feriadoId: Long?,
    onNavigateBack: () -> Unit,
    onSalvoComSucesso: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditarFeriadoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Navegação após salvar (criação, "Salvar e sair") ou excluir
    LaunchedEffect(uiState.shouldNavigateBack) {
        if (uiState.shouldNavigateBack) {
            viewModel.onNavigateBackHandled()
            onSalvoComSucesso()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearSuccess()
        }
    }

    val acoes = EditarFeriadoAcoes(
        onVoltar = onNavigateBack,
        onExcluir = viewModel::showDeleteConfirmation,
        onSalvar = { viewModel.salvar() },
        onSalvarESair = viewModel::salvarESair,
        onDescartar = viewModel::descartar,
        onNomeChange = viewModel::onNomeChange,
        onTipoChange = viewModel::onTipoChange,
        onRecorrenciaChange = viewModel::onRecorrenciaChange,
        onDiaMesChange = viewModel::onDiaMesChange,
        onDataEspecificaChange = viewModel::onDataEspecificaChange,
        onUfChange = viewModel::onUfChange,
        onMunicipioChange = viewModel::onMunicipioChange,
        onAbrangenciaChange = viewModel::onAbrangenciaChange,
        onEmpregoSelected = viewModel::onEmpregoSelecionado,
        onObservacaoChange = viewModel::onObservacaoChange,
        onAtivoChange = viewModel::onAtivoChange,
        onShowEmpregoSelector = viewModel::showEmpregoSelector,
        onHideEmpregoSelector = viewModel::hideEmpregoSelector,
        onHideDeleteConfirmation = viewModel::hideDeleteConfirmation,
        onConfirmDelete = viewModel::excluir,
    )
    EditarFeriadoContent(uiState = uiState, acoes = acoes, snackbarHostState = snackbarHostState, modifier = modifier)
}

@Composable
fun EditarFeriadoContent(
    uiState: EditarFeriadoUiState,
    acoes: EditarFeriadoAcoes,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    // Sair com alterações não salvas: o voltar do topo e o do sistema passam pelo mesmo aviso.
    val totalAlteracoes = uiState.totalAlteracoes
    var pedindoSaida by remember { mutableStateOf(false) }
    BackHandler(enabled = totalAlteracoes > 0) { pedindoSaida = true }
    if (pedindoSaida) {
        DialogoSairSemSalvar(
            quantidade = totalAlteracoes,
            podeSalvar = uiState.podeSalvar,
            onSalvarESair = {
                pedindoSaida = false
                acoes.onSalvarESair()
            },
            onContinuar = { pedindoSaida = false },
            onDescartar = {
                pedindoSaida = false
                acoes.onDescartar()
                acoes.onVoltar()
            },
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(uiState.screenTitle),
                subtitle = uiState.empregoApelido.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = { if (totalAlteracoes > 0) pedindoSaida = true else acoes.onVoltar() },
                actions = {
                    if (uiState.isEditing) {
                        IconButton(onClick = acoes.onExcluir, enabled = !uiState.isDeleting) {
                            Icon(IconesApp.Lixeira, contentDescription = stringResource(R.string.config_excluir), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!uiState.isLoading) {
                if (uiState.isEditing) {
                    BarraSalvar(
                        quantidade = totalAlteracoes,
                        salvando = uiState.isSaving,
                        podeSalvar = uiState.podeSalvar,
                        onDescartar = acoes.onDescartar,
                        onSalvar = acoes.onSalvar,
                    )
                } else {
                    BarraCriar(
                        texto = stringResource(R.string.config_criar_evento),
                        habilitado = uiState.isFormValid,
                        salvando = uiState.isSaving,
                        onClick = acoes.onSalvar,
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
        } else {
            EditarFeriadoForm(uiState, acoes, Modifier.fillMaxSize().padding(paddingValues))
        }
    }

    if (uiState.showDeleteConfirmation) {
        ThemedAlertDialog(
            onDismissRequest = acoes.onHideDeleteConfirmation,
            title = { Text(stringResource(R.string.config_excluir_feriado)) },
            text = { Text(stringResource(R.string.config_excluir_feriado_mensagem, uiState.nome)) },
            confirmButton = {
                TextButton(onClick = acoes.onConfirmDelete, enabled = !uiState.isDeleting) {
                    Text(stringResource(R.string.config_excluir), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = acoes.onHideDeleteConfirmation) { Text(stringResource(R.string.config_cancelar)) } }
        )
    }

    if (uiState.showEmpregoSelector) {
        EmpregoSelectorDialog(
            empregos = uiState.empregosDisponiveis,
            empregoSelecionadoId = uiState.empregoSelecionado?.id,
            onEmpregoSelected = {
                acoes.onEmpregoSelected(it)
                acoes.onHideEmpregoSelector()
            },
            onDismiss = acoes.onHideEmpregoSelector
        )
    }
}

@Composable
private fun EditarFeriadoForm(uiState: EditarFeriadoUiState, acoes: EditarFeriadoAcoes, modifier: Modifier = Modifier) {
    val recursos = LocalContext.current.resources
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CampoTexto(
            valor = uiState.nome,
            onValorChange = acoes.onNomeChange,
            rotulo = stringResource(R.string.config_nome_do_feriado),
            dica = stringResource(R.string.config_exemplo_nome_feriado),
            erro = uiState.nomeError,
            valorAnterior = uiState.anterior(CampoFeriado.NOME),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )

        CampoSelecao(
            valorExibido = "${uiState.tipo.emoji} ${stringResource(uiState.tipo.rotuloRes())}",
            opcoes = TipoFeriado.entries.toList(),
            rotuloDaOpcao = { "${it.emoji} ${recursos.getString(it.rotuloRes())}" },
            onSelecionar = acoes.onTipoChange,
            rotulo = stringResource(R.string.config_tipo),
            ajuda = stringResource(uiState.tipoDescricao),
            valorAnterior = uiState.anterior(CampoFeriado.TIPO),
            modifier = Modifier.fillMaxWidth()
        )

        // Dia ponte é móvel: só aceita data única (a opção "Anual" some da lista).
        CampoSelecao(
            valorExibido = stringResource(rotuloRecorrencia(uiState.recorrencia)),
            opcoes = RecorrenciaFeriado.entries.filter { !(uiState.tipo == TipoFeriado.PONTE && it == RecorrenciaFeriado.ANUAL) },
            rotuloDaOpcao = { recursos.getString(rotuloRecorrencia(it)) },
            onSelecionar = acoes.onRecorrenciaChange,
            rotulo = stringResource(R.string.config_recorrencia),
            valorAnterior = uiState.anterior(CampoFeriado.RECORRENCIA),
            modifier = Modifier.fillMaxWidth()
        )

        when (uiState.recorrencia) {
            RecorrenciaFeriado.ANUAL -> MesEDia(uiState, acoes.onDiaMesChange)
            RecorrenciaFeriado.UNICO -> CampoData(
                data = uiState.dataEspecifica,
                onDataChange = acoes.onDataEspecificaChange,
                rotulo = stringResource(R.string.config_data),
                erro = uiState.dataError,
                valorAnterior = uiState.anterior(CampoFeriado.DATA),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (uiState.showUfField) {
            HorizontalDivider()
            CampoSelecao(
                valorExibido = uiState.uf?.let { rotuloUf(recursos, it) },
                opcoes = uiState.ufList,
                rotuloDaOpcao = { rotuloUf(recursos, it) },
                onSelecionar = acoes.onUfChange,
                rotulo = stringResource(R.string.config_estado_uf),
                erro = uiState.ufError,
                valorAnterior = uiState.anterior(CampoFeriado.UF),
                modifier = Modifier.fillMaxWidth()
            )
            if (uiState.showMunicipioField) {
                CampoTexto(
                    valor = uiState.municipio.orEmpty(),
                    onValorChange = acoes.onMunicipioChange,
                    rotulo = stringResource(R.string.config_municipio),
                    dica = stringResource(R.string.config_nome_da_cidade),
                    erro = uiState.municipioError,
                    valorAnterior = uiState.anterior(CampoFeriado.MUNICIPIO),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        HorizontalDivider()
        CampoSelecao(
            valorExibido = stringResource(rotuloAbrangencia(uiState.abrangencia)),
            opcoes = AbrangenciaFeriado.entries.toList(),
            rotuloDaOpcao = { recursos.getString(rotuloAbrangencia(it)) },
            onSelecionar = acoes.onAbrangenciaChange,
            rotulo = stringResource(R.string.config_abrangencia),
            valorAnterior = uiState.anterior(CampoFeriado.ABRANGENCIA),
            modifier = Modifier.fillMaxWidth()
        )
        if (uiState.showEmpregoField) {
            CampoSelecao(
                valorExibido = uiState.empregoSelecionado?.nome,
                onClick = acoes.onShowEmpregoSelector,
                rotulo = stringResource(R.string.config_emprego),
                dica = stringResource(R.string.config_selecionar_emprego),
                erro = uiState.empregoError,
                valorAnterior = uiState.anterior(CampoFeriado.EMPREGO),
                modifier = Modifier.fillMaxWidth()
            )
        }

        HorizontalDivider()
        CampoTexto(
            valor = uiState.observacao,
            onValorChange = acoes.onObservacaoChange,
            rotulo = stringResource(R.string.config_observacao),
            dica = stringResource(R.string.config_anotacoes_adicionais),
            valorAnterior = uiState.anterior(CampoFeriado.OBSERVACAO),
            maxLinhas = 4,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )

        LinhaSwitch(
            titulo = stringResource(R.string.config_feriado_ativo),
            subtitulo = stringResource(if (uiState.ativo) R.string.config_considerado_nos_calculos else R.string.config_ignorado_nos_calculos),
            checked = uiState.ativo,
            onCheckedChange = acoes.onAtivoChange,
            valorAnterior = uiState.anterior(CampoFeriado.ATIVO),
        )
    }
}

/** Dia e mês do evento anual; empilhados para caber em 360dp com fonte grande. A marca vai no que mudou. */
@Composable
private fun MesEDia(uiState: EditarFeriadoUiState, onDiaMesChange: (MonthDay) -> Unit) {
    val ptBr = Locale.forLanguageTag("pt-BR")
    val diaMes = uiState.diaMes
    val salvo = uiState.salvo?.diaMes
    val mudou = uiState.alterado(CampoFeriado.DIA_MES)
    fun nomeMes(m: Month) = m.getDisplayName(TextStyle.FULL, ptBr).replaceFirstChar { it.uppercase() }

    CampoSelecao(
        valorExibido = diaMes?.month?.let(::nomeMes),
        opcoes = Month.entries.toList(),
        rotuloDaOpcao = ::nomeMes,
        onSelecionar = { mes -> onDiaMesChange(MonthDay.of(mes, (diaMes?.dayOfMonth ?: 1).coerceAtMost(mes.length(false)))) },
        rotulo = stringResource(R.string.config_mes),
        erro = uiState.dataError,
        valorAnterior = if (mudou && salvo?.month != diaMes?.month) salvo?.month?.let(::nomeMes) ?: stringResource(R.string.config_nao_definido) else null,
        modifier = Modifier.fillMaxWidth()
    )
    CampoSelecao(
        valorExibido = diaMes?.dayOfMonth?.toString(),
        opcoes = (1..(diaMes?.month?.length(false) ?: 31)).toList(),
        rotuloDaOpcao = { it.toString() },
        onSelecionar = { dia -> diaMes?.let { onDiaMesChange(MonthDay.of(it.month, dia)) } },
        rotulo = stringResource(R.string.config_dia),
        habilitado = diaMes != null,
        valorAnterior = if (mudou && salvo?.dayOfMonth != diaMes?.dayOfMonth) salvo?.dayOfMonth?.toString() ?: stringResource(R.string.config_nao_definido) else null,
        modifier = Modifier.fillMaxWidth()
    )
}
