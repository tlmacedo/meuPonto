package br.com.tlmacedo.meuponto.presentation.screen.settings.comprovantes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.FotoComprovante
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.io.File

/** Grade de miniaturas dos comprovantes (adaptativa, 110dp por coluna). */
@Composable
internal fun ComprovantesGrade(
    items: List<FotoComprovante>,
    selectedIds: Set<Long>,
    onItemClick: (FotoComprovante) -> Unit,
    onItemLongClick: (FotoComprovante) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(110.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        items(items, key = { it.id }) { foto ->
            ComprovanteMiniatura(
                foto = foto,
                selecionado = selectedIds.contains(foto.id),
                onClick = { onItemClick(foto) },
                onLongClick = { onItemLongClick(foto) }
            )
        }
    }
}

/**
 * Miniatura neutra (C-80): borda fina, rodapé opaco com data/hora (e observação), selo de check quando
 * selecionada, sem película colorida. O rodapé opaco garante contraste sobre foto clara.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ComprovanteMiniatura(
    foto: FotoComprovante,
    selecionado: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val corBorda = if (selecionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(if (selecionado) 2.dp else 1.dp, corBorda),
        modifier = Modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Marca de posição por baixo: aparece enquanto a foto carrega ou se o arquivo faltar.
            Icon(
                imageVector = IconesApp.Imagem,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp)
            )
            LocalImage(
                imagePath = File(File(context.filesDir, "comprovantes"), foto.fotoPath).absolutePath,
                contentDescription = stringResource(R.string.config_comprovante_da_data, foto.dataFormatada),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            if (selecionado) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconesApp.Salvar,
                            contentDescription = stringResource(R.string.config_selecionado),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Text(
                        text = "${foto.data.dayOfMonth.toString().padStart(2, '0')}/" +
                            "${foto.data.monthValue.toString().padStart(2, '0')} ${foto.horaFormatada}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (foto.temObservacao) {
                        Text(
                            text = foto.observacao ?: "",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
