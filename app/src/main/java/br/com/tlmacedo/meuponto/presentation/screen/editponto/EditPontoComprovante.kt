// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/editponto/EditPontoComprovante.kt
package br.com.tlmacedo.meuponto.presentation.screen.editponto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.PontoDeNaoSalvo
import br.com.tlmacedo.meuponto.presentation.screen.conciliacao.EtiquetaAviso
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Cartão do comprovante da tela Editar ponto. Só aparece com foto ativa ou foto marcada para remoção.
 *
 * - Com foto: título "Comprovante", "Remover foto" à direita, botão do OCR, progresso e os avisos do OCR
 *   (campos preenchidos e divergência) como etiquetas.
 * - Foto removida: a foto fica marcada até salvar (o arquivo só é apagado ao salvar); Descartar a devolve,
 *   por isso o aviso com o ponto de "não salvo" fica no cartão.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ComprovanteEdicao(
    uiState: EditPontoUiState,
    onAction: (EditPontoAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!uiState.temFoto && !uiState.fotoRemovida) return

    CartaoNeutro(modifier = modifier) {
        Column(
            modifier = Modifier.weight(1f).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Com fonte grande o botão desce para a linha de baixo, em vez de quebrar o título no meio da palavra.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.edit_comprovante),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (uiState.temFoto) {
                    BotaoTexto(
                        texto = stringResource(R.string.foto_excluir),
                        onClick = { onAction(EditPontoAction.RemoverFoto) },
                        enabled = !uiState.isLoading,
                    )
                }
            }

            if (uiState.fotoRemovida) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PontoDeNaoSalvo()
                    Text(
                        text = stringResource(R.string.edit_foto_removida) + (uiState.anterior(CampoPonto.FOTO) ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (uiState.temFoto) {
                if (uiState.ocrProcessando) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.edit_extraindo),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    BotaoSecundario(
                        texto = stringResource(R.string.edit_escanear_ocr),
                        onClick = { onAction(EditPontoAction.ProcessarOcr(null)) },
                        enabled = !uiState.isLoading,
                        icone = IconesApp.Sugestao,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AvisosDoOcr(uiState)
                }
            }
        }
    }
}

/** Avisos do OCR em etiquetas de contorno: campos que ele preencheu e divergência de horário. */
@Composable
private fun AvisosDoOcr(uiState: EditPontoUiState) {
    if (uiState.ocrCamposDestacados.isNotEmpty()) {
        val rotuloHora = stringResource(R.string.edit_campo_hora)
        val campos = uiState.ocrCamposDestacados.joinToString(", ") { campo ->
            when (campo) { "hora" -> rotuloHora; "nsr" -> "NSR"; else -> campo }
        }
        EtiquetaAviso(stringResource(R.string.edit_ocr_preencheu, campos))
    }
    uiState.ocrDivergenciaMinutos?.let { minutos ->
        EtiquetaAviso(stringResource(R.string.edit_divergencia_curta, minutos))
    }
}
