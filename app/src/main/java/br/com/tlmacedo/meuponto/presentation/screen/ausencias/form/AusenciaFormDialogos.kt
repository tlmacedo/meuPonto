package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.components.TipoAusenciaSelector
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * Seletores e diálogos de "Nova/Editar ausência": tipo, trocar/remover/ver o comprovante e o aviso do art. 134 §3º.
 * Data, hora e duração não estão aqui: cada campo padrão abre o próprio seletor.
 */
@Composable
internal fun DialogosDaAusencia(uiState: AusenciaFormUiState, onAction: (AusenciaFormAction) -> Unit) {
    val context = LocalContext.current

    if (uiState.showTipoSelector) {
        TipoAusenciaSelector(
            tipoSelecionado = uiState.tipo,
            onTipoSelecionado = { onAction(AusenciaFormAction.SelecionarTipo(it)) },
            onDismiss = { onAction(AusenciaFormAction.FecharTipoSelector) }
        )
    }

    if (uiState.showImagePicker && uiState.imagemUri != null) {
        ThemedAlertDialog(
            onDismissRequest = { onAction(AusenciaFormAction.FecharImagePicker) },
            title = { Text(stringResource(R.string.ausencia_atualizar_comprovante)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.ausencia_origem_nova_imagem))
                    BotaoSecundario(
                        texto = stringResource(R.string.ausencia_camera),
                        onClick = {
                            onAction(AusenciaFormAction.FecharImagePicker)
                            onAction(AusenciaFormAction.AbrirCamera)
                        },
                        icone = IconesApp.Camera,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    BotaoSecundario(
                        texto = stringResource(R.string.ausencia_galeria),
                        onClick = {
                            onAction(AusenciaFormAction.FecharImagePicker)
                            onAction(AusenciaFormAction.AbrirGaleria)
                        },
                        icone = IconesApp.Imagem,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { onAction(AusenciaFormAction.FecharImagePicker) }) {
                    Text(stringResource(R.string.btn_cancelar))
                }
            }
        )
    }

    // Aviso do art. 134 §3º: as férias só são gravadas se o usuário confirmar.
    uiState.confirmacaoInicioProximoDescanso?.let { pergunta ->
        ThemedAlertDialog(
            onDismissRequest = { onAction(AusenciaFormAction.CancelarConfirmacaoInicio) },
            title = { Text(stringResource(R.string.ausencia_inicio_perto_descanso)) },
            text = { Text(pergunta) },
            confirmButton = {
                TextButton(onClick = { onAction(AusenciaFormAction.ConfirmarInicioProximoDescanso) }) {
                    Text(stringResource(R.string.ausencia_registrar_mesmo_assim))
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(AusenciaFormAction.CancelarConfirmacaoInicio) }) {
                    Text(stringResource(R.string.btn_cancelar))
                }
            }
        )
    }

    if (uiState.showDeleteImagemDialog) {
        ThemedAlertDialog(
            onDismissRequest = { onAction(AusenciaFormAction.FecharDeleteImagemDialog) },
            title = { Text(stringResource(R.string.ausencia_remover_imagem_titulo)) },
            text = { Text(stringResource(R.string.ausencia_remover_imagem_texto)) },
            confirmButton = {
                TextButton(onClick = { onAction(AusenciaFormAction.ConfirmarDeleteImagem) }) {
                    Text(stringResource(R.string.ausencia_remover_imagem), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(AusenciaFormAction.FecharDeleteImagemDialog) }) {
                    Text(stringResource(R.string.btn_cancelar))
                }
            }
        )
    }

    uiState.imagemUri?.let { uri ->
        if (uiState.showImagemFullScreen) {
            ThemedAlertDialog(
                onDismissRequest = { onAction(AusenciaFormAction.FecharImagemFullScreen) },
                corpoRola = false, // a foto se ajusta à altura da janela
                title = { Text(stringResource(R.string.ausencia_comprovante)) },
                text = {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(modeloDoComprovante(context, uri))
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.ausencia_comprovante_tela_cheia),
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.Fit
                    )
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { onAction(AusenciaFormAction.FecharImagemFullScreen) }) {
                        Text(stringResource(R.string.btn_cancelar))
                    }
                }
            )
        }
    }
}
