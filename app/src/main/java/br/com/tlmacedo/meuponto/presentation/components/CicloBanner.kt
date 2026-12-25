// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CicloBanner.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.screen.home.EstadoCiclo
import br.com.tlmacedo.meuponto.presentation.theme.SidiaGreen
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext

/**
 * Banner exibido na Home quando há ciclo pendente ou próximo do fim.
 *
 * @author Thiago
 * @since 6.2.0
 */
@Composable
fun CicloBanner(
    estadoCiclo: EstadoCiclo,
    onFecharCiclo: () -> Unit,
    onVerHistorico: () -> Unit,
    onVerGraficos: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isVisible = estadoCiclo is EstadoCiclo.Pendente || estadoCiclo is EstadoCiclo.ProximoDoFim

    AnimatedVisibility(
        visible = isVisible,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        when (estadoCiclo) {
            is EstadoCiclo.Pendente -> BannerPendente(
                estado = estadoCiclo,
                onFecharCiclo = onFecharCiclo,
                onVerHistorico = onVerHistorico,
                onVerGraficos = onVerGraficos,
                modifier = modifier
            )

            is EstadoCiclo.ProximoDoFim -> BannerAlerta(
                estado = estadoCiclo,
                onVerHistorico = onVerHistorico,
                modifier = modifier
            )

            else -> {}
        }
    }
}

@Composable
private fun BannerPendente(
    estado: EstadoCiclo.Pendente,
    onFecharCiclo: () -> Unit,
    onVerHistorico: () -> Unit,
    onVerGraficos: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = IconesApp.Alerta,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = stringResource(R.string.comp_ciclo_do_banco_encerrado),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            Text(
                text = estado.mensagem(LocalContext.current.resources),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(top = 4.dp)
            )

            Text(
                text = stringResource(R.string.comp_periodo_2, estado.ciclo.periodoDescricao),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 2.dp)
            )

            Text(
                text = stringResource(R.string.comp_saldo_a_zerar, estado.ciclo.saldoAtualFormatado),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (estado.ciclo.saldoAtualMinutos >= 0) {
                    SidiaGreen
                } else {
                    MaterialTheme.colorScheme.error
                },
                modifier = Modifier.padding(top = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(onClick = onVerGraficos) {
                    Text(stringResource(R.string.comp_ver_graficos))
                }
                TextButton(onClick = onVerHistorico) {
                    Text(stringResource(R.string.comp_ver_historico))
                }
                Button(
                    onClick = onFecharCiclo,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.comp_fechar_ciclo))
                }
            }
        }
    }
}

@Composable
private fun BannerAlerta(
    estado: EstadoCiclo.ProximoDoFim,
    onVerHistorico: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable(role = Role.Button) { onVerHistorico() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = IconesApp.Ponto,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = estado.mensagem(LocalContext.current.resources),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = stringResource(R.string.comp_saldo_atual, estado.ciclo.saldoAtualFormatado),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}
