// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/editponto/ComprovanteSection.kt
package br.com.tlmacedo.meuponto.presentation.screen.editponto

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.presentation.components.foto.ComprovanteCard
import br.com.tlmacedo.meuponto.presentation.components.foto.ComprovanteImagePicker
import br.com.tlmacedo.meuponto.presentation.components.foto.DeleteConfirmationDialog
import br.com.tlmacedo.meuponto.presentation.components.foto.FotoPreviewDialog
import br.com.tlmacedo.meuponto.presentation.viewmodel.FotoEvent
import br.com.tlmacedo.meuponto.presentation.viewmodel.FotoViewModel
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/**
 * Seção de comprovante para a tela de edição de ponto.
 *
 * @param ponto Ponto sendo editado
 * @param onFotoSaved Callback quando foto é salva (filePath, hash)
 * @param onFotoDeleted Callback quando foto é excluída
 * @param ocrProcessando true durante processamento OCR
 * @param ocrCamposDestacados campos preenchidos automaticamente pelo OCR
 * @param ocrDivergenciaMinutos minutos de divergência entre OCR e hora do ponto (null = sem divergência)
 * @param onProcessarOcr callback para disparar OCR (uri null = usar foto já salva)
 */
@Composable
fun ComprovanteSection(
    ponto: Ponto,
    onFotoSaved: (filePath: String, hash: String) -> Unit,
    onFotoDeleted: () -> Unit,
    ocrProcessando: Boolean = false,
    ocrCamposDestacados: Set<String> = emptySet(),
    ocrDivergenciaMinutos: Int? = null,
    onProcessarOcr: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: FotoViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val recursos = context.resources

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is FotoEvent.SaveSuccess -> {
                    onFotoSaved(event.filePath, event.hash)
                    Toast.makeText(context, recursos.getString(R.string.edit_comprovante_salvo), Toast.LENGTH_SHORT).show()
                }

                is FotoEvent.DeleteSuccess -> {
                    onFotoDeleted()
                    Toast.makeText(context, recursos.getString(R.string.edit_comprovante_excluido), Toast.LENGTH_SHORT).show()
                }

                is FotoEvent.ValidationError -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }

                is FotoEvent.Error -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.edit_comprovante),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 0.dp)
        )

        ComprovanteCard(
            fotoPath = ponto.fotoComprovantePath,
            onAddClick = { viewModel.showSourceDialog() },
            onEditClick = { viewModel.showSourceDialog() },
            onDeleteClick = { viewModel.showDeleteConfirmation() },
            onShareClick = { sharePhoto(context, viewModel, ponto) }
        )

        // Botão OCR — visível quando há foto e OCR não está processando
        AnimatedVisibility(
            visible = ponto.fotoComprovantePath != null && !ocrProcessando,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Button(
                onClick = onProcessarOcr,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = IconesApp.Sugestao,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.edit_escanear_ocr))
            }
        }

        // Indicador de progresso OCR
        AnimatedVisibility(visible = ocrProcessando) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.edit_extraindo),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Alerta de campos preenchidos por OCR
        AnimatedVisibility(visible = ocrCamposDestacados.isNotEmpty() && !ocrProcessando) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = IconesApp.Sugestao,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val rotuloHora = stringResource(R.string.edit_campo_hora)
                    val campos = ocrCamposDestacados.joinToString(", ") { campo ->
                        when (campo) {
                            "hora" -> rotuloHora
                            "nsr" -> "NSR"
                            else -> campo
                        }
                    }
                    Text(
                        text = stringResource(R.string.edit_ocr_preencheu, campos),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Alerta de divergência OCR vs registro manual
        AnimatedVisibility(visible = ocrDivergenciaMinutos != null && !ocrProcessando) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = IconesApp.Alerta,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.edit_divergencia_titulo),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = stringResource(R.string.edit_divergencia_msg, ocrDivergenciaMinutos ?: 0),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }

    // Image Picker
    if (uiState.showSourceDialog) {
        ComprovanteImagePicker(
            showSourceDialog = true,
            onDismissSourceDialog = { viewModel.dismissSourceDialog() },
            cameraUri = uiState.cameraUri,
            onCameraResult = { success, origem -> viewModel.onCameraResult(success, origem) },
            onGalleryResult = { uri, origem -> viewModel.onGalleryResult(uri, origem) },
            onPermissionDenied = { message ->
                viewModel.dismissSourceDialog()
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        )
    }

    // Preview Dialog
    if (uiState.showPreviewDialog && uiState.previewUri != null) {
        FotoPreviewDialog(
            uri = uiState.previewUri!!,
            imageInfo = uiState.imageInfo,
            isLoading = uiState.isLoading,
            onConfirm = { viewModel.confirmAndSave(ponto) },
            onCancel = { viewModel.cancelPreview() }
        )
    }

    // Delete Confirmation
    if (uiState.showDeleteConfirmation) {
        DeleteConfirmationDialog(
            onConfirm = { viewModel.deletePhoto(ponto) },
            onDismiss = { viewModel.dismissDeleteConfirmation() }
        )
    }
}

private fun sharePhoto(context: Context, viewModel: FotoViewModel, ponto: Ponto) {
    val file = viewModel.getPhotoFile(ponto) ?: return

    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.edit_compartilhar_assunto))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.edit_compartilhar_titulo)))
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.edit_erro_compartilhar, e.message), Toast.LENGTH_SHORT).show()
    }
}
