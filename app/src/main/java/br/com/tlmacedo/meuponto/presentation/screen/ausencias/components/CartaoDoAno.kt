package br.com.tlmacedo.meuponto.presentation.screen.ausencias.components

import android.content.res.Resources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

/**
 * Cartão de um ano da lista de ausências: lista em seções (C-80), um só cartão neutro com cabeçalho recolhível
 * (ano, quantidade de ausências e total de dias) e as linhas separadas por linha fina. Sem cor de marca.
 */
@Composable
fun CartaoDoAno(
    ano: Int,
    ausencias: List<Ausencia>,
    expandido: Boolean,
    onAlternar: () -> Unit,
    modifier: Modifier = Modifier,
    linha: @Composable (Ausencia) -> Unit,
) {
    val estadoDoCartao = stringResource(if (expandido) R.string.ausencia_expandido else R.string.ausencia_recolhido)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onAlternar)
                    .semantics { stateDescription = estadoDoCartao }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Icon(
                    imageVector = if (expandido) IconesApp.Recolher else IconesApp.Expandir,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(20.dp)
                )
                // Fonte grande: o resumo desce para a linha de baixo em vez de espremer o ano.
                if (LocalDensity.current.fontScale > 1.3f) {
                    Column(modifier = Modifier.weight(1f)) {
                        TituloDoAno(ano)
                        ResumoDoAno(ausencias)
                    }
                } else {
                    Box(modifier = Modifier.weight(1f)) { TituloDoAno(ano) }
                    ResumoDoAno(ausencias)
                }
            }
            if (expandido) {
                ausencias.forEach { ausencia ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    linha(ausencia)
                }
            }
        }
    }
}

@Composable
private fun TituloDoAno(ano: Int) = Text(
    text = ano.toString(),
    style = MaterialTheme.typography.titleMedium,
    fontWeight = FontWeight.Bold
)

@Composable
private fun ResumoDoAno(ausencias: List<Ausencia>) = Text(
    text = resumoDoAno(LocalContext.current.resources, ausencias),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant
)

/** "3 ausências · 19 dias": soma dos dias de cada ausência (declaração e abono contam 1 dia, o da data). */
internal fun resumoDoAno(res: Resources, ausencias: List<Ausencia>): String {
    val dias = ausencias.sumOf { it.quantidadeDias }
    val qtd = ausencias.size
    return res.getString(
        R.string.ausencia_resumo_do_ano,
        res.getQuantityString(R.plurals.ausencia_quantidade, formaPlural(qtd), qtd),
        res.getQuantityString(R.plurals.ausencia_dias, formaPlural(dias), dias)
    )
}
