// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/horarios/HorariosScreen.kt

package br.com.tlmacedo.meuponto.presentation.screen.settings.horarios

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import androidx.compose.foundation.BorderStroke
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

@Composable
fun HorariosScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HorariosViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is HorariosEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }

                is HorariosEvent.Voltar -> {
                    onNavigateBack()
                }
            }
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_horarios),
                subtitle = "${uiState.empregoApelido?.uppercase()} - ${uiState.versaoDescricao}",
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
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

            uiState.errorMessage != null -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    Text(
                        text = uiState.errorMessage ?: stringResource(R.string.config_erro_desconhecido),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            else -> {
                HorariosContent(
                    uiState = uiState,
                    onDiaClick = { viewModel.onAction(HorariosAction.SelecionarDia(it)) },
                    onToggleAtivo = { viewModel.onAction(HorariosAction.ToggleAtivo(it.diaSemana)) },
                    onCopiarClick = { viewModel.onAction(HorariosAction.AbrirDialogCopiar(it.diaSemana)) },
                    modifier = Modifier.padding(paddingValues)
                )
            }
        }

        // Dialog de edição
        if (uiState.mostrarDialogEdicao && uiState.horarioEmEdicao != null) {
            EditarHorarioDialog(
                horario = uiState.horarioEmEdicao!!,
                isSaving = uiState.isSaving,
                versaoJornada = uiState.versaoJornada,
                onSalvar = { updatedHorario -> viewModel.onAction(HorariosAction.SalvarHorario(updatedHorario)) },
                onDismiss = { viewModel.onAction(HorariosAction.FecharDialogEdicao) }
            )
        }

        // Dialog de copiar
        if (uiState.mostrarDialogCopiar && uiState.diaSelecionadoParaCopiar != null) {
            CopiarHorarioDialog(
                diaOrigem = uiState.diaSelecionadoParaCopiar!!,
                diasDisponiveis = uiState.horarios.map { it.diaSemana },
                isSaving = uiState.isSaving,
                onConfirmar = { viewModel.onAction(HorariosAction.CopiarParaDias(it)) },
                onDismiss = { viewModel.onAction(HorariosAction.FecharDialogCopiar) }
            )
        }
    }
}

@Composable
private fun HorariosContent(
    uiState: HorariosUiState,
    onDiaClick: (HorarioDiaSemana) -> Unit,
    onToggleAtivo: (HorarioDiaSemana) -> Unit,
    onCopiarClick: (HorarioDiaSemana) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Resumo semanal
        item {
            Spacer(modifier = Modifier.height(8.dp))
            ResumoSemanalCard(
                totalCargaHoraria = uiState.totalCargaHorariaSemanalFormatada,
                diasAtivos = uiState.diasAtivos
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Lista de dias
        items(
            items = uiState.horarios,
            key = { it.id }
        ) { horario ->
            HorarioDiaCard(
                horario = horario,
                onClick = { onDiaClick(horario) },
                onToggleAtivo = { onToggleAtivo(horario) },
                onCopiarClick = { onCopiarClick(horario) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ResumoSemanalCard(
    totalCargaHoraria: String,
    diasAtivos: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        // Resumo neutro com borda: o acento nunca é fundo de cartão (regra 60/30/10)
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.config_carga_horaria_semanal),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = totalCargaHoraria,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.config_dias_de_trabalho),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.config_dias, diasAtivos),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun HorarioDiaCard(
    horario: HorarioDiaSemana,
    onClick: () -> Unit,
    onToggleAtivo: () -> Unit,
    onCopiarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = horario.ativo, role = Role.Button) { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (horario.ativo) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            val adaptive = LocalAdaptiveInfo.current
            val nomeDia: @Composable () -> Unit = {
                Text(
                    text = stringResource(horario.diaSemana.rotuloRes()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (horario.ativo) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val acoesDia: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (horario.ativo) {
                        IconButton(
                            onClick = onCopiarClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = IconesApp.Copiar,
                                contentDescription = stringResource(R.string.config_copiar_para_outros_dias),
                                modifier = Modifier.size(18.dp),
                                tint = acentoSecundario()
                            )
                        }
                    }

                    Switch(
                        checked = horario.ativo,
                        onCheckedChange = { onToggleAtivo() }
                    )
                }
            }

            // Cabeçalho: Nome do dia + ações — empilha em fonte muito grande
            // para não espremer o nome do dia contra o ícone de copiar/switch.
            if (adaptive.isLargeFont) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    nomeDia()
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        acoesDia()
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    nomeDia()
                    acoesDia()
                }
            }

            // Conteúdo quando ativo
            if (horario.ativo) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                // Carga horária
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = IconesApp.CargaHoraria,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = acentoSecundario()
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.config_carga, horario.cargaHorariaFormatada),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Text(
                        text = stringResource(R.string.config_intervalo_min, horario.intervaloMinimoFormatado),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Horários ideais (se configurados)
                if (horario.temHorariosIdeais) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = IconesApp.Ponto,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = horario.resumoHorariosIdeais,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.config_folga),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
