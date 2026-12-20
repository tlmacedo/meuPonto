// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeEventosSaldo.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.temaEscuro1
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.NumberPicker
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface

/**
 * Dialog de criação de um novo ajuste de saldo para a data selecionada na Home.
 *
 * Reaproveita a mesma validação de negócio de [br.com.tlmacedo.meuponto.domain.usecase.ajuste.RegistrarAjusteSaldoUseCase]
 * (não duplicada aqui); a data e o tipo (sempre MANUAL) já vêm fixos, então o formulário
 * expõe apenas Crédito/Débito, horas/minutos e justificativa — mais simples que o
 * AjusteFormDialog usado na tela de gestão de ajustes do emprego.
 */
@Composable
internal fun NovoAjusteSaldoDialog(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = { onAction(HomeAction.FecharNovoAjusteSaldo) },
        title = { Text("Ajuste de Saldo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.novoAjusteIsCredito,
                        onClick = { onAction(HomeAction.AlterarNovoAjusteIsCredito(true)) },
                        label = { Text("+ Crédito") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !uiState.novoAjusteIsCredito,
                        onClick = { onAction(HomeAction.AlterarNovoAjusteIsCredito(false)) },
                        label = { Text("− Débito") },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Duração: campo padrão (o seletor abre de dentro do campo); limite igual ao antigo (0h a 4h59).
                CampoDuracao(
                    minutos = uiState.novoAjusteHoras * 60L + uiState.novoAjusteMinutos,
                    onMinutosChange = { total ->
                        onAction(HomeAction.AlterarNovoAjusteHoras((total / 60).toInt()))
                        onAction(HomeAction.AlterarNovoAjusteMinutos((total % 60).toInt()))
                    },
                    rotulo = "Quantidade de horas",
                    maxHoras = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                CampoTexto(
                    valor = uiState.novoAjusteJustificativa,
                    onValorChange = { onAction(HomeAction.AlterarNovoAjusteJustificativa(it)) },
                    rotulo = "Justificativa",
                    dica = "Mínimo 10 caracteres",
                    ajuda = "${uiState.novoAjusteJustificativa.length}/500",
                    erro = uiState.novoAjusteErro,
                    maxLinhas = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            // Criação: "Cancelar" (texto) + "Criar ajuste" (principal verde).
            BotaoPrincipal(
                texto = if (uiState.novoAjusteSalvando) "Salvando…" else "Criar ajuste",
                onClick = { onAction(HomeAction.SalvarNovoAjusteSaldo) },
                enabled = uiState.podeSalvarNovoAjusteSaldo && !uiState.novoAjusteSalvando
            )
        },
        dismissButton = {
            BotaoTexto(
                texto = "Cancelar",
                onClick = { onAction(HomeAction.FecharNovoAjusteSaldo) },
                enabled = !uiState.novoAjusteSalvando
            )
        }
    )
}

@Composable
internal fun EventosSaldoDiaCard(
    eventos: List<AjusteSaldo>,
    onEditarConfirm: (AjusteSaldo, Int, Int) -> Unit,
    onExcluirConfirm: (AjusteSaldo) -> Unit,
    modifier: Modifier = Modifier
) {
    var eventoEmEdicao by remember { mutableStateOf<AjusteSaldo?>(null) }
    var eventoParaExcluir by remember { mutableStateOf<AjusteSaldo?>(null) }
    var eventoParaDetalhes by remember { mutableStateOf<AjusteSaldo?>(null) }

    eventoEmEdicao?.let { evento ->
        val minutosAbsolutos = if (evento.minutos < 0) -evento.minutos else evento.minutos

        TimePickerDialog(
            titulo = "Editar ${evento.tipo.descricao}",
            horasIniciais = minutosAbsolutos / 60,
            minutosIniciais = minutosAbsolutos % 60,
            maxHoras = 999,
            onConfirmDuration = { horas, minutos ->
                onEditarConfirm(evento, horas, minutos)
                eventoEmEdicao = null
            },
            onDismiss = { eventoEmEdicao = null }
        )
    }

    eventoParaExcluir?.let { evento ->
        AlertDialog(
            onDismissRequest = { eventoParaExcluir = null },
            title = {
                Text(
                    text = "Excluir ${evento.tipo.descricao}?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Esse evento será removido do banco de horas e o saldo será recalculado."
                )
            },
            confirmButton = {
                BotaoPerigo(
                    texto = "Excluir",
                    onClick = {
                        onExcluirConfirm(evento)
                        eventoParaExcluir = null
                    }
                )
            },
            dismissButton = {
                BotaoTexto(texto = "Cancelar", onClick = { eventoParaExcluir = null })
            }
        )
    }

    eventoParaDetalhes?.let { evento ->
        AlertDialog(
            onDismissRequest = { eventoParaDetalhes = null },
            title = {
                Text(
                    text = evento.tipo.descricao,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Data: ${evento.dataFormatada}")

                    Text(
                        text = if (evento.tipo.name == "ZERAR_BANCO_AUTOMATICO") {
                            "Efeito: reinicia o cálculo do banco de horas a partir desta data."
                        } else {
                            "Valor: ${evento.minutosFormatadosExtenso}"
                        }
                    )

                    if (evento.justificativa.isNotBlank()) {
                        Text("Justificativa: ${evento.justificativa}")
                    }
                }
            },
            confirmButton = {
                BotaoTexto(texto = "Entendi", onClick = { eventoParaDetalhes = null })
            }
        )
    }

    androidx.compose.material3.Surface(
        modifier = modifier.padding(vertical = 8.dp),
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(
                            color = acentoSecundario().copy(alpha = 0.10f),
                            shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = acentoSecundario(),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Eventos de saldo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Ajustes que alteraram o banco de horas nesta data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
            )

            eventos.forEach { evento ->
                EventoSaldoDiaLinha(
                    evento = evento,
                    onVerDetalhesClick = { eventoParaDetalhes = evento },
                    onEditarClick = { eventoEmEdicao = evento },
                    onExcluirClick = { eventoParaExcluir = evento }
                )
            }
        }
    }
}

@Composable
private fun EventoSaldoDiaLinha(
    evento: AjusteSaldo,
    onVerDetalhesClick: () -> Unit,
    onEditarClick: () -> Unit,
    onExcluirClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val isZeramentoAutomatico = evento.tipo.name == "ZERAR_BANCO_AUTOMATICO"
    val isMarcadorZeramento = evento.tipo.name.startsWith("ZERAR_BANCO")
    val permiteEditarExcluir = !isZeramentoAutomatico
    val valorColor = when {
        isMarcadorZeramento -> MaterialTheme.colorScheme.onSurfaceVariant
        evento.minutos > 0 -> if (temaEscuro1()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
        evento.minutos < 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val valorTexto = if (isMarcadorZeramento) "Reinício" else evento.minutosFormatadosExtenso

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = evento.tipo.emoji,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 2.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = evento.tipo.descricao,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = valorTexto,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Black,
                    color = valorColor
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Mais opções",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (isZeramentoAutomatico) {
                            DropdownMenuItem(
                                text = { Text("Ver detalhes") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onVerDetalhesClick()
                                }
                            )
                        }

                        if (permiteEditarExcluir) {
                            DropdownMenuItem(
                                text = { Text("Editar") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEditarClick()
                                }
                            )

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Excluir",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onExcluirClick()
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = evento.dataFormatada,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (evento.justificativa.isNotBlank()) {
                Text(
                    text = evento.justificativa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
