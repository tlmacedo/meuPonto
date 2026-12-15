// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCardCabecalho.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario

/** Ações do resumo: fixar, compartilhar e a seta de tamanho. */
internal data class AcoesResumo(
    val estilo: EstiloResumoDia,
    val fixado: Boolean,
    // false quando o layout já fixa resumo e botão (dois painéis): o alfinete some.
    val exibirAlfinete: Boolean,
    val onFixar: () -> Unit,
    // Nulo esconde o ícone (usos do card fora da Home).
    val onCompartilhar: (() -> Unit)?,
    val onAlternar: () -> Unit,
)

/**
 * Rótulo do número grande e os três ícones, cada um com 48dp. Com fonte muito grande o rótulo desce
 * para a própria linha, senão sobrariam poucas letras ao lado dos ícones.
 */
@Composable
internal fun ResumoCabecalho(rotulo: String?, acoes: AcoesResumo) {
    val texto: @Composable (Modifier) -> Unit = { m ->
        Text(
            text = rotulo.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = m
        )
    }
    if (LocalAdaptiveInfo.current.isVeryLargeFont) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { Icones(acoes) }
            if (rotulo != null) texto(Modifier)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            texto(Modifier.weight(1f))
            Icones(acoes)
        }
    }
}

@Composable
private fun Icones(acoes: AcoesResumo) {
    val cor = MaterialTheme.colorScheme.onSurfaceVariant
    // Compensa a folga do alvo de toque para o último ícone alinhar com a borda do conteúdo.
    Row(modifier = Modifier.offset(x = 12.dp)) {
        if (acoes.exibirAlfinete) IconButton(onClick = acoes.onFixar, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = if (acoes.fixado) Icons.Default.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (acoes.fixado) {
                    "Resumo e botão de registro fixados. Toque para soltar."
                } else {
                    "Fixar resumo e botão de registro no topo."
                },
                tint = if (acoes.fixado) acentoSecundario() else cor,
                modifier = Modifier.size(18.dp)
            )
        }
        if (acoes.onCompartilhar != null) IconButton(onClick = acoes.onCompartilhar, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Share, "Compartilhar o dia", Modifier.size(18.dp), cor)
        }
        // A descrição é a ação do próximo toque no ciclo Expandido → Compacto → Minimizado.
        val (seta, descricao) = when (acoes.estilo) {
            EstiloResumoDia.EXPANDIDO -> Icons.Default.ExpandLess to "Recolher para compacto"
            EstiloResumoDia.COMPACTO -> Icons.Default.UnfoldLess to "Minimizar"
            EstiloResumoDia.MINIMIZADO -> Icons.Default.ExpandMore to "Expandir"
        }
        IconButton(onClick = acoes.onAlternar, modifier = Modifier.size(48.dp)) {
            Icon(seta, descricao, Modifier.size(22.dp), cor)
        }
    }
}
