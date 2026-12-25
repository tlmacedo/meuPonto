// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/RegistrarCartoesApoio.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.screen.home.RegistrarPontoModalState
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/** Cartão "Do dia seguinte": caixa de marcação neutra; o cartão inteiro alterna o valor. */
@Composable
internal fun DiaSeguinteRegistroCard(
    checked: Boolean,
    detalheMarcado: String,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    CartaoNeutro(
        selecionado = checked,
        onClick = if (enabled) ({ onCheckedChange(!checked) }) else null
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
                // Sem verde: a marca usa o neutro do tema (o verde fica só no botão principal).
                colors = CheckboxDefaults.colors(
                    checkedColor = acentoSecundario(),
                    checkmarkColor = MaterialTheme.colorScheme.surface
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column {
                Text(
                    text = stringResource(R.string.comp_do_dia_seguinte),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (checked) {
                        detalheMarcado
                    } else {
                        stringResource(R.string.comp_mantem_o_ponto_no_ciclo_selecionado)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Cartão de localização: situação atual (obtendo, erro, endereço, coordenadas) e botão de atualizar. */
@Composable
internal fun RegistrarLocationCard(
    state: RegistrarPontoModalState,
    onCapturarLocalizacao: () -> Unit
) {
    val temErro = state.erroLocalizacao != null
    CartaoNeutro {
        Row(
            modifier = Modifier.weight(1f).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconeEmCirculo(
                icone = if (temErro) IconesApp.LocalDesligado else IconesApp.Local,
                cor = if (temErro) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (state.isCapturingLocation) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = acentoSecundario(),
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.comp_obtendo_localizacao),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (state.erroLocalizacao != null) {
                    Text(
                        text = state.erroLocalizacao,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (state.endereco != null) {
                    Text(
                        text = state.endereco,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else if (state.latitude != null && state.longitude != null) {
                    Text(
                        text = "%.5f, %.5f".format(state.latitude, state.longitude),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = stringResource(R.string.comp_localizacao_nao_capturada),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!state.isCapturingLocation && !state.isSaving) {
                IconButton(onClick = onCapturarLocalizacao) {
                    Icon(
                        IconesApp.Reiniciar,
                        contentDescription = stringResource(R.string.comp_atualizar_localizacao),
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
