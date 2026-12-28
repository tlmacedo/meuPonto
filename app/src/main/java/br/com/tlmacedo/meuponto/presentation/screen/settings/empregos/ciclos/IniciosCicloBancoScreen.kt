// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/ciclos/IniciosCicloBancoScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ciclos

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

@Composable
fun IniciosCicloBancoScreen(
    onNavigateBack: () -> Unit,
    onAbrirDia: (LocalDate) -> Unit,
    viewModel: IniciosCicloBancoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.mensagem, uiState.erro) {
        val texto = uiState.mensagem ?: uiState.erro
        if (!texto.isNullOrBlank()) {
            snackbarHostState.showSnackbar(texto)
            viewModel.mensagemConsumida()
        }
    }

    IniciosCicloBancoContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onAbrirDia = onAbrirDia,
        onRevalidar = viewModel::revalidarCiclos,
        onCriarEventoManual = viewModel::criarEventoManual
    )
}

@Composable
private fun IniciosCicloBancoContent(
    uiState: IniciosCicloBancoUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onAbrirDia: (LocalDate) -> Unit,
    onRevalidar: () -> Unit,
    onCriarEventoManual: (TipoAjusteSaldo, LocalDate, Int, String) -> Unit
) {
    var mostrarNovoEventoDialog by rememberSaveable { mutableStateOf(false) }

    if (mostrarNovoEventoDialog) {
        NovoEventoSaldoDialog(
            onDismiss = { mostrarNovoEventoDialog = false },
            onConfirm = { tipo, data, minutos, justificativa ->
                onCriarEventoManual(tipo, data, minutos, justificativa)
                mostrarNovoEventoDialog = false
            }
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_eventos_de_saldo), logo = br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra().logo,
                subtitle = uiState.emprego?.apelido?.uppercase(),
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (uiState.isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.config_validando_eventos_de_saldo_do_banco),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@ThemedScaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ResumoIniciosCicloCard(
                    total = uiState.totalCiclos,
                    cicloAtual = uiState.cicloAtual,
                    onRevalidar = onRevalidar,
                    onNovoEvento = { mostrarNovoEventoDialog = true }
                )
            }

            if (uiState.ciclos.isEmpty()) {
                item {
                    EstadoVazioCiclosCard()
                }
            } else {
                items(
                    items = uiState.ciclos,
                    key = { it.id }
                ) { ciclo ->
                    InicioCicloItem(
                        ciclo = ciclo,
                        isAtual = ciclo.id == uiState.cicloAtual?.id,
                        onClick = { onAbrirDia(ciclo.data) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumoIniciosCicloCard(
    total: Int,
    cicloAtual: AjusteSaldo?,
    onRevalidar: () -> Unit,
    onNovoEvento: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = IconesApp.Calendario,
                    contentDescription = null,
                    tint = acentoSecundario()
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.config_eventos_de_saldo_do_banco),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.config_ajustes_saldos_iniciais_e_reinicios_que_impactam),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))

            Text(
                text = stringResource(R.string.config_total_de_eventos_registrados, total),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )

            cicloAtual?.let {
                Text(
                    text = stringResource(
                        R.string.config_evento_mais_recente,
                        it.data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = acentoSecundario(),
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = onNovoEvento,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = IconesApp.Adicionar,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.config_novo_evento))
            }

            FilledTonalButton(
                onClick = onRevalidar,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = IconesApp.Reiniciar,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.config_revalidar_eventos))
            }
        }
    }
}

@Composable
private fun InicioCicloItem(
    ciclo: AjusteSaldo,
    isAtual: Boolean,
    onClick: () -> Unit
) {
    val isMarcadorZeramento = ciclo.tipo.name.startsWith("ZERAR_BANCO")
    val valorTexto = if (isMarcadorZeramento) {
        stringResource(R.string.config_reinicio)
    } else {
        ciclo.minutosFormatadosExtenso
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (isAtual) {
            // Ciclo atual: superfície neutra com borda mais forte, nunca fundo de acento (60/30/10)
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isAtual) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = IconesApp.EventosSaldo,
                contentDescription = null,
                tint = acentoSecundario()
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        modifier = Modifier.align(Alignment.CenterVertically),
                        text = ciclo.data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (isAtual) {
                        AssistChip(
                            onClick = {},
                            label = { Text(stringResource(R.string.config_ciclo_atual)) }
                        )
                    }

                    AssistChip(
                        onClick = {},
                        label = { Text(valorTexto) }
                    )
                }

                Text(
                    text = stringResource(ciclo.tipo.rotuloRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = acentoSecundario(),
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = ciclo.justificativa.ifBlank {
                        when {
                            ciclo.tipo.name == "SALDO_INICIAL" ->
                                stringResource(R.string.config_saldo_inicial_do_banco_de_horas)

                            ciclo.tipo.name == "ZERAR_BANCO_MANUAL" ->
                                stringResource(R.string.config_zeramento_manual_do_banco_de_horas)

                            ciclo.tipo.name.startsWith("ZERAR_BANCO") ->
                                stringResource(R.string.config_reinicio_automatico_do_banco_de_horas_no)

                            else ->
                                stringResource(R.string.config_evento_de_saldo_do_banco_de_horas)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EstadoVazioCiclosCard() {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = IconesApp.Informacao,
                contentDescription = null,
                tint = acentoSecundario()
            )

            Text(
                text = stringResource(R.string.config_nenhum_evento_de_saldo_registrado),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = stringResource(R.string.config_revalide_os_eventos_ou_confira_se_o),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
