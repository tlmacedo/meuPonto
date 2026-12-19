package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.ListarAjustesUseCase
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import kotlinx.coroutines.flow.collectLatest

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
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AjusteSaldoEmpregoContent(
    uiState: AjusteSaldoEmpregoUiState,
    onAction: (AjusteSaldoEmpregoAction) -> Unit,
    onNavigateBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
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
            title = { Text("Excluir ajuste?") },
            text = { Text("Deseja excluir o ajuste ${ajuste.descricaoResumida} de ${ajuste.dataFormatada}? Esta ação não pode ser desfeita.") },
            confirmButton = {
                Button(
                    onClick = { onAction(AjusteSaldoEmpregoAction.ConfirmarExclusao) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { onAction(AjusteSaldoEmpregoAction.CancelarExclusao) }) {
                    Text("Cancelar")
                }
            }
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                logo = rememberEmpregoAtivoBarra().logo,
                title = "Ajustes de Saldo",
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
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Novo Ajuste") },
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
                            text = "Nenhum ajuste registrado",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Use o botão + para adicionar um ajuste manual ao banco de horas.",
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

                    items(uiState.ajustes, key = { it.id }) { ajuste ->
                        AjusteCard(
                            ajuste = ajuste,
                            onEditar = { onAction(AjusteSaldoEmpregoAction.EditarAjuste(ajuste)) },
                            onExcluir = { onAction(AjusteSaldoEmpregoAction.SolicitarExclusao(ajuste)) },
                        )
                    }

                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ResumoAjustesCard(
    resumo: ListarAjustesUseCase.ResumoAjustes,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Resumo",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Text(
                        text = resumo.saldoTotal.formatado,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (resumo.saldoTotal.isPositivo) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = "saldo líquido",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "+${resumo.totalCreditos.formatado}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = resumo.totalDebitos.formatado,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun AjusteCard(
    ajuste: AjusteSaldo,
    onEditar: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ajuste.descricaoResumida,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (ajuste.isPositivo) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ajuste.dataFormatada,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = ajuste.justificativa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onEditar) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onExcluir) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Excluir",
                    tint = MaterialTheme.colorScheme.error,
                )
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
            Text(if (uiState.ajusteEmEdicao != null) "Editar Ajuste" else "Novo Ajuste")
        },
        text = { AjusteFormCampos(uiState = uiState, onAction = onAction) },
        confirmButton = {
            Button(
                onClick = { onAction(AjusteSaldoEmpregoAction.SalvarAjuste) },
                enabled = uiState.podeSalvarForm && !uiState.isSaving,
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.padding(horizontal = 8.dp))
                } else {
                    Text("Salvar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(AjusteSaldoEmpregoAction.FecharDialog) }) {
                Text("Cancelar")
            }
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
                rotulo = "Data",
                modifier = Modifier.fillMaxWidth(),
            )

            // Crédito / Débito
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = uiState.formIsCredito,
                    onClick = { onAction(AjusteSaldoEmpregoAction.AlterarIsCredito(true)) },
                    label = { Text("+ Crédito") },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = !uiState.formIsCredito,
                    onClick = { onAction(AjusteSaldoEmpregoAction.AlterarIsCredito(false)) },
                    label = { Text("− Débito") },
                    modifier = Modifier.weight(1f),
                )
            }

            // Quantidade de horas: um campo de duração no lugar dos dois seletores Horas : Minutos.
            // O limite continua o antigo (0h a 4h59), por isso maxHoras = 4. O estado segue em horas e
            // minutos separados; a conversão para o total de minutos fica aqui, na borda.
            CampoDuracao(
                minutos = (uiState.formHoras * 60L + uiState.formMinutos),
                onMinutosChange = { onAction(AjusteSaldoEmpregoAction.AlterarDuracao(it.toInt())) },
                rotulo = "Quantidade de horas",
                maxHoras = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider()

            // Tipo
            CampoSelecao(
                valorExibido = "${uiState.formTipo.emoji} ${uiState.formTipo.descricao}",
                opcoes = TipoAjusteSaldo.disponiveisParaUsuario,
                rotuloDaOpcao = { "${it.emoji} ${it.descricao}" },
                onSelecionar = { onAction(AjusteSaldoEmpregoAction.AlterarTipo(it)) },
                rotulo = "Tipo",
                modifier = Modifier.fillMaxWidth(),
            )

            // Justificativa (mínimo 10 e máximo 500 caracteres, validados em podeSalvarForm); o contador vai
            // no texto de ajuda e o erro de regra, abaixo do campo.
            CampoTexto(
                valor = uiState.formJustificativa,
                onValorChange = { onAction(AjusteSaldoEmpregoAction.AlterarJustificativa(it)) },
                rotulo = "Justificativa",
                // Várias linhas, como o campo antigo (2 a 4): justificativas costumam ser frases.
                maxLinhas = 4,
                dica = "Mínimo 10 caracteres",
                ajuda = "${uiState.formJustificativa.length}/500",
                erro = uiState.formErro,
                modifier = Modifier.fillMaxWidth(),
            )
        }
}
