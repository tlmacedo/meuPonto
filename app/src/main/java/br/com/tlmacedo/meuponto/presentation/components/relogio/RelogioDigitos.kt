// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/relogio/RelogioDigitos.kt
package br.com.tlmacedo.meuponto.presentation.components.relogio

import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Horário "HH:mm" em dígitos grandes, lido como "17 e 31". Com [onClick] é um botão que abre a
 * digitação; sem ele é só o relógio (boas-vindas).
 */
@Composable
fun RelogioDigitos(
    hora: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val falado = hora.replace(":", stringResource(R.string.comp_separador_hora_falada))
    val toque = if (onClick == null) {
        Modifier
    } else {
        Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = enabled, onClick = onClick)
    }
    val toqueParaDigitar = stringResource(R.string.comp_toque_para_digitar, falado)
    Text(
        text = hora,
        // Algarismos de largura fixa: o número não "dança" ao somar minutos.
        style = style.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .then(toque)
            .clearAndSetSemantics {
                if (onClick == null) {
                    contentDescription = falado
                } else {
                    contentDescription = toqueParaDigitar
                    role = Role.Button
                    // O foco fica no botão tocado; assim o leitor de tela anuncia a hora nova.
                    liveRegion = LiveRegionMode.Polite
                    if (enabled) onClick { onClick(); true } else disabled()
                }
            }
    )
}
