// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCardMinimizado.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo

@Composable
internal fun ResumoHeader(
    resumoDia: ResumoDia,
    status: ResumoVisualStatus,
    jornadaMinutos: Int,
    classificacaoDia: String?,
    estilo: EstiloResumoDia,
    onToggle: () -> Unit,
    isResumoBotaoRegistroFixo: Boolean,
    onToggleResumoBotaoRegistroFixo: () -> Unit,
    exibirAlfineteFixar: Boolean = true,
    // Nulo esconde o ícone (usos do card fora da Home).
    onCompartilhar: (() -> Unit)? = null
) {
    val adaptive = LocalAdaptiveInfo.current
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val isMinimizado = estilo == EstiloResumoDia.MINIMIZADO

    // Ícone/descrição refletem a ação do PRÓXIMO toque no ciclo
    // Expandido -> Compacto -> Minimizado -> Expandido.
    val (chevronIcon, chevronDescricao) = when (estilo) {
        EstiloResumoDia.EXPANDIDO -> Icons.Default.ExpandLess to "Recolher para compacto"
        EstiloResumoDia.COMPACTO -> Icons.Default.UnfoldLess to "Minimizar"
        EstiloResumoDia.MINIMIZADO -> Icons.Default.ExpandMore to "Expandir"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (exibirAlfineteFixar) IconButton(
                    onClick = onToggleResumoBotaoRegistroFixo,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isResumoBotaoRegistroFixo) {
                            Icons.Default.PushPin
                        } else {
                            Icons.Outlined.PushPin
                        },
                        contentDescription = if (isResumoBotaoRegistroFixo) {
                            "Resumo e botão de registro fixados. Toque para soltar."
                        } else {
                            "Fixar resumo e botão de registro no topo."
                        },
                        tint = if (isResumoBotaoRegistroFixo) {
                            acentoSecundario()
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (!isMinimizado) {
                    Text(
                        text = "Resumo do Dia",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }
            }

            if (!isMinimizado) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = status.iconeStatus,
                        contentDescription = null,
                        tint = status.corStatus,
                        modifier = Modifier.size(16.dp)
                    )

                    Spacer(Modifier.width(4.dp))

                    Text(
                        text = if (resumoDia.isNormal) {
                            classificacaoDia ?: "Dia Útil"
                        } else {
                            "${resumoDia.tipoAusencia?.descricao} • Sem jornada obrigatória"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary,
                        fontWeight = FontWeight.Medium,
                        maxLines = if (adaptive.isLargeFont) 2 else 1
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // CHM-20261110-DED31C20: compartilhar horários/resumo do dia (mesmo botão de 32dp do alfinete,
            // para não aumentar a altura do estilo minimizado).
            if (onCompartilhar != null) IconButton(onClick = onCompartilhar, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Compartilhar o dia",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Icon(
                imageVector = chevronIcon,
                contentDescription = chevronDescricao,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(22.dp)
                    .clickable(role = Role.Button) { onToggle() }
            )
        }
    }
}
