package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

@Composable
fun AjusteSaldoEmpregoScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AjusteSaldoEmpregoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is AjusteSaldoEmpregoEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                is AjusteSaldoEmpregoEvent.Voltar -> onNavigateBack()
            }
        }
    }

    AjusteSaldoEmpregoContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        snackbarHostState = snackbarHostState,
        // A logo vem da Screen (com Hilt) para o Content continuar renderizável nas capturas.
        logoEmprego = rememberEmpregoAtivoBarra().logo,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AjusteSaldoEmpregoContent(
    uiState: AjusteSaldoEmpregoUiState,
    onAction: (AjusteSaldoEmpregoAction) -> Unit,
    onNavigateBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    logoEmprego: String? = null,
    modifier: Modifier = Modifier,
) {
    if (uiState.mostrarDialogNovo || uiState.mostrarDialogEditar) {
        AjusteFormDialog(
            uiState = uiState,
            onAction = onAction,
        )
    }

    uiState.ajusteParaExcluir?.let { ajuste ->
        ThemedAlertDialog(
            onDismissRequest = { onAction(AjusteSaldoEmpregoAction.CancelarExclusao) },
            title = { Text(stringResource(R.string.config_excluir_ajuste)) },
            text = { Text(stringResource(
                R.string.config_deseja_excluir_o_ajuste_de_esta_acao,
                ajuste.descricaoResumida,
                ajuste.dataFormatada,
            )) },
            // Ação destrutiva: botão de perigo (texto em vermelho), sem botão colorido solto.
            confirmButton = {
                BotaoPerigo(texto = stringResource(R.string.config_excluir), onClick = { onAction(AjusteSaldoEmpregoAction.ConfirmarExclusao) })
            },
            dismissButton = {
                BotaoTexto(texto = stringResource(R.string.config_cancelar), onClick = { onAction(AjusteSaldoEmpregoAction.CancelarExclusao) })
            }
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                logo = logoEmprego,
                title = stringResource(R.string.config_ajustes_de_saldo_2),
                subtitle = uiState.empregoApelido.uppercase().ifBlank { null },
                showBackButton = true,
                onBackClick = onNavigateBack,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = { onAction(AjusteSaldoEmpregoAction.NovoAjuste) },
                icon = { Icon(IconesApp.Adicionar, contentDescription = null) },
                text = { Text(stringResource(R.string.config_novo_ajuste)) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.ajustes.isEmpty() -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(24.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.config_nenhum_ajuste_registrado),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.config_use_o_botao_para_adicionar_um_ajuste),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                ) {
                    uiState.resumo?.let { resumo ->
                        item {
                            ResumoAjustesCard(resumo = resumo)
                        }
                    }

                    // Ajustes do usuário em cartões próprios; reinícios automáticos agrupados num só cartão.
                    val (doUsuario, reinicios) = uiState.ajustes.separarReiniciosAutomaticos()
                    items(doUsuario, key = { it.id }) { ajuste ->
                        AjusteCard(
                            ajuste = ajuste,
                            onEditar = { onAction(AjusteSaldoEmpregoAction.EditarAjuste(ajuste)) },
                            onExcluir = { onAction(AjusteSaldoEmpregoAction.SolicitarExclusao(ajuste)) },
                        )
                    }
                    if (reinicios.isNotEmpty()) {
                        item(key = "reinicios_automaticos") {
                            GrupoReiniciosAutomaticos(
                                reinicios = reinicios,
                                onEditar = { onAction(AjusteSaldoEmpregoAction.EditarAjuste(it)) },
                                onExcluir = { onAction(AjusteSaldoEmpregoAction.SolicitarExclusao(it)) },
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }
}

@Composable
private fun AjusteFormDialog(
    uiState: AjusteSaldoEmpregoUiState,
    onAction: (AjusteSaldoEmpregoAction) -> Unit,
) {
    // Data, duração e tipo abrem seus seletores de dentro do próprio campo (C-87): o estado de "aberto" é interno,
    // por isso o formulário não guarda mais flags de seletor.

    ThemedAlertDialog(
        onDismissRequest = { onAction(AjusteSaldoEmpregoAction.FecharDialog) },
        title = {
            Text(if (uiState.ajusteEmEdicao != null) stringResource(R.string.config_editar_ajuste) else stringResource(R.string.config_novo_ajuste))
        },
        text = { AjusteFormCampos(uiState = uiState, onAction = onAction) },
        // Padrão de botões: "Cancelar" (texto) + principal verde; "Criar ajuste" na criação, "Salvar" na edição.
        confirmButton = {
            BotaoPrincipal(
                texto = when {
                    uiState.isSaving -> stringResource(R.string.config_salvando_2)
                    uiState.ajusteEmEdicao != null -> stringResource(R.string.config_salvar)
                    else -> stringResource(R.string.config_criar_ajuste)
                },
                onClick = { onAction(AjusteSaldoEmpregoAction.SalvarAjuste) },
                enabled = uiState.podeSalvarForm && !uiState.isSaving,
            )
        },
        dismissButton = {
            BotaoTexto(
                texto = stringResource(R.string.config_cancelar),
                onClick = { onAction(AjusteSaldoEmpregoAction.FecharDialog) },
                enabled = !uiState.isSaving,
            )
        },
    )
}

/** Campos do formulário de ajuste (separados do diálogo para poderem ser capturados e testados sozinhos). */
@Composable
internal fun AjusteFormCampos(
    uiState: AjusteSaldoEmpregoUiState,
    onAction: (AjusteSaldoEmpregoAction) -> Unit,
) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Data
            CampoData(
                data = uiState.formData,
                onDataChange = { onAction(AjusteSaldoEmpregoAction.AlterarData(it)) },
                rotulo = stringResource(R.string.config_data),
                modifier = Modifier.fillMaxWidth(),
            )

            // Crédito / Débito
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = uiState.formIsCredito,
                    onClick = { onAction(AjusteSaldoEmpregoAction.AlterarIsCredito(true)) },
                    label = { Text(stringResource(R.string.config_credito)) },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = !uiState.formIsCredito,
                    onClick = { onAction(AjusteSaldoEmpregoAction.AlterarIsCredito(false)) },
                    label = { Text(stringResource(R.string.config_debito)) },
                    modifier = Modifier.weight(1f),
                )
            }

            // Quantidade de horas: um campo de duração no lugar dos dois seletores Horas : Minutos.
            // O limite continua o antigo (0h a 4h59), por isso maxHoras = 4. O estado segue em horas e
            // minutos separados; a conversão para o total de minutos fica aqui, na borda.
            CampoDuracao(
                minutos = (uiState.formHoras * 60L + uiState.formMinutos),
                onMinutosChange = { onAction(AjusteSaldoEmpregoAction.AlterarDuracao(it.toInt())) },
                rotulo = stringResource(R.string.config_quantidade_de_horas),
                maxHoras = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider()

            // Tipo. Os rótulos são lidos aqui: rotuloDaOpcao não é função de composição.
            val rotulosDosTipos = TipoAjusteSaldo.disponiveisParaUsuario.associateWith { stringResource(it.rotuloRes()) }
            CampoSelecao(
                valorExibido = "${uiState.formTipo.emoji} ${stringResource(uiState.formTipo.rotuloRes())}",
                opcoes = TipoAjusteSaldo.disponiveisParaUsuario,
                rotuloDaOpcao = { "${it.emoji} ${rotulosDosTipos.getValue(it)}" },
                onSelecionar = { onAction(AjusteSaldoEmpregoAction.AlterarTipo(it)) },
                rotulo = stringResource(R.string.config_tipo),
                modifier = Modifier.fillMaxWidth(),
            )

            // Justificativa (mínimo 10 e máximo 500 caracteres, validados em podeSalvarForm); o contador vai
            // no texto de ajuda e o erro de regra, abaixo do campo.
            CampoTexto(
                valor = uiState.formJustificativa,
                onValorChange = { onAction(AjusteSaldoEmpregoAction.AlterarJustificativa(it)) },
                rotulo = stringResource(R.string.config_justificativa),
                // Várias linhas, como o campo antigo (2 a 4): justificativas costumam ser frases.
                maxLinhas = 4,
                dica = stringResource(R.string.config_minimo_10_caracteres),
                ajuda = "${uiState.formJustificativa.length}/500",
                erro = uiState.formErro,
                modifier = Modifier.fillMaxWidth(),
            )
        }
}
