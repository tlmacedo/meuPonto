// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/foto/FotoSourceDialog.kt
package br.com.tlmacedo.meuponto.presentation.components.foto

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.IconeEmCirculo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Folha "Adicionar comprovante" com as duas formas de obter a foto: escanear o documento (câmera do aparelho,
 * com recorte e correção de perspectiva) ou escolher da galeria.
 *
 * IMPORTANTE: Esta folha NÃO fecha automaticamente ao selecionar uma opção.
 * O fechamento é controlado pelo componente pai após receber o resultado
 * da câmera/galeria, evitando que o ComprovanteImagePicker seja removido
 * da composição antes de processar o callback.
 *
 * @param ocrHabilitado Quando verdadeiro, "Escanear documento" ganha a etiqueta "lê horário e NSR".
 *
 * @author Thiago
 * @since 10.0.0
 * @updated 10.2.0 - Removido onDismiss automático nas opções para evitar perda de callbacks
 * @updated 12.3.0 - Virou folha no padrão visual; só "Escanear documento" e "Galeria" (a opção "Câmera" saiu)
 */
@Composable
fun FotoSourceDialog(
    onDismiss: () -> Unit,
    onCameraSelected: () -> Unit,
    onGallerySelected: () -> Unit,
    ocrHabilitado: Boolean = false
) {
    ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        FotoSourceConteudo(
            onDismiss = onDismiss,
            onCameraSelected = onCameraSelected,
            onGallerySelected = onGallerySelected,
            ocrHabilitado = ocrHabilitado
        )
    }
}

/** Conteúdo puro da folha: sem estado próprio (testável e capturável sem a janela da folha). */
@Composable
internal fun FotoSourceConteudo(
    onDismiss: () -> Unit,
    onCameraSelected: () -> Unit,
    onGallerySelected: () -> Unit,
    ocrHabilitado: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
        Text(
            text = stringResource(R.string.comp_adicionar_comprovante),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.comp_escolha_de_onde_vem_a_foto),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        CartaoNeutro {
            Column(modifier = Modifier.weight(1f)) {
                OpcaoDeFoto(
                    icone = IconesApp.Escanear,
                    titulo = stringResource(R.string.comp_escanear_documento),
                    subtitulo = stringResource(R.string.comp_recorta_e_endireita_o_comprovante),
                    etiqueta = if (ocrHabilitado) stringResource(R.string.comp_le_horario_e_nsr) else null,
                    onClick = onCameraSelected
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OpcaoDeFoto(
                    icone = IconesApp.Imagem,
                    titulo = stringResource(R.string.comp_galeria),
                    subtitulo = stringResource(R.string.comp_escolher_uma_foto_ja_salva),
                    etiqueta = null,
                    onClick = onGallerySelected
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        BotaoTexto(
            texto = stringResource(R.string.comp_cancelar),
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

/** Linha de opção: ícone em círculo com contorno, título, etiqueta opcional e subtítulo. */
@Composable
private fun OpcaoDeFoto(
    icone: ImageVector,
    titulo: String,
    subtitulo: String,
    etiqueta: String?,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconeEmCirculo(icone = icone)
            Spacer(modifier = Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (etiqueta != null) EtiquetaPilula(etiqueta)
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Etiqueta em pílula neutra (contorno fino, sem cor de marca). */
@Composable
private fun EtiquetaPilula(texto: String) {
    Surface(
        // Forma grande (e não círculo total): com fonte 2.0× o texto quebra e a pílula não corta as letras.
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant)
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun FotoSourceDialogPreview() {
    br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme {
        FotoSourceConteudo(
            onDismiss = {},
            onCameraSelected = {},
            onGallerySelected = {},
            ocrHabilitado = true
        )
    }
}
