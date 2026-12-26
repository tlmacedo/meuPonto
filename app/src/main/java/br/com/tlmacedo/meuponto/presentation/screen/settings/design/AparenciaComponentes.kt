package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.EstiloVisualizacaoTurno
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Linha fina de seleção única (tema e estilo de turno): miniatura à esquerda, título e subtítulo, e à direita o
 * check do selecionado ou o [selo] (ex.: "Premium"). A linha inteira é clicável com papel de rádio.
 */
@Composable
internal fun LinhaSelecaoAparencia(
    titulo: String,
    subtitulo: String,
    selecionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selo: (@Composable () -> Unit)? = null,
    miniatura: @Composable () -> Unit,
) {
    val fundo = if (selecionado) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerHigh
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(fundo)
            .heightIn(min = 56.dp)
            .selectable(selected = selecionado, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        miniatura()
        Column(modifier = Modifier.weight(1f)) {
            Text(text = titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selecionado) {
            Icon(
                imageVector = IconesApp.Salvar,
                contentDescription = stringResource(R.string.config_selecionado),
                tint = acentoSecundario(),
                modifier = Modifier.size(22.dp),
            )
        } else {
            selo?.invoke()
        }
    }
}

/** "Premium" em pílula neutra (borda fina, sem cor de destaque), com cadeado. */
@Composable
internal fun SeloPremiumNeutro(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Icon(
            imageVector = IconesApp.Privacidade,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = stringResource(R.string.config_premium),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Lista de estilos de visualização de turno como linhas de seleção, com miniaturas neutras. */
@Composable
internal fun SelecaoEstiloTurno(
    estiloSelecionado: String,
    onSelecionar: (String) -> Unit,
) {
    Column {
        EstiloVisualizacaoTurno.entries.forEachIndexed { indice, estilo ->
            if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaSelecaoAparencia(
                titulo = stringResource(estilo.titulo),
                subtitulo = stringResource(estilo.subtitulo),
                selecionado = estiloSelecionado == estilo.key,
                onClick = { onSelecionar(estilo.key) },
            ) {
                MiniaturaTurno(estilo)
            }
        }
    }
}

/** Miniatura neutra do estilo de turno: linha do tempo (pontos ligados) ou blocos empilhados. */
@Composable
private fun MiniaturaTurno(estilo: EstiloVisualizacaoTurno) {
    val traco = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 44.dp, height = 36.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
    ) {
        when (estilo) {
            EstiloVisualizacaoTurno.TIMELINE -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(traco))
                Box(Modifier.width(2.dp).height(12.dp).background(traco))
                Box(Modifier.size(7.dp).clip(CircleShape).background(traco))
            }

            EstiloVisualizacaoTurno.BLOCOS -> Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp),
            ) {
                repeat(2) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(traco),
                    )
                }
            }
        }
    }
}

/**
 * Barra de prévia do tema. É desenhada dentro do tema em prévia (função dela: mostrar o resultado) e,
 * por isso, sem sombra: só borda fina. "Aplicar" é o botão principal.
 */
@Composable
internal fun TemaPreviewBar(
    tituloTema: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.config_previa_do_tema, tituloTema),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                with(MaterialTheme.colorScheme) { listOf(primary, secondary, tertiary, surface, background) }
                    .forEach { cor ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(cor)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                    }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                BotaoSecundario(texto = stringResource(R.string.config_cancelar), onClick = onCancelar, modifier = Modifier.weight(1f))
                BotaoPrincipal(texto = stringResource(R.string.config_aplicar), onClick = onConfirmar, modifier = Modifier.weight(1f))
            }
        }
    }
}
