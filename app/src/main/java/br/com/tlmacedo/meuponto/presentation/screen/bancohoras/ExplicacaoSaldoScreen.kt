package br.com.tlmacedo.meuponto.presentation.screen.bancohoras

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionSurface
import br.com.tlmacedo.meuponto.presentation.theme.infoColor
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val FMT_DATA = DateTimeFormatter.ofPattern("dd/MM")
private val FMT_DATA_COMPLETA = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun ExplicacaoSaldoScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: ExplicacaoSaldoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                logo = rememberEmpregoAtivoBarra().logo,
                title = "Como foi calculado?",
                subtitle = uiState.nomeEmprego.takeIf { it.isNotBlank() },
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        when {
            uiState.carregando -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }

            uiState.erro != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.ErrorOutline, null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(12.dp))
                    Text(uiState.erro ?: "", textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = viewModel::carregarDados) {
                        Icon(Icons.Default.Refresh, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Tentar novamente")
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    item {
                        SaldoTotalHeader(
                            saldoTotalMinutos = uiState.saldoTotalMinutos,
                            modifier = Modifier.padding(16.dp)
                        )
                        HorizontalDivider()
                    }

                    items(uiState.dias, key = { it.data.toString() }) { dia ->
                        ExplicacaoDiaRow(dia = dia)
                        HorizontalDivider(thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SaldoTotalHeader(saldoTotalMinutos: Int, modifier: Modifier = Modifier) {
    val positivo = saldoTotalMinutos >= 0
    val cor = saldoColor(saldoTotalMinutos)
    val horas = kotlin.math.abs(saldoTotalMinutos) / 60
    val minutos = kotlin.math.abs(saldoTotalMinutos) % 60
    val sinal = if (positivo) "+" else "-"

    ThemedSectionSurface(
        modifier = modifier.fillMaxWidth(),
        selected = true,
        accentColor = cor
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Saldo acumulado do período",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$sinal${horas}h ${minutos.toString().padStart(2, '0')}min",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = cor
            )
        }
    }
}

@Composable
private fun ExplicacaoDiaRow(dia: ExplicacaoDiaUI) {
    val hoje = java.time.LocalDate.now()
    val ehHoje = dia.data == hoje

    val corSaldo = when {
        dia.isFuturo -> MaterialTheme.colorScheme.onSurfaceVariant
        dia.saldoDiaMinutos != 0 -> saldoColor(dia.saldoDiaMinutos)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val (icone, corIcone) = iconePorTipo(dia.tipoAusencia)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (ehHoje) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                else Color.Transparent
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Ícone do tipo do dia
        ThemedIconTile(icon = icone, tint = corIcone, size = 36.dp, iconSize = 18.dp)

        Spacer(Modifier.width(12.dp))

        // Data e dia da semana
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = dia.data.format(FMT_DATA),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (ehHoje) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    softWrap = false
                )
                if (ehHoje) {
                    Spacer(Modifier.width(4.dp))
                    Text("• hoje",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = dia.motivo
                    ?: dia.data.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("pt", "BR")),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(8.dp))

        // Horas trabalhadas / previstas
        if (!dia.isFuturo && dia.minutosPrevistos > 0) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatarMinutos(dia.minutosTrabalhados),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "de ${formatarMinutos(dia.minutosPrevistos)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(Modifier.width(12.dp))
        }

        // Saldo do dia
        val sinalDia = if (dia.saldoDiaMinutos >= 0) "+" else ""
        Text(
            text = if (dia.isFuturo) "—"
                   else "$sinalDia${formatarMinutos(dia.saldoDiaMinutos)}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (dia.isFuturo) MaterialTheme.colorScheme.onSurfaceVariant else corSaldo,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.widthIn(min = 72.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun iconePorTipo(tipo: TipoAusencia?): Pair<ImageVector, Color> = when (tipo) {
    is TipoAusencia.Ferias -> Icons.Default.BeachAccess to infoColor()
    is TipoAusencia.Feriado -> Icons.Default.CalendarToday to MaterialTheme.colorScheme.tertiary
    is TipoAusencia.Atestado,
    is TipoAusencia.Declaracao,
    is TipoAusencia.Abono -> Icons.Default.LocalHospital to warningColor()
    null -> Icons.Default.CheckCircle to saldoColor(1)
    else -> Icons.Default.CalendarToday to MaterialTheme.colorScheme.onSurfaceVariant
}

private fun formatarMinutos(minutos: Int): String {
    val abs = kotlin.math.abs(minutos)
    val h = abs / 60
    val m = abs % 60
    return if (h > 0) "${h}h${m.toString().padStart(2, '0')}min" else "${m}min"
}
