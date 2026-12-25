// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/GerenciarEmpregosScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos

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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Tela de gerenciamento de empregos.
 */
@Composable
fun GerenciarEmpregosScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEmpregoSettings: (Long) -> Unit,
    onNavigateToNovoEmprego: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GerenciarEmpregosViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is GerenciarEmpregosEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }
            }
        }
    }

    GerenciarEmpregosContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNavigateToEmpregoSettings = onNavigateToEmpregoSettings,
        onNavigateToNovoEmprego = onNavigateToNovoEmprego,
        onAction = viewModel::onAction,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}

/**
 * Conteúdo da tela de gerenciamento de empregos, desacoplado do ViewModel.
 */
@Composable
fun GerenciarEmpregosContent(
    uiState: GerenciarEmpregosUiState,
    onNavigateBack: () -> Unit,
    onNavigateToEmpregoSettings: (Long) -> Unit,
    onNavigateToNovoEmprego: () -> Unit,
    onAction: (GerenciarEmpregosAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    ThemedScaffold(
        topBar = {
            val empregoAtivo = uiState.empregos.find { it.id == uiState.empregoAtivoId }
            MeuPontoTopBar(
                title = stringResource(R.string.config_gerenciar_empregos_2),
                subtitle = (empregoAtivo?.apelido ?: empregoAtivo?.nome)?.uppercase(),
                logo = empregoAtivo?.logo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        floatingActionButton = {
            // Único elemento verde (primary) da tela, conforme a regra 60/30/10.
            ExtendedFloatingActionButton(
                onClick = onNavigateToNovoEmprego,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(imageVector = IconesApp.Adicionar, contentDescription = null) },
                text = { Text(stringResource(R.string.config_novo_emprego)) }
            )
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
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 24.dp,
                    // Folga embaixo para o último cartão não ficar atrás do botão "Novo emprego".
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Seção: Empregos ativos
                if (uiState.empregos.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = IconesApp.Empresa,
                                contentDescription = null,
                                tint = acentoSecundario(),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.config_empregos_ativos),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = acentoSecundario(),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${uiState.empregos.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(
                        items = uiState.empregos,
                        key = { it.id }
                    ) { emprego ->
                        EmpregoCartao(
                            emprego = emprego,
                            emUso = emprego.id == uiState.empregoAtivoId,
                            onEditar = { onNavigateToEmpregoSettings(emprego.id) },
                            onUsar = { onAction(GerenciarEmpregosAction.DefinirAtivo(emprego)) },
                            onArquivar = { onAction(GerenciarEmpregosAction.Arquivar(emprego)) }
                        )
                    }
                }

                // Seção: Empregos arquivados (recolhida por padrão)
                if (uiState.empregosArquivados.isNotEmpty()) {
                    item {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.config_arquivados, uiState.empregosArquivados.size),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                // Ação de texto em Pergaminho: o verde fica só no botão principal.
                                TextButton(
                                    onClick = { onAction(GerenciarEmpregosAction.ToggleMostrarArquivados) },
                                    colors = ButtonDefaults.textButtonColors(contentColor = acentoSecundario())
                                ) {
                                    Text(if (uiState.mostrarArquivados) stringResource(R.string.config_ocultar) else stringResource(R.string.config_mostrar))
                                }
                            }
                        }
                    }

                    if (uiState.mostrarArquivados) {
                        items(
                            items = uiState.empregosArquivados,
                            key = { it.id }
                        ) { emprego ->
                            EmpregoArquivadoCartao(
                                emprego = emprego,
                                onRestaurar = { onAction(GerenciarEmpregosAction.Desarquivar(emprego)) },
                                onExcluir = { onAction(GerenciarEmpregosAction.SolicitarExclusao(emprego)) }
                            )
                        }
                    }
                }

                // Estado vazio
                if (uiState.empregos.isEmpty() && uiState.empregosArquivados.isEmpty()) {
                    item {
                        EmptyState()
                    }
                }
            }
        }
    }

    // Dialog de confirmação de exclusão
    uiState.dialogConfirmacaoExclusao?.let { emprego ->
        ConfirmacaoExclusaoDialog(
            nomeEmprego = emprego.nome,
            onConfirmar = { onAction(GerenciarEmpregosAction.ConfirmarExclusao) },
            onCancelar = { onAction(GerenciarEmpregosAction.CancelarExclusao) }
        )
    }
}

@Composable
private fun EmptyState(
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = IconesApp.Empresa,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.config_nenhum_emprego_cadastrado),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.config_toque_em_novo_emprego_para_adicionar),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun ConfirmacaoExclusaoDialog(
    nomeEmprego: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onCancelar,
        icon = {
            Icon(
                imageVector = IconesApp.Alerta,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text(stringResource(R.string.config_excluir_emprego)) },
        text = {
            Text(
                stringResource(R.string.config_tem_certeza_que_deseja_excluir_esta_acao, nomeEmprego)
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmar,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(stringResource(R.string.config_excluir))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) {
                Text(stringResource(R.string.config_cancelar))
            }
        }
    )
}

// ════════════════════════════════════════════════════════════════════════════════
// PREVIEWS
// ════════════════════════════════════════════════════════════════════════════════

//@Preview(showBackground = true)
@Composable
private fun GerenciarEmpregosContentPreview() {
    val uiState = GerenciarEmpregosUiState(
        isLoading = false,
        empregos = listOf(
            Emprego(id = 1, nome = "Empresa A", ativo = true),
            Emprego(id = 2, nome = "Empresa B", ativo = false)
        ),
        empregoAtivoId = 1,
        mostrarArquivados = true,
        empregosArquivados = listOf(
            Emprego(id = 3, nome = "Empresa C Antiga", arquivado = true)
        )
    )

    br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme {
        androidx.compose.material3.Surface {
            GerenciarEmpregosContent(
                uiState = uiState,
                onNavigateBack = {},
                onNavigateToEmpregoSettings = {},
                onNavigateToNovoEmprego = {},
                onAction = {}
            )
        }
    }
}

//@Preview(showBackground = true)
@Composable
private fun GerenciarEmpregosEmptyPreview() {
    val uiState = GerenciarEmpregosUiState(
        isLoading = false,
        empregos = emptyList()
    )

    br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme {
        androidx.compose.material3.Surface {
            GerenciarEmpregosContent(
                uiState = uiState,
                onNavigateBack = {},
                onNavigateToEmpregoSettings = {},
                onNavigateToNovoEmprego = {},
                onAction = {}
            )
        }
    }
}
