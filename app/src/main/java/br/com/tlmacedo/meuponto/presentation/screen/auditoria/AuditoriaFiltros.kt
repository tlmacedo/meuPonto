// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/auditoria/AuditoriaFiltros.kt
package br.com.tlmacedo.meuponto.presentation.screen.auditoria

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/** Tipos de registro do filtro: ficam literais (C-88) porque são comparados com a entidade gravada no log. */
private val TIPOS_DE_REGISTRO = listOf("Ponto", "Emprego", "Feriado", "Configuração")

/**
 * Painel de filtros em cartão neutro: busca (campo padrão), chips neutros de ação e de tipo de registro
 * e período. O período usa dois [CampoData] independentes porque o CampoPeriodo exige início e fim
 * juntos e aqui cada ponta pode ficar aberta.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FiltrosPanel(
    filtro: FiltroAuditoria,
    onFiltroChanged: (FiltroAuditoria) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CampoTexto(
                valor = filtro.termoBusca,
                onValorChange = { onFiltroChanged(filtro.copy(termoBusca = it)) },
                rotulo = stringResource(R.string.audit_buscar),
                dica = stringResource(R.string.audit_buscar_dica)
            )

            RotuloDoGrupo(stringResource(R.string.audit_tipo_acao))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AcaoAuditoria.entries.forEach { acao ->
                    ChipDoFiltro(
                        texto = acao.descricao,
                        selecionado = acao in filtro.acoes,
                        icone = acao.getIcon(),
                        onClick = {
                            val novas = if (acao in filtro.acoes) filtro.acoes - acao else filtro.acoes + acao
                            onFiltroChanged(filtro.copy(acoes = novas))
                        }
                    )
                }
            }

            RotuloDoGrupo(stringResource(R.string.audit_tipo_registro))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TIPOS_DE_REGISTRO.forEach { tipo ->
                    ChipDoFiltro(
                        texto = tipo,
                        selecionado = tipo in filtro.entityTypes,
                        onClick = {
                            val novos = if (tipo in filtro.entityTypes) filtro.entityTypes - tipo else filtro.entityTypes + tipo
                            onFiltroChanged(filtro.copy(entityTypes = novos))
                        }
                    )
                }
            }

            RotuloDoGrupo(stringResource(R.string.audit_periodo))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                CampoData(
                    data = filtro.dataInicio,
                    onDataChange = { onFiltroChanged(filtro.copy(dataInicio = it)) },
                    rotulo = stringResource(R.string.audit_de),
                    maximo = filtro.dataFim,
                    onLimpar = if (filtro.dataInicio != null) {
                        { onFiltroChanged(filtro.copy(dataInicio = null)) }
                    } else null,
                    modifier = Modifier.weight(1f)
                )
                CampoData(
                    data = filtro.dataFim,
                    onDataChange = { onFiltroChanged(filtro.copy(dataFim = it)) },
                    rotulo = stringResource(R.string.audit_ate),
                    minimo = filtro.dataInicio,
                    onLimpar = if (filtro.dataFim != null) {
                        { onFiltroChanged(filtro.copy(dataFim = null)) }
                    } else null,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RotuloDoGrupo(texto: String) = Text(
    text = texto,
    style = MaterialTheme.typography.labelMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant
)

/** Chip neutro: selecionado ganha borda no acento secundário e fundo neutro (padrão da barra de Ausências). */
@Composable
private fun ChipDoFiltro(
    texto: String,
    selecionado: Boolean,
    onClick: () -> Unit,
    icone: ImageVector? = null
) {
    FilterChip(
        selected = selecionado,
        onClick = onClick,
        label = { Text(texto, maxLines = 1) },
        leadingIcon = icone?.let {
            { Icon(imageVector = it, contentDescription = null, modifier = Modifier.size(16.dp)) }
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selecionado,
            selectedBorderColor = acentoSecundario(),
            selectedBorderWidth = 1.dp
        )
    )
}
