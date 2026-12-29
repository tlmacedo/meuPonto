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
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import androidx.compose.ui.res.stringResource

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
        title = { Text(stringResource(R.string.home_ajuste_de_saldo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.novoAjusteIsCredito,
                        onClick = { onAction(HomeAction.AlterarNovoAjusteIsCredito(true)) },
                        label = { Text(stringResource(R.string.home_credito)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !uiState.novoAjusteIsCredito,
                        onClick = { onAction(HomeAction.AlterarNovoAjusteIsCredito(false)) },
                        label = { Text(stringResource(R.string.home_debito)) },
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
                    rotulo = stringResource(R.string.home_quantidade_de_horas),
                    maxHoras = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                CampoTexto(
                    valor = uiState.novoAjusteJustificativa,
                    onValorChange = { onAction(HomeAction.AlterarNovoAjusteJustificativa(it)) },
                    rotulo = stringResource(R.string.home_justificativa),
                    dica = stringResource(R.string.home_minimo_10_caracteres),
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
                texto = if (uiState.novoAjusteSalvando) stringResource(R.string.home_salvando) else stringResource(R.string.home_criar_ajuste),
                onClick = { onAction(HomeAction.SalvarNovoAjusteSaldo) },
                enabled = uiState.podeSalvarNovoAjusteSaldo && !uiState.novoAjusteSalvando
            )
        },
        dismissButton = {
            BotaoTexto(
                texto = stringResource(R.string.home_cancelar),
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
            titulo = stringResource(R.string.home_editar, stringResource(evento.tipo.rotuloRes())),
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
                    text = stringResource(R.string.home_excluir, stringResource(evento.tipo.rotuloRes())),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.home_esse_evento_sera_removido_do_banco)
                )
            },
            confirmButton = {
                BotaoPerigo(
                    texto = stringResource(R.string.home_excluir_2),
                    onClick = {
                        onExcluirConfirm(evento)
                        eventoParaExcluir = null
                    }
                )
            },
            dismissButton = {
                BotaoTexto(texto = stringResource(R.string.home_cancelar), onClick = { eventoParaExcluir = null })
            }
        )
    }

    eventoParaDetalhes?.let { evento ->
        AlertDialog(
            onDismissRequest = { eventoParaDetalhes = null },
            title = {
                Text(
                    text = stringResource(evento.tipo.rotuloRes()),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.home_data, evento.dataFormatada))

                    Text(
                        text = if (evento.tipo.name == "ZERAR_BANCO_AUTOMATICO") {
                            stringResource(R.string.home_efeito_reinicia_o_calculo_do_banco)
                        } else {
                            stringResource(R.string.home_valor, evento.minutosFormatadosExtenso)
                        }
                    )

                    if (evento.justificativa.isNotBlank()) {
                        Text(stringResource(R.string.home_justificativa_2, evento.justificativa))
                    }
                }
            },
            confirmButton = {
                BotaoTexto(texto = stringResource(R.string.home_entendi), onClick = { eventoParaDetalhes = null })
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
                        imageVector = IconesApp.Historico,
                        contentDescription = null,
                        tint = acentoSecundario(),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_eventos_de_saldo),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = stringResource(R.string.home_ajustes_que_alteraram_o_banco_de),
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
    val valorTexto = if (isMarcadorZeramento) stringResource(R.string.home_reinicio) else evento.minutosFormatadosExtenso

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
                    text = stringResource(evento.tipo.rotuloRes()),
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
                            imageVector = IconesApp.MaisAcoes,
                            contentDescription = stringResource(R.string.home_mais_opcoes),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (isZeramentoAutomatico) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.home_ver_detalhes)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = IconesApp.Informacao,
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
                                text = { Text(stringResource(R.string.home_editar_2)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = IconesApp.Editar,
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
                                        text = stringResource(R.string.home_excluir_2),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = IconesApp.Lixeira,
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
