// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosControles.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.screen.history.SetaDePeriodo
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/**
 * Cartão único de controles: período com setas (padrão do Histórico), seletor neutro Mês RH | Ciclo banco
 * (só se houver banco de horas) e campo do tipo de informação. Só visual; os callbacks são os de antes.
 */
@Composable
internal fun GraficosControlesCartao(
    state: GraficosUiState,
    onSelecionarModo: (ModoPeriodoGraficoUi) -> Unit,
    onSelecionarTipo: (TipoGraficoUi) -> Unit,
    onPeriodoAnterior: () -> Unit,
    onProximoPeriodo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(state.modoPeriodo.tituloRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    state.periodo?.let {
                        Text(
                            text = stringResource(R.string.graf_intervalo, it.inicio.formatarDataCurta(), it.fim.formatarDataCurta()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SetaDePeriodo(IconesApp.Anterior, stringResource(R.string.graf_periodo_anterior), onPeriodoAnterior)
                SetaDePeriodo(IconesApp.Avancar, stringResource(R.string.graf_proximo_periodo), onProximoPeriodo)
            }

            Column(
                modifier = Modifier.padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.bancoHorasHabilitado) {
                    val rotulosModo = ModoPeriodoGraficoUi.entries.associateWith { stringResource(it.tituloRes) }
                    SeletorNeutro(
                        opcoes = ModoPeriodoGraficoUi.entries,
                        selecionada = state.modoPeriodo,
                        rotuloDaOpcao = rotulosModo::getValue,
                        onSelecionar = onSelecionarModo
                    )
                }
                GraficosTipoCampo(
                    selecionado = state.tipoGrafico,
                    onSelecionar = onSelecionarTipo
                )
            }
        }
    }
}

/** Campo do tipo de informação; a lista abre como menu logo abaixo do campo, com um ícone por tipo. */
@Composable
internal fun GraficosTipoCampo(
    selecionado: TipoGraficoUi,
    onSelecionar: (TipoGraficoUi) -> Unit,
    modifier: Modifier = Modifier
) {
    var aberto by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        CampoSelecao(
            valorExibido = stringResource(selecionado.tituloRes),
            onClick = { aberto = true },
            rotulo = stringResource(R.string.graf_tipo_informacao)
        )
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            TipoGraficoUi.entries.forEach { tipo ->
                DropdownMenuItem(
                    text = { Text(stringResource(tipo.tituloRes)) },
                    onClick = {
                        onSelecionar(tipo)
                        aberto = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = tipo.icon(),
                            contentDescription = null,
                            tint = if (tipo == selecionado) acentoSecundario()
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
        }
    }
}
